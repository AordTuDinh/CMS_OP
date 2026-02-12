package net.k2.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.*;
import net.k2.bean.EventMetadata;
import net.k2.bean.EventXmasGifts;
import net.k2.dao.*;
import net.k2.dao.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

@Service
public class CommonService {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final MonthlyCardDao monthlyCardDao;
    private final UserUdidDao userUdidDao;
    private final CacheRepo cacheRepo;
    private final UserDao userDao;
    private final UserMailDao userMailDao;
    private final EventDao eventDao;
    private final LogNapKoinDao logNapKoinDao;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;
    private final RestTemplate restTemplate;
    private final UserEventDetailsDao userEventDetailsDao;

    @Value("${event_start_at_midnight:false}")
    private boolean EVENT_START_AT_MIDNIGHT;

    @Autowired
    public CommonService(MonthlyCardDao monthlyCardDao,
                         UserUdidDao userUdidDao,
                         @Qualifier("memRepoImpl") CacheRepo cacheRepo,
                         UserDao userDao,
                         UserMailDao userMailDao,
                         EventDao eventDao,
                         LogNapKoinDao logNapKoinDao,
                         ObjectMapper mapper,
                         RedisRepo redisRepo,
                         RestTemplate restTemplate,
                         UserEventDetailsDao userEventDetailsDao) {
        this.monthlyCardDao = monthlyCardDao;
        this.userUdidDao = userUdidDao;
        this.cacheRepo = cacheRepo;
        this.userDao = userDao;
        this.userMailDao = userMailDao;
        this.eventDao = eventDao;
        this.logNapKoinDao = logNapKoinDao;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
        this.restTemplate = restTemplate;
        this.userEventDetailsDao = userEventDetailsDao;
    }

    public List<Integer> getInactiveTypes(String username, Integer serverId) {
        List<Integer> list = new ArrayList<>();
        for (int i : Const.MONTHLY_CARD_TYPES) {
            MonthlyCard obj = monthlyCardDao.selectLastMonthlyCard(username, serverId, i);
            if (obj == null) { // empty
                list.add(i);
            } else {
                if (!TimeUtil.isNowBefore(obj.getToTime())) { // now > latest
                    list.add(i);
                } else {
                    list.add(i); // all the types are always available for purchase
                }
            }
        }
        return list;
    }

    public String getMygUsername(String username) {
        if (Util.isDtqUser(username)) {
            int userUdidId = Util.userUdidIdFromDtqUser(username);
            String mygUsername = userUdidDao.selectMygUsername(userUdidId);
            if (!Util.isEmpty(mygUsername)) {
                log.info("SELECT mygUsername from DB: " + username + " ▶ " + mygUsername);
                username = mygUsername;
            } else {
                mygUsername = cacheRepo.get(Const.CACHE_MYG_USERNAME_KEY.replace("<username>", username));
                if (!Util.isEmpty(mygUsername)) {
                    log.info("GET mygUsername from CACHE: " + username + " ▶ " + mygUsername);
                    username = mygUsername;
                }
            }
        }
        return username;
    }

