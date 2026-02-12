package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.*;
import net.k2.component.Lang;
import net.k2.controller.bean.Config;
import net.k2.controller.bean.Message;
import net.k2.controller.bean.MessageNap;
import net.k2.controller.bean.PubNap;
import net.k2.dao.*;
import net.k2.dao.model.*;
import net.k2.myg.MygApi;
import net.k2.service.CommonService;
import net.k2.service.EventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@RestController
public class IapController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final IapDao iapDao;
    private final MonthlyCardDao monthlyCardDao;
    private final LogNapKoinDao logNapKoinDao;
    private final VipFirstTopupDao vipFirstTopupDao;
    private final UserMailDao userMailDao;
    private final EventDao eventDao;
    private final UserDao userDao;
    private final ConfigDao configDao;
    private final RestTemplate restTemplate;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;
    private final MygApi mygApi;
    private final EventService eventService;
    private final CommonService commonService;

    @Value("${myg_auth}")
    private Boolean MYG;

    @Autowired
    public IapController(IapDao iapDao,
                         MonthlyCardDao monthlyCardDao,
                         LogNapKoinDao logNapKoinDao,
                         VipFirstTopupDao vipFirstTopupDao,
                         UserMailDao userMailDao,
                         EventDao eventDao,
                         UserDao userDao,
                         ConfigDao configDao,
                         RestTemplate restTemplate,
                         ObjectMapper mapper,
                         RedisRepo redisRepo,
                         MygApi mygApi,
                         EventService eventService,
                         CommonService commonService) {
        this.iapDao = iapDao;
        this.monthlyCardDao = monthlyCardDao;
        this.logNapKoinDao = logNapKoinDao;
        this.vipFirstTopupDao = vipFirstTopupDao;
        this.userMailDao = userMailDao;
        this.eventDao = eventDao;
        this.userDao = userDao;
        this.configDao = configDao;
        this.restTemplate = restTemplate;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
        this.mygApi = mygApi;
        this.eventService = eventService;
        this.commonService = commonService;
    }

    @RequestMapping(value = "/iap")
    public Message iap(
            @RequestParam String transId,
            @RequestParam Integer money,
            @RequestParam String username,
            @RequestParam String response,
            @RequestParam String checksum,
            String cp,
            Integer serverId,
            Integer os, // 0:iOS - 1:Android
            Integer sandbox,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String data,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc = null;
        Message message = new MessageNap();

        if (Util.isValidChecksum(transId + money + username + response, checksum)) {
            serverId = userDao.unifyServerId(username, serverId);

            boolean monthlyCard = false;
            int monCardValue = 0;
            List<Integer> inactiveTypes = new ArrayList<>();
            if ("monthlycard".equalsIgnoreCase(type)) {
                monthlyCard = true;
                monCardValue = Util.usd2MonthlyCardValue(money);

                inactiveTypes = commonService.getInactiveTypes(username, serverId);
                if (inactiveTypes.size() == 0) {
                    desc = Lang.get("moncard.error.all.types.purchased", Const.MONTHLY_CARD_TYPES.length);
                    return Message.build(log, status, desc);
                } else if (!inactiveTypes.contains(monCardValue)) {
                    desc = Lang.get("moncard.error.purchased.already", Util.monthlyCardName(monCardValue));
                    return Message.build(log, status, desc);
                }
            }

            Iap iap = iapDao.selectIap(transId);
            if (iap == null) {
                status = Status.SUCCESS;
                boolean isSandbox = (sandbox == 1);
                int iapId = iapDao.insertAndReturnId(transId, /*rematchIapMoney(money)*/money, username, cp, serverId, response, os, isSandbox);

                boolean gotoDefault = true;

                User user = userDao.selectUser(username);
                User1 user1 = userDao.selectUser1(user.getId(), serverId);
                int curKoin = user1.getGem();
                int newKoin = curKoin;
                int vnd = money * Const.USD_VND_RATIO;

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
                            monthlyCardDao.insert(null, iapId, null, nextMonth, username, serverId, i, Util.goldItemFmt(Util.monthlyCardDailyBonusKoin(i)));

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
                            logNapKoinDao.insert(TopupType.IAP_MONCARD, monCardValue, username, bonusKoin, bonusKoin, curKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

                            // Check VIP overstepped
                            int vip = commonService.checkVip(user, serverId, bonusKoin);
                            userKoin.setVip(vip);
                            userDao.addKoin(userKoin);

                            status = Status.SUCCESS;
                            desc = Lang.get("moncard.purchase.ok.1", Util.monthlyCardName(monCardValue));

                            redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(TopupType.IAP_MONCARD.getValue(), user1.getId(), user.getUsername(), desc, monCardValue, bonusKoin, bonusKoin, 0, 0, cp, false)));

                            gotoDefault = false;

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

                            logNapKoinDao.insert(TopupType.IAP_PACK, vnd, username, 0, 0, curKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());
                            status = Status.SUCCESS;
                        }
                    }
                    gotoDefault = false;
                }

                if (gotoDefault) {
                    status = Status.SUCCESS;
                    message = logNapKoin(username, cp, serverId, money, os);
                }

                if (!isSandbox && MYG) {
                    mygApi.inputIAPLog(transId, username, os, /*rematchIapMoney(money)*/money * Const.USD_VND_RATIO);
                }
            } else {
                desc = Lang.get("transaction.ok.before");
            }
        } else {
            desc = "!checksum";
        }

        message.setStatus(status.getValue());
        if (desc != null) {
            message.setDesc(desc);
        }
        log.info(String.valueOf(message));
        return message;
    }

    private Message logNapKoin(String username, String cp, int serverId, int money, int os) throws IOException {
        String desc;
        User user = userDao.selectUser(username);
        User1 user1 = userDao.selectUser1(user.getId(), serverId);

        UserKoin userKoin = new UserKoin();
        userKoin.setServerId(serverId);
        userKoin.setUsername(username);
        int currentKoin = userDao.getCurrentKoin(userKoin);

        Config.ExchangeRates exchangeRates = mapper.readValue(configDao.select("exchange_rates"), Config.ExchangeRates.class);
        int koinInit = Util.iap2Koin(money, exchangeRates);
        int koin = koinInit;
        int vipExp = koinInit;

        /*
        // special offers (1) (OFF)
        boolean isFirstNap = false;
        int firstNapBonusPercent = 0;
        Config.SOFirstNap soFirstNap = mapper.readValue(configDao.select("special_offers_first_iap"), Config.SOFirstNap.class);
        if (Util.isNowBetween(soFirstNap.getFromTime(), soFirstNap.getToTime())) {
            if (!logNapKoinDao.hasFirstTopup(username, serverId)) {
                isFirstNap = true;
                firstNapBonusPercent = soFirstNap.getBonusPercent();
                koin += koinInit * firstNapBonusPercent / 100;
            }
        }
        */

        /*
        // special offers (2) (OFF)
        boolean inSOTime = false;
        int soTimeBonusPercent = 0;
        Config.SOIap soTime = mapper.readValue(configDao.select("special_offers_iap"), Config.SOIap.class);
        if (Util.isNowBetween(soTime.getFromTime(), soTime.getToTime())) {
            Config.SOIap.IapType bonusPercents = soTime.getBonusPercents();
            switch (money) {
                case 450:
                    soTimeBonusPercent = bonusPercents.getIap450();
                    break;
                case 220:
                    soTimeBonusPercent = bonusPercents.getIap220();
                    break;
                case 100:
                    soTimeBonusPercent = bonusPercents.getIap100();
                    break;
                case 70:
                    soTimeBonusPercent = bonusPercents.getIap70();
                    break;
                case 50:
                    soTimeBonusPercent = bonusPercents.getIap50();
                    break;
                case 30:
                    soTimeBonusPercent = bonusPercents.getIap30();
                    break;
                case 20:
                    soTimeBonusPercent = bonusPercents.getIap20();
                    break;
                case 10:
                    soTimeBonusPercent = bonusPercents.getIap10();
                    break;
                case 5:
                    soTimeBonusPercent = bonusPercents.getIap5();
                    break;
                case 2:
                    soTimeBonusPercent = bonusPercents.getIap2();
                    break;
                case 1:
                    soTimeBonusPercent = bonusPercents.getIap1();
                    break;
            }
            inSOTime = true;
            koin += koinInit * soTimeBonusPercent / 100;
        }
        */

        /*
        // special offers (3) (OFF)
        boolean inThresholdSO = false;
        int thresholdSOBonusPercent = 0;
        int sumKoin = logNapKoinDao.sumKoin(username, serverId);
        int sumKoinInit = userDao.getCurrentKoinVip(userKoin); // logNapKoinDao.sumKoinInit(username, serverId);
        if (!isFirstNap) {
            Config.SOTopupThreshold topupThreshold = mapper.readValue(configDao.select("special_offers_topup_thresholds"), Config.SOTopupThreshold.class);
            if (Util.isNowBetween(topupThreshold.getFromTime(), topupThreshold.getToTime())) {
                Config.SOTopupThreshold.Thresholds thresholds = topupThreshold.getThresholds();
                int[] golds = thresholds.getGolds();
                int[] bonusPercents = thresholds.getBonusPercents();
                int index = Util.overstepThreshold(sumKoinInit, sumKoinInit + koinInit, golds);
                if (index != -1) {
                    thresholdSOBonusPercent = bonusPercents[index];
                    inThresholdSO = true;
                    koin += koinInit * thresholdSOBonusPercent / 100;
                }
            }
        }
        */

        /*
        // special offers (4) (OFF)
        boolean vipFirstTopupSO = false;
        boolean nextVipFirstTopupSO = false;
        if (!isFirstNap) {
            if (false/*Util.vipExp2Vip(sumKoinInit) >= 7*) { // VIP 7 or above
                if (!vipFirstTopupDao.exist(username, serverId)) {
                    vipFirstTopupDao.insert(username, serverId, sumKoinInit);
                    vipFirstTopupSO = true;
                    koin += koinInit;
                }
            } else {
                nextVipFirstTopupSO = true;
            }
        }
        */

        boolean firstGoldTopup = !logNapKoinDao.hasFirstGoldTopup(username, serverId);
        if (firstGoldTopup) {
            koin += koinInit; // x2
        }

        // Events
        commonService.checkEvents(username, serverId, cp, koin);

        int newKoin = currentKoin + koin;
        TopupType type = Util.osInt2TopupType(os);
        //money = rematchIapMoney(money) * Const.USD_VND_RATIO;
        logNapKoinDao.insert(type, money, username, koinInit, koin, currentKoin, newKoin, cp, serverId, Util.osInt2OSStr(os), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

        // Check VIP overstepped
        int vip = commonService.checkVip(user, serverId, vipExp);
        userKoin.setVip(vip);

        userKoin.setKoin(koin);
        userKoin.setKoinInit(koinInit);
        userDao.addKoin(userKoin);

        //nextVipFirstTopupSO = (nextVipFirstTopupSO && Util.vipExp2Vip(sumKoinInit) >= 7);
        desc = firstGoldTopup
                ? Lang.get("topup.gold.success.0", koin, currentKoin, newKoin)
                : Lang.get("topup.gold.success.1", koin, currentKoin, newKoin);
        //((isFirstNap && firstNapBonusPercent > 0) ? "≡Nạp VÀNG lần đầu: +" + firstNapBonusPercent + "%%.\n" : "") +
        //(inSOTime ? "≡Trong thời gian khuyến mại: +" + soTimeBonusPercent + "%%.\n" : "") +
        //(inThresholdSO ? "≡Lần nạp này bạn vượt mức nạp tiền: +" + thresholdSOBonusPercent + "%%.\n" : "") +
        //(vipFirstTopupSO ? "≡Thưởng X2 GOLD cho lần nạp đầu tiên vượt VIP 7.\n" : "") +
        //(nextVipFirstTopupSO ? "≡Bạn đã vượt VIP 7. Lần nạp tiếp theo sẽ được x2 GOLD.\n" : "") +
        //(isFirstNap
        //        || inSOTime
        //        || inThresholdSO
        //        //|| vipFirstTopupSO
        //        || firstGoldTopup
        //        ? "≡Tổng: " + koin + " VÀNG.\n" : "") +

        //int sumKoinInitNow = sumKoinInit + koinInit;
        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(type.getValue(), user1.getId(), user.getUsername(), desc, money, koin, vipExp, /*sumKoinInitNow*/0, /*sumKoinInitNow*/0, cp, /*isFirstNap*/false)));

        MessageNap message = new MessageNap();
        message.setDesc(desc);
        message.setGem(koin);
        message.setGemBefore(currentKoin);
        message.setGemAfter(newKoin);
        return message;
    }

    private int rematchIapMoney(int usd) {
        switch (usd) {
            case 100:
                return 140;
            case 220:
                return 350;
            case 450:
                return 750;
        }
        return usd;
    }
}
