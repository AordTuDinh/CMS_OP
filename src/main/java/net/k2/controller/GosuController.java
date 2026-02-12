package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.*;
import net.k2.component.Lang;
import net.k2.controller.bean.Message;
import net.k2.controller.bean.PubNap;
import net.k2.dao.*;
import net.k2.dao.model.MonthlyCard;
import net.k2.dao.model.User;
import net.k2.dao.model.User1;
import net.k2.dao.model.UserKoin;
import net.k2.service.CommonService;
import net.k2.service.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
public class GosuController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final MonthlyCardDao monthlyCardDao;
    private final LogNapKoinDao logNapKoinDao;
    private final UserDao userDao;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;
    private final EventService eventService;
    private final CommonService commonService;
    private final UserMailDao userMailDao;

    @Autowired
    public GosuController(MonthlyCardDao monthlyCardDao,
                          LogNapKoinDao logNapKoinDao,
                          UserDao userDao,
                          ObjectMapper mapper,
                          RedisRepo redisRepo,
                          EventService eventService,
                          CommonService commonService,
                          UserMailDao userMailDao) {
        this.monthlyCardDao = monthlyCardDao;
        this.logNapKoinDao = logNapKoinDao;
        this.userDao = userDao;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
        this.eventService = eventService;
        this.commonService = commonService;
        this.userMailDao = userMailDao;
    }

    @RequestMapping(value = "/topupInfo")
    public Map<String, Object> topupInfo(@RequestParam String username, @RequestParam Integer serverId) {
        Map<String, Object> map = new HashMap<>();

        for (int i : Const.MONTHLY_CARD_TYPES) {
            /*
            MonthlyCard obj = monthlyCardDao.selectLastMonthlyCard(username, serverId, i);
            boolean validMonCard = obj != null && Util.isNowBefore(obj.getToTime());
            */
            map.put("monCard" + i, false/*validMonCard*/); // always available for purchase
        }

        map.put("firstGoldTopup", logNapKoinDao.hasFirstGoldTopup(username, serverId));

        return map;
    }


    @RequestMapping(value = "/gosu")
    public Message gosu(
            @RequestParam Integer logId, // TODO
            @RequestParam Integer type,
            @RequestParam String username,
            String cp,
            @RequestParam Integer serverId,
            @RequestParam Integer vnd,
            @RequestParam Integer usd,
            @RequestParam Integer koin,
            @RequestParam(required = false) String data,
            @RequestParam(required = false, defaultValue = "false") boolean test,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc = Lang.get("system.busy");

        serverId = Util.normalizeServerId(serverId);
        serverId = userDao.unifyServerId(username, serverId);

        TopupType topupType = TopupType.byValue(type);
        boolean monthlyCard = false;
        int monCardValue = 0;
        List<Integer> inactiveTypes = new ArrayList<>();
        if (topupType == TopupType.GOSU_MONCARD || topupType == TopupType.IAP_MONCARD) {
            monthlyCard = true;
            monCardValue = Util.usd2MonthlyCardValue(usd);

            inactiveTypes = commonService.getInactiveTypes(username, serverId);
            if (inactiveTypes.size() == 0) {
                desc = Lang.get("moncard.error.all.types.purchased", Const.MONTHLY_CARD_TYPES.length);
                return Message.build(log, status, desc);
            } else if (!inactiveTypes.contains(monCardValue)) {
                desc = Lang.get("moncard.error.purchased.already", Util.monthlyCardName(monCardValue));
                return Message.build(log, status, desc);
            }
        }

        boolean topupKoin = true;
        if (test) {
            cp = "TEST";
        }

        User user = userDao.selectUser(username);
        User1 user1 = userDao.selectUser1(user.getId(), serverId);
        int curKoin = user1.getGem();
        int newKoin = curKoin;

        if (monthlyCard) {
            for (int i : inactiveTypes) {
                if (i == monCardValue) {
                    MonthlyCard monCard = monthlyCardDao.selectLastMonthlyCard(username, serverId, monCardValue);
                    Date fromTime = null;
                    if (monCard != null) {
                        if (TimeUtil.isNowBefore(monCard.getToTime())) { // now < latest
                            fromTime = monCard.getToTime();
                        }
                    }
                    Date nextMonth = TimeUtil.nextMonth(fromTime);
                    int dailyBonusKoin = Util.monthlyCardDailyBonusKoin(i);
                    monthlyCardDao.insert(null, null, logId, nextMonth, username, serverId, i, Util.goldItemFmt(dailyBonusKoin));

                    // Bonus initial koin
                    int bonusKoin = Util.monthlyCardFirstBonusKoin(i);
                    UserKoin userKoin = new UserKoin();
                    userKoin.setServerId(serverId);
                    userKoin.setUsername(username);
                    userKoin.setKoin(bonusKoin);
                    userKoin.setKoinInit(bonusKoin);

                    // Events
                    commonService.checkEvents(username, serverId, cp, bonusKoin);

                    newKoin = curKoin + bonusKoin;
                    logNapKoinDao.insert(topupType, vnd, username, bonusKoin, bonusKoin, curKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

                    // Check VIP overstepped
                    int vip = commonService.checkVip(user, serverId, bonusKoin);
                    userKoin.setVip(vip);
                    userDao.addKoin(userKoin);

                    status = Status.SUCCESS;
                    desc = Lang.get("moncard.purchase.ok.2", Util.monthlyCardName(i), new SimpleDateFormat("dd/MM/yyyy").format(nextMonth), dailyBonusKoin);

                    redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(topupType.getValue(), user1.getId(), user.getUsername(), desc, vnd, bonusKoin, bonusKoin, 0, 0, cp, false)));

                    topupKoin = false;
                    String mergedItems = Util.mergeItemsFmt(Util.goldItemFmt(bonusKoin), Util.vipExpItemFmt(bonusKoin));
                    userMailDao.sendMail(user1.getId(),
                            mergedItems,
                            new String[]{"system.mail"},
                            new Object[]{"moncard.purchase.ok.2", Util.monthlyCardName(i), new SimpleDateFormat("dd/MM/yyyy").format(nextMonth), dailyBonusKoin},
                            true,
                            "eventId:" + Util.monthlyCardEventId(i));

                    // Today is received
                    //monthlyCardDao.insertReceived(user1.getId(), i);
                    commonService.receiveMonCard(user1);
                }
            }
        } else if (Util.isEventTopup(data)) {
            String result = eventService.buy(serverId, data, desc, cp);
            if (result != null) {
                desc = result;
                if (!result.startsWith("!")) {
                    // Events
                    commonService.checkEvents(username, serverId, cp, 0);

                    logNapKoinDao.insert(topupType, vnd, username, 0, 0, curKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());
                    status = Status.SUCCESS;
                }
            }
            topupKoin = false;
        }

        if (topupKoin) {
            status = Status.SUCCESS;
            desc = logNapKoin(username, cp, serverId, vnd, koin, topupType);
        }

        return Message.build(log, status, desc);
    }

    private String logNapKoin(String username, String cp, int serverId, int vnd, int koin, TopupType topupType) {
        User user = userDao.selectUser(username);
        User1 user1 = userDao.selectUser1(user.getId(), serverId);
        logNapKoinDao.insert(topupType, vnd, username, 0, 0, 0, 0, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());
        return "OK";
    }

    private String logNapKoin_BACKUP(String username, String cp, int serverId, int vnd, int koin, TopupType topupType) throws IOException {
        String desc;
        User user = userDao.selectUser(username);
        User1 user1 = userDao.selectUser1(user.getId(), serverId);

        UserKoin userKoin = new UserKoin();
        userKoin.setServerId(serverId);
        userKoin.setUsername(username);
        int currentKoin = userDao.getCurrentKoin(userKoin);

        int koinInit = koin; // Without any special offers
        int vipExp = koinInit;

        boolean firstGoldTopup = !logNapKoinDao.hasFirstGoldTopup(username, serverId);
        if (firstGoldTopup) {
            koin += koinInit; // x2
        }
        if (Const.Event.TOPUP_X2_GOLD_ENABLED && TimeUtil.isNowBetween("2020-10-21 00:00:00", "2020-10-27 23:59:59")) {
            String key = Const.Cache.EVENT_KEY.replace("<eventId>", "TOPUP_X2_GOLD");
            int userId = user1.getId();
            String hashKey = userId + ":" + koinInit;
            String bought = redisRepo.hGet(key, hashKey);
            if (bought == null) {
                redisRepo.hSet(key, hashKey, "1", 10 * Const.ONE_DAY_SEC);
                if (!firstGoldTopup) {
                    koin += koinInit; // x2
                }
            }
        }

        // Events
        commonService.checkEvents(username, serverId, cp, koin);

        int newKoin = currentKoin + koin;
        logNapKoinDao.insert(topupType, vnd, username, koinInit, koin, currentKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

        // Check VIP overstepped
        int vip = commonService.checkVip(user, serverId, vipExp);
        userKoin.setVip(vip);

        userKoin.setKoin(koin);
        userKoin.setKoinInit(vipExp);
        userDao.addKoin(userKoin);

        desc = firstGoldTopup
                ? Lang.get("topup.gold.success.0", koin, currentKoin, newKoin)
                : Lang.get("topup.gold.success.1", koin, currentKoin, newKoin);

        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(topupType.getValue(), user1.getId(), user.getUsername(), desc, vnd, koin, vipExp, 0, 0, cp, false)));

        return desc;
    }
}