    public boolean receiveMonCard(User1 user1) {
        String usernameMain = Util.extractUsernameMain(user1.getUsername());
        //int serverId = user1.getServer();
        int serverId = Util.extractServerId(user1.getUsername());
        int userId = user1.getId();
        int vip = user1.getVip();
        boolean result = false;
        boolean vipReceived = monthlyCardDao.vipReceivedToday(userId);
        for (int i = 0; i < Const.MONTHLY_CARD_TYPES.length; i++) {
            int type = Const.MONTHLY_CARD_TYPES[i];
            MonthlyCard obj = monthlyCardDao.selectLastMonthlyCard(usernameMain, serverId, type);
            if (obj != null) {
                if (TimeUtil.isNowBefore(obj.getToTime())) { // now < latest
                    if (!monthlyCardDao.receivedToday(userId, type)) {
                        boolean insertOk = monthlyCardDao.insertReceived(userId, type);
                        userMailDao.sendMail(userId,
                                obj.getItem(),
                                new Object[]{"moncard.receive.daily", Const.MONTHLY_CARD_NAMES[i], TimeUtil.today()},
                                "eventId:" + Const.MONTHLY_CARD_EVENT_IDS[i]);
                        if (Const.MONTHLY_CARD_VIP_TO_DAILY_BONUS.length > 0 && vip > 1 && !vipReceived) {
                            userMailDao.sendMail(userId,
                                    Const.MONTHLY_CARD_VIP_TO_DAILY_BONUS[vip],
                                    new Object[]{"moncard.receive.daily.vip", vip, TimeUtil.today()},
                                    "eventId:" + Const.MONTHLY_CARD_EVENT_IDS[i]);
                            vipReceived = true;
                        }
                        if (insertOk) result = true;
                    }
                } else if (obj.getNotifiedAt() == null) {
                    monthlyCardDao.updateNotify(obj.getId());
                    userMailDao.sendMail(userId,
                            "",
                            new Object[]{"moncard.expired", Const.MONTHLY_CARD_NAMES[i], TimeUtil.dateFormat(obj.getFromTime()), TimeUtil.dateFormat(obj.getToTime())},
                            "eventId:" + Const.MONTHLY_CARD_EVENT_IDS[i]);
                    result = true;
                }
            }
        }
        return result;
    }

