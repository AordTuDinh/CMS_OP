package net.k2.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.*;
import net.k2.component.Lang;
import net.k2.controller.bean.EventMessage;
import net.k2.controller.bean.PubNap;
import net.k2.dao.*;
import net.k2.dao.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class EventService {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final RestTemplate restTemplate;
    private final LogEventBuyPackDao logEventBuyPackDao;
    private final UserMailDao userMailDao;
    private final RedisRepo redisRepo;
    private final ObjectMapper mapper;
    private final EventDao eventDao;
    private final UserDao userDao;

    @Autowired
    public EventService(RestTemplate restTemplate,
                        LogEventBuyPackDao logEventBuyPackDao,
                        UserMailDao userMailDao,
                        RedisRepo redisRepo,
                        ObjectMapper mapper,
                        EventDao eventDao,
                        UserDao userDao) {
        this.restTemplate = restTemplate;
        this.logEventBuyPackDao = logEventBuyPackDao;
        this.userMailDao = userMailDao;
        this.redisRepo = redisRepo;
        this.mapper = mapper;
        this.eventDao = eventDao;
        this.userDao = userDao;
    }

    public String buy(Integer serverId, String data, String desc, String cp) {
        try {
            Object object = ObjCrypt.decryptXOR(data);
            log.info("object ▶ {}", object);
            if (object == null) {
                desc = "Could not decrypt {data}";
            } else {
                int userId = 0;
                int eventId = 0;
                String item = "";
                int vipExp = 0;
                String url = "";
                Object[] okMessage = new String[]{"event.reward"};
                if (object instanceof PackBuying) {
                    PackBuying obj = (PackBuying) object;
                    userId = obj.getUserId();
                    eventId = obj.getEventId();
                    item = obj.getItem();
                    vipExp = obj.getVipExp();
                    url = "/buyPack/data/{data}";
                } else if (object instanceof EventAccumulated) {
                    EventAccumulated obj = (EventAccumulated) object;
                    userId = obj.getUserId();
                    eventId = obj.getEventId();
                    item = "[]";
                    vipExp = obj.getVipExp();
                    url = "/qualify2/data/{data}";

                    Event event = eventDao.select(eventId);
                    if (event.getType() == EventItemType.GROWN_UP_FUND && event.getTypeId() == 0) {
                        okMessage = new Object[]{"event.grownup_fund.ok", vipExp};
                    } else {
                        okMessage = new Object[]{"event.purchase.ok", Lang.key(event.getName())};
                    }
                }

                if (userId > 0) {
                    EventMessage eventMessage = restTemplate.getForObject(Const.EVENT_URL_PREFIX + url, EventMessage.class, data);
                    log.info("eventMessage ▶ {}", eventMessage);
                    desc = eventMessage.getDesc();
                    if (eventMessage.getStatus() == Status.SUCCESS.getValue()) {
                        User1 user1 = userDao.selectUser1(userId);
                        if (Util.itemContainsUserLevel(item)) {
                            int userLevel = user1.getLevel();
                            item = Util.normalizeItem(item, userLevel);
                        }
                        LogEventBuyPack o = LogEventBuyPack.builder()
                                .eventId(eventId)
                                .serverId(serverId)
                                .userId(userId)
                                .item(item)
                                .vipExp(vipExp)
                                .message(desc)
                                .cp(cp)
                                .build();
                        logEventBuyPackDao.insert(o);

                        String mergedItems = Util.mergeItemsFmt(item, Util.vipExpItemFmt(vipExp));
                        userMailDao.sendMail(userId, mergedItems, okMessage, "eventId:" + eventId);

                        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(TopupType.EVENT.getValue(), user1.getId(), null, null, 0, 0, 0, 0, 0, null, false)));
                    } else {
                        desc = "!" + desc;
                    }
                }
            }
        } catch (Exception e) {
            log.error("EXCEPTION ▶ ", e);
            return null;
        }
        return desc;
    }
}
