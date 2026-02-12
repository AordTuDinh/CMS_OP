package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import net.k2.*;
import net.k2.controller.bean.Config;
import net.k2.controller.bean.PubNap;
import net.k2.dao.*;
import net.k2.dao.model.User;
import net.k2.dao.model.User1;
import net.k2.dao.model.UserKoin;
import net.k2.myg.MygApi;
import net.k2.myg.bean.Result;
import net.k2.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

@RestController
public class BitXuController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final BitXuDao bitXuDao;
    private final LogNapKoinDao logNapKoinDao;
    private final VipFirstTopupDao vipFirstTopupDao;
    private final UserDao userDao;
    private final ConfigDao configDao;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;
    private final MygApi mygApi;
    private final CommonService commonService;

    @Autowired
    public BitXuController(BitXuDao bitXuDao,
                           LogNapKoinDao logNapKoinDao,
                           VipFirstTopupDao vipFirstTopupDao,
                           UserDao userDao,
                           ConfigDao configDao,
                           ObjectMapper mapper,
                           RedisRepo redisRepo,
                           MygApi mygApi,
                           CommonService commonService) {
        this.bitXuDao = bitXuDao;
        this.logNapKoinDao = logNapKoinDao;
        this.vipFirstTopupDao = vipFirstTopupDao;
        this.userDao = userDao;
        this.configDao = configDao;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
        this.mygApi = mygApi;
        this.commonService = commonService;
    }

    @RequestMapping(value = "/bitXuBalance")
    public int balance(
            @RequestParam String username,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        username = getUsernameLinkIfAvailable(username);
        int balance = mygApi.getBalance(username);
        log.info("Balance: " + balance);
        return balance;
    }

    @RequestMapping(value = "/bitXu", produces = "text/plain;charset=UTF-8")
    public String bitXu(
            @RequestParam String username,
            String cp,
            @RequestParam Integer serverId,
            @RequestParam Integer bitXu,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String desc = "Hệ thống đang bận :(.\nBạn hãy thử lại sau ít phút.";
        Pair<String, String> cps = Util.splitCP(cp);
        cp = cps.l;

        RetObj obj = topupMygBitXu(username, bitXu);

        if (obj != null) {
            serverId = Util.normalizeServerId(serverId);
            serverId = userDao.unifyServerId(username, serverId);
            bitXuDao.insert(username, cp, serverId, obj.getResponse(), bitXu, obj.isSuccess());
            if (obj.isSuccess()) {
                int money = bitXu2Money(bitXu);
                desc = logNapKoin(username, cp, serverId, money);
            } else {
                String message = obj.getMessage();
                if (message != null) {
                    desc = message;
                }
            }
        }

        log.info(String.valueOf(obj));
        return desc;
    }

    private String logNapKoin(String username, String cp, int serverId, int money) throws IOException {
        String desc;
        User user = userDao.selectUser(username);
        User1 user1 = userDao.selectUser1(user.getId(), serverId);

        UserKoin userKoin = new UserKoin();
        userKoin.setServerId(serverId);
        userKoin.setUsername(username);
        int currentKoin = userDao.getCurrentKoin(userKoin);

        Config.ExchangeRates exchangeRates = mapper.readValue(configDao.select("exchange_rates"), Config.ExchangeRates.class);
        int koinInit = Util.card2Koin(money, exchangeRates);
        int koin = koinInit;

        // special offers (1)
        boolean isFirstNap = false;
        int firstNapBonusPercent = 0;
        Config.SOFirstNap soFirstNap = mapper.readValue(configDao.select("special_offers_first_card"), Config.SOFirstNap.class);
        if (TimeUtil.isNowBetween(soFirstNap.getFromTime(), soFirstNap.getToTime())) {
            if (!logNapKoinDao.hasFirstTopup(username, serverId)) {
                isFirstNap = true;
                firstNapBonusPercent = soFirstNap.getBonusPercent();
                koin += koinInit * firstNapBonusPercent / 100;
            }
        }

        // special offers (2)
        boolean inSOTime = false;
        int soTimeBonusPercent = 0;
        Config.SOCard soTime = mapper.readValue(configDao.select("special_offers_card"), Config.SOCard.class);
        if (TimeUtil.isNowBetween(soTime.getFromTime(), soTime.getToTime())) {
            Config.SOCard.CardType bonusPercents = soTime.getBonusPercents();
            switch (money) {
                case 1000000:
                    soTimeBonusPercent = bonusPercents.getCard1000();
                    break;
                case 500000:
                    soTimeBonusPercent = bonusPercents.getCard500();
                    break;
                case 300000:
                    soTimeBonusPercent = bonusPercents.getCard300();
                    break;
                case 200000:
                    soTimeBonusPercent = bonusPercents.getCard200();
                    break;
                case 100000:
                    soTimeBonusPercent = bonusPercents.getCard100();
                    break;
                case 50000:
                    soTimeBonusPercent = bonusPercents.getCard50();
                    break;
                case 30000:
                    soTimeBonusPercent = bonusPercents.getCard30();
                    break;
                case 20000:
                    soTimeBonusPercent = bonusPercents.getCard20();
                    break;
                case 10000:
                    soTimeBonusPercent = bonusPercents.getCard10();
                    break;
            }
            inSOTime = true;
            koin += koinInit * soTimeBonusPercent / 100;
        }

        // special offers (3)
        boolean inThresholdSO = false;
        int thresholdSOBonusPercent = 0;
        int sumKoin = logNapKoinDao.sumKoin(username, serverId);
        int sumKoinInit = userDao.getCurrentKoinVip(userKoin); // logNapKoinDao.sumKoinInit(username, serverId);
        if (!isFirstNap) {
            Config.SOTopupThreshold topupThreshold = mapper.readValue(configDao.select("special_offers_topup_thresholds"), Config.SOTopupThreshold.class);
            if (TimeUtil.isNowBetween(topupThreshold.getFromTime(), topupThreshold.getToTime())) {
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

        /*
        // special offers (4)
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

        int newKoin = currentKoin + koin;
        TopupType type = TopupType.BIT_XU;
        logNapKoinDao.insert(type, money, username, koinInit, koin, currentKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

        userKoin.setKoin(koin);
        userKoin.setKoinInit(koinInit);
        userDao.addKoin(userKoin);

        //nextVipFirstTopupSO = (nextVipFirstTopupSO && Util.vipExp2Vip(sumKoinInit) >= 7);
        desc = String.format("Bạn đã nạp %d GOLD vào t/k [%s] thành công.\n" +
                        ((isFirstNap && firstNapBonusPercent > 0) ? "≡Nạp lần đầu: +" + firstNapBonusPercent + "%%.\n" : "") +
                        (inSOTime ? "≡Trong thời gian khuyến mại: +" + soTimeBonusPercent + "%%.\n" : "") +
                        (inThresholdSO ? "≡Lần nạp này bạn vượt mức nạp tiền: +" + thresholdSOBonusPercent + "%%.\n" : "") +
                        //(vipFirstTopupSO ? "≡Thưởng X2 GOLD cho lần nạp đầu tiên vượt VIP 7.\n" : "") +
                        //(nextVipFirstTopupSO ? "≡Bạn đã vượt VIP 7. Lần nạp tiếp theo sẽ được x2 GOLD.\n" : "") +
                        (isFirstNap
                                || inSOTime
                                || inThresholdSO
                                //|| vipFirstTopupSO
                                ? "≡Tổng: " + koin + " GOLD.\n" : "") +
                        "Số GOLD trước khi nạp: %d, sau khi nạp: %d.",
                koinInit, username, currentKoin, newKoin);

        int sumKoinInitNow = sumKoinInit + koinInit;
        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(type.getValue(), user1.getId(), user.getUsername(), desc, money, koin, koinInit, sumKoinInitNow, sumKoinInitNow, cp, isFirstNap)));

        return desc;
    }

    private RetObj topupMygBitXu(String username, int bitXu) {
        username = getUsernameLinkIfAvailable(username);
        RetObj obj;
        try {
            Result topup = mygApi.buyItem(username, bitXu);
            obj = new RetObj(String.valueOf(topup));
            if (topup.getStatus() == Status.SUCCESS) {
                obj.setSuccess(true);
            } else {
                String message = topup.getMessage();
                obj.setSuccess(false);
                obj.setMessage(message);
            }
        } catch (Exception e) {
            obj = new RetObj(e.getMessage());
            obj.setSuccess(false);
            obj.setMessage("Hệ thống đang bận. Bạn hãy thử lại sau ít phút.");
            log.error("EXCEPTION ▶ " + obj, e);
        }
        return obj;
    }

    private String getUsernameLinkIfAvailable(String username) {
        if (Util.isDtqUser(username)) {
            User user = userDao.selectUser(username);
            String usernameLink = user.getUsernameLink();
            if (!Util.isEmpty(usernameLink)) {
                return usernameLink;
            }
        } else {
            return commonService.getMygUsername(username);
        }
        return username;
    }

    private int bitXu2Money(int bitXu) {
        switch (bitXu) {
            case 90:
                return 10000;
            case 180:
                return 20000;
            case 270:
                return 30000;
            case 450:
                return 50000;
            case 900:
                return 100000;
            case 1800:
                return 200000;
            case 2700:
                return 300000;
            case 4500:
                return 500000;
            case 9000:
                return 1000000;
            default:
                return 0;
        }
    }

    @Data
    private class RetObj {
        private final String response;
        private boolean success;
        private String message;
    }

}