    public boolean receiveDailyMiniEventReward(User1 user1) {
        int serverId = user1.getServer();
        String cp = user1.getCp();
        int userId = user1.getId();
        boolean result = false;
        List<Event> events = eventDao.getDailyMiniEvents(serverId, cp);
        for (Event event : events) {
            int eventId = event.getId();
            String reward = event.getDailyReward();
            Object[] message = new String[]{event.getMailMessage()};
            if (!eventDao.dailyMiniEventReceivedToday(userId, eventId)) {
                if ("metadata".equals(reward)) {
                    if (!userEventDetailsDao.exist(userId, eventId)) { // not buy yet
                        continue;
                    }
                    String metadata = event.getMetadata();
                    try {
                        EventMetadata obj = mapper.readValue(metadata, EventMetadata.class);
                        String items = obj.getItems(); // must have 1 [...] only
                        int userLevel = user1.getLevel();
                        reward = Util.normalizeItem(items, userLevel);
                        message = new Object[]{"event.daily.reward.by.metadata", userLevel};
                    } catch (Exception e) {
                        log.error("EXCEPTION ▶ ", e);
                    }
                } else if ("url_next".equals(reward)) {
                    String url = Const.EVENT_API_2_ROOT + event.getUrlNext()
                            .replace("{userId}", String.valueOf(userId))
                            .replace("{eventId}", String.valueOf(eventId));
                    try {
                        if (event.getTemplate() == EventTemplate.XMAS_GIFTS) {
                            EventXmasGifts obj = restTemplate.getForObject(url, EventXmasGifts.class);
                            EventXmasGifts.Sock[] socks = obj.getSocks();
                            if (socks != null) {
                                UserEventDetails ued = userEventDetailsDao.select1(userId, eventId);
                                EventXmasGifts.SockStatus[] statuses;
                                if (ued != null && ued.getMetadata2() != null) {
                                    statuses = mapper.readValue(ued.getMetadata2(), EventXmasGifts.SockStatus[].class);
                                } else { // Initialize data
                                    statuses = Stream.generate(EventXmasGifts.SockStatus::new).limit(socks.length).toArray(EventXmasGifts.SockStatus[]::new);
                                }

                                boolean statusChanged = false;
                                StringBuilder rewards = new StringBuilder();
                                for (int i = 0; i < socks.length; i++) {
                                    EventXmasGifts.Sock sock = socks[i];
                                    EventXmasGifts.SockStatus status = statuses[i];
                                    status.setBought(sock.isBought());
                                    if (sock.isBought() && !sock.isReceived()) {
                                        statusChanged = true;
                                        status.setReceivedDays(status.getReceivedDays() + sock.getNotReceivedDays());
                                        status.setLastReceivedReward(sock.getRewardToday());
                                        rewards.append(sock.getRewardToday());
                                    }
                                }
                                if (statusChanged) {
                                    if (ued != null) {
                                        ued.setCreatedOn(new Date());
                                        ued.setMetadata2(mapper.writeValueAsString(statuses));
                                        userEventDetailsDao.update(ued);
                                    } else {
                                        userEventDetailsDao.insert(UserEventDetails.builder()
                                                .userId(userId)
                                                .serverId(serverId)
                                                .eventId(eventId)
                                                .metadata2(mapper.writeValueAsString(statuses))
                                                .reward(null)
                                                .build());
                                    }
                                    reward = rewards.toString().replace("][", ","); // merge
                                } else {
                                    continue;
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.error("EXCEPTION ▶ ", e);
                    }
                }
                boolean insertOk = eventDao.insertDailyMiniEventReceived(userId, eventId, reward);
                userMailDao.sendMail(userId, reward, message, "eventId:" + eventId);
                if (insertOk) result = true;
            }
        }
        return result;
    }


    public void loginToday(User1 user1) {
        int userId = user1.getId();
        if (Const.Event.WELCOME_BACK_EVENTS_ENABLED) {
            preprocessWelcomeBackEvents(userId);
        }
        String today = TimeUtil.today2();
        String key = String.format("login:%s:%d", today, userId);
        String val = redisRepo.get(key);
        if (val == null) {
            redisRepo.set(key, "1", Const.ONE_DAY_SEC);
            if (EVENT_START_AT_MIDNIGHT) {
                sendToGrpc(userId, EventItemTypeId.USER_LOGIN_DAY, 1);
            }
            LogNapKoin first = logNapKoinDao.selectFirstTopup(userId);
            if (first != null && !TimeUtil.isToday(first.getCreatedOn())) {
                sendToGrpc(userId, EventItemTypeId.FIRST_TOPUP_DAY, 1);
            }
        }
        if (!EVENT_START_AT_MIDNIGHT) {
            List<Integer> loginEventIds = eventDao.getEventIdsByTypeId(user1.getServer(), user1.getCp(), EventItemTypeId.USER_LOGIN_DAY);
            for (Integer eventId : loginEventIds) {
                key = String.format("event_%d:%d:%s", EventItemTypeId.USER_LOGIN_DAY, eventId, today);
                boolean isMember = redisRepo.setIsMember(key, String.valueOf(userId));
                if (!isMember) {
                    sendToGrpc(userId, EventItemTypeId.USER_LOGIN_DAY, 1);
                    break;
                }
            }
        }
    }


    public void checkEvents(String username, int serverId, String cp, int koin) {
        User user = userDao.selectUser(username);
        User1 user1 = userDao.selectUser1(user.getId(), serverId);
        int userId = user1.getId();

        try {
            // First-Topup Event
            firstTopupEvent(username, serverId, cp, userId);
            if (koin > 0) {
                // One-Topup Event
                oneTopupEvent(serverId, cp, koin, userId);
                // VipExp Accumulated Events
                sendToGrpc(userId, EventItemTypeId.USER_VIP_EXP, koin);
            }
            // Level-Up Event
            sendToGrpc(userId, EventItemTypeId.USER_LEVEL_UP, user1.getLevel()); // current user's level
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void firstTopupEvent(String username, int serverId, String cp, int userId) throws IOException {
        Event event = eventDao.getEventByType(serverId, cp, EventItemType.FIRST_TOPUP, EventItemTypeId.ZERO);
        if (event != null) {
            Date fromTime = event.getFromTime();
            Date toTime = event.getToTime() == null ? new Date() : event.getToTime();
            if (!logNapKoinDao.hasFirstTopup(username, serverId, fromTime, toTime)) {
                String metadata = event.getMetadata();
                EventMetadata obj = mapper.readValue(metadata, EventMetadata.class);
                String reward = obj.getReward();
                userMailDao.sendMail(userId,
                        reward,
                        new Object[]{"event.first_topup", fromTime, toTime},
                        "eventId:" + event.getId());
            }
        } else {
            event = eventDao.getEventByType(serverId, cp, EventItemType.ITEM_SHOP, EventItemTypeId.FIRST_TOPUP_DAY);
            if (event != null) {
                if (!logNapKoinDao.hasFirstTopup(username, serverId)) {
                    sendToGrpc(userId, EventItemTypeId.FIRST_TOPUP_DAY, 1);
                }
            }
        }
    }

    private void oneTopupEvent(int serverId, String cp, int koin, int userId) throws IOException {
        Event event = eventDao.getEventByType(serverId, cp, EventItemType.ITEM_SHOP, EventItemTypeId.ONE_TOPUP_EVENT_TYPE_IDS.get(1)); // represent main event
        if (event != null) {
            EventMetadata obj = mapper.readValue(event.getMetadata(), EventMetadata.class);
            String subEvents = obj.getSubEvents();
            String[] eventIdArr = subEvents.split(";");
            int count = eventIdArr.length;
            boolean[] maxArr = new boolean[count];
            int[] typeIdArr = new int[count];
            int[] goldArr = new int[count];
            for (int i = count - 1; i >= 0; i--) { // reverse: 6000 -> 2000 -> 1000
                int subEventId = Integer.parseInt(eventIdArr[i]);
                event = eventDao.select(subEventId);
                obj = mapper.readValue(event.getMetadata(), EventMetadata.class);
                int thresholds = Integer.parseInt(obj.getThresholds());
                int sum = redisRepo.getScore(subEventId, userId);
                maxArr[i] = sum >= thresholds; // it's max limit
                typeIdArr[i] = event.getTypeId();
                int pos = EventItemTypeId.ONE_TOPUP_EVENT_TYPE_IDS.indexOf(typeIdArr[i]);
                goldArr[i] = EventItemTypeId.ONE_TOPUP_GOLDS.get(pos);
            }

            boolean sent = false;
            for (int i = count - 1; i >= 0; i--) {
                for (int j = i; j >= 0; j--) {
                    if (koin >= goldArr[i] && !maxArr[j]) {
                        sendToGrpc(userId, typeIdArr[j], 1);
                        sent = true;
                        break;
                    }
                }
                if (sent) break;
            }
        }
    }


    public int checkVip(User user, int serverId, int addedVipExp) {
        User1 user1 = userDao.selectUser1(user.getId(), serverId);
        int curVip = user1.getVip();
        int curVipExp = user1.getVipExp();
        int nextVipExp = curVipExp + addedVipExp;
        int nextVip = Util.vipExp2Vip(nextVipExp);
        if (nextVip > curVip) {
            for (int i = curVip + 1; i <= nextVip; i++) {
                userMailDao.sendMail(user1.getId(),
                        Const.VIP_OVERSTEP_BONUS[i],
                        new Object[]{"you're.now.vip", i},
                        "VIP_OVERSTEP");
                sendToGrpc(user1.getId(), EventItemTypeId.USER_VIP, i);
            }
        }
        return nextVip;
    }


    private void sendToGrpc(int userId, int typeId, int quantity) {
        log.info("sendToGrpc(userId={}, typeId={}, quantity={})", userId, typeId, quantity);
        long time = System.currentTimeMillis();
        if (Const.Event.SEND_TO_GRPC_USING_REDIS) {
            String json = String.format("{\"funcType\":3,\"aLong\":[%d,%d,%d,%d]}", userId, time, typeId, quantity);
            redisRepo.rightPushEventQueue(json);
        } else {
            String json = String.format("{\"aVector\":[{\"aLong\":[%d,%d,%d,%d]}]}", userId, typeId, quantity, time);
            String url = Const.EVENT_URL_2_PREFIX + "/sendListItem";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(json, headers);
            restTemplate.postForObject(url, entity, String.class);
        }
    }

    private void preprocessWelcomeBackEvents(int userId) {
        String key = String.format("offlineDays:%d", userId);
        String val = redisRepo.get(key);
        if (val == null) {
            Date previousLoginDay = userDao.getPreviousLoginDay(userId);
            if (previousLoginDay != null) {
                long offlineDays = TimeUtil.daysOld(previousLoginDay);
                if (offlineDays >= 7) {
                    redisRepo.set(key, String.valueOf(offlineDays), (7 + 1) * Const.ONE_DAY_SEC);
                }
            }
        }
    }
}
