package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import net.k2.Const;
import net.k2.TimeUtil;
import net.k2.Util;
import net.k2.controller.bean.Config;
import net.k2.dao.ConfigDao;
import net.k2.dao.EventDao;
import net.k2.dao.RedisRepo;
import net.k2.dao.UserDao;
import net.k2.dao.model.User1;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
public class EventController implements IController {

    private final UserDao userDao;
    private final ConfigDao configDao;
    private final EventDao eventDao;
    private final ObjectMapper mapper;
    private final RestTemplate restTemplate;
    private final RedisRepo redisRepo;

    @Autowired
    public EventController(UserDao userDao,
                           ConfigDao configDao,
                           EventDao eventDao,
                           ObjectMapper mapper,
                           RestTemplate restTemplate,
                           RedisRepo redisRepo) {
        this.userDao = userDao;
        this.configDao = configDao;
        this.eventDao = eventDao;
        this.mapper = mapper;
        this.restTemplate = restTemplate;
        this.redisRepo = redisRepo;
    }

    @Cacheable(value = "event", key = "T(java.lang.String).format('%s.%s(%s, %s)', #root.target.Class.simpleName, #root.methodName, #userId, #lua)")
    @RequestMapping("/specialEventIcons")
    public List<Config.SpecialEventIcon> specialEventIcons(
            @RequestParam Integer userId,
            @RequestParam(required = false, defaultValue = "false") boolean lua,
            HttpServletRequest request) throws IOException {
        //log.info(Util.getUrl(request));
        User1 user1 = userDao.selectUser1(userId);
        if (user1 == null) return new ArrayList<>();
        int serverId = user1.getServer();
        String cp = user1.getCp();
        List<Integer> eventTypes = eventDao.selectEventTypes(serverId, cp, user1);

        // Add more event types
        if (Const.Event.WELCOME_BACK_EVENTS_ENABLED/* || TimeUtil.isNowBefore("2020-07-01 23:59:59")*/) { // 2020-06-25 00:00:00 -> 2020-07-01 23:59:59
            String key = String.format("offlineDays:%d", userId);
            String val = redisRepo.get(key);
            if (val != null) {
                int anotherEventType = offlineDays2EventType(Integer.parseInt(val));
                if (anotherEventType > 0) {
                    log.info("eventType: [7,14,28,60]1010 --> 11");
                    anotherEventType = 11;
                    eventTypes.add(anotherEventType);
                }
            }
        }
        if (Const.Event.HOAN_TRA_TUONG/* && serverId == 1*/) {
            eventTypes.add(20200910); // Hoàn trả tướng
        }
        if (Const.Event.LUA_TEST) {
            eventTypes.add(20210317);
        }
        if (Const.Event.XUC_XAC) {
            try {
                String s = configDao.selectCfg("config_dice", "test77".equals(cp));
                if (s != null) {
                    Config.Dice cfg = mapper.readValue(s, Config.Dice.class);
                    if (TimeUtil.isNowBetween(cfg.getOpen(), cfg.getClose())) {
                        eventTypes.add(20210122); // Xúc xắc
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (Const.Event.SANJI) {
            try {
                String s = configDao.selectCfg("config_eventSanji", "test77".equals(cp));
                if (s != null) {
                    Config.Sanji cfg = mapper.readValue(s, Config.Sanji.class);
                    if (TimeUtil.isNowBetween(cfg.getTimeOpenEvent(), cfg.getTimeEndEvent())) {
                        eventTypes.add(20211005);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        Config.SpecialEventIcon[] icons = mapper.readValue(configDao.select("special_event_icons"), Config.SpecialEventIcon[].class);

        List<Config.SpecialEventIcon> iconList = new ArrayList<>();
        for (Config.SpecialEventIcon e : icons) {
            if (eventTypes.contains(e.getType())) {
                if (lua && e.isLua()) {
                    iconList.add(e);
                } else if (!lua && !e.isLua()) {
                    iconList.add(e);
                }
            }
        }
        return iconList;
    }

    @Cacheable(value = "event", key = "T(java.lang.String).format('%s.%s(%s)', #root.target.Class.simpleName, #root.methodName, #userId)")
    @RequestMapping(value = "/popupEvent", produces = MediaType.APPLICATION_JSON_VALUE)
    public String popupEvent(
            @RequestParam Integer userId,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        int eventId = 5090; // Sự kiện nạp lần đầu (3 ngày)
        int sum = redisRepo.getScore(eventId, userId);
        //boolean showPopup = 0 < sum && sum < 4;
        boolean showPopup = false; // Nạp rồi thì ẩn?!
        showPopup = showPopup || (sum == 0/* && Util.daysOld(userDao.selectUser1(userId).getDateCreated()) <= 7*/); // chưa nạp lần đầu thì luôn hiện
        if (showPopup) {
            /*
            String url = String.format(Const.EVENT_API_ROOT + "/event/id/%d/userId/%d", eventId, userId);
            return restTemplate.getForObject(url, String.class);
            */
            return "{" +
                    "\"id\": 5090," +
                    "\"template\": 602," +
                    "\"image\": \"Event/icon_nap_dau\"," +
                    "\"name\": \"First topup (3 days)\"," +
                    "\"timeRemain\": \"-1\"," +
                    "\"urlNext\": \"/events/itemAccumulatedRewards/userId/{userId}/eventId/{eventId}\"," +
                    "\"group\": \"\"," +
                    "\"notice\": \"\"" +
                    "}";
        }
        return "{}";
    }

    private int offlineDays2EventType(int offlineDays) {
        if (offlineDays >= 60) {
            return 601010;
        } else if (offlineDays >= 28) {
            return 281010;
        } else if (offlineDays >= 14) {
            return 141010;
        } else if (offlineDays >= 7) {
            return 71010;
        }
        return 0;
    }

    @RequestMapping("/testRedis")
    public void testRedis() {
        redisRepo.rightPushEventQueue("{\"funcType\":3,\"aLong\":[314247,0,1007,1]}");
        log.info("redisRepo.getScore={}", redisRepo.getScore(5090, 314247));
    }
}
