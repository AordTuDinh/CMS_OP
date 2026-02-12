package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.Status;
import net.k2.TimeUtil;
import net.k2.TopupType;
import net.k2.Util;
import net.k2.controller.bean.Config;
import net.k2.controller.bean.Message;
import net.k2.controller.bean.PubNap;
import net.k2.dao.*;
import net.k2.dao.model.Scoin;
import net.k2.dao.model.User;
import net.k2.dao.model.User1;
import net.k2.dao.model.UserKoin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

@RestController
public class ScoinController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final ScoinDao scoinDao;
    private final LogNapKoinDao logNapKoinDao;
    private final UserDao userDao;
    private final ConfigDao configDao;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;

    @Autowired
    public ScoinController(ScoinDao scoinDao,
                           LogNapKoinDao logNapKoinDao,
                           UserDao userDao,
                           ConfigDao configDao,
                           ObjectMapper mapper,
                           RedisRepo redisRepo) {
        this.scoinDao = scoinDao;
        this.logNapKoinDao = logNapKoinDao;
        this.userDao = userDao;
        this.configDao = configDao;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
    }

    @RequestMapping(value = "/scoin")
    public Message scoin(
            @RequestParam String sohaId,
            @RequestParam Integer serverId,
            @RequestParam Integer scoin,
            @RequestParam String orderId,
            @RequestParam String checksum,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc;

        String cp = "soha";
        String username = Util.usernameSoha(sohaId);

        if (Util.isValidChecksum(sohaId + serverId + scoin + orderId, checksum)) {
            serverId = userDao.unifyServerId(username, serverId);
            Scoin obj = scoinDao.selectScoin(orderId);
            if (obj == null) {
                status = Status.SUCCESS;
                scoinDao.insert(username, cp, serverId, request.getQueryString(), scoin, true, orderId);
                int money = scoin2Money(scoin);
                desc = logNapKoin(username, cp, serverId, money);
            } else {
                desc = "Giao dịch thanh toán này đã thành công trước đó rồi nhé!";
            }
        } else {
            desc = "!checksum";
        }

        Message message = new Message();
        message.setStatus(status.getValue());
        message.setDesc(desc);
        log.info(String.valueOf(message));
        return message;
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
        int sumKoinInit = logNapKoinDao.sumKoinInit(username, serverId);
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

        int newKoin = currentKoin + koin;
        TopupType type = TopupType.SCOIN;
        logNapKoinDao.insert(type, money, username, koinInit, koin, currentKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

        userKoin.setKoin(koin);
        userKoin.setKoinInit(koinInit);
        userDao.addKoin(userKoin);

        desc = String.format("Bạn đã nạp %d GOLD vào t/k [%s] thành công.\n" +
                        ((isFirstNap && firstNapBonusPercent > 0) ? "≡Nạp lần đầu: +" + firstNapBonusPercent + "%%.\n" : "") +
                        (inSOTime ? "≡Trong thời gian khuyến mại: +" + soTimeBonusPercent + "%%.\n" : "") +
                        (inThresholdSO ? "≡Lần nạp này bạn vượt mức nạp tiền: +" + thresholdSOBonusPercent + "%%.\n" : "") +
                        (isFirstNap || inSOTime || inThresholdSO ? "≡Tổng: " + koin + " GOLD.\n" : "") +
                        "Số GOLD trước khi nạp: %d, sau khi nạp: %d.",
                koinInit, username, currentKoin, newKoin);
        int sumKoinInitNow = sumKoinInit + koinInit;
        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(type.getValue(), user1.getId(), user.getUsername(), desc, money, koin, koinInit, sumKoinInitNow, sumKoinInitNow, cp, isFirstNap)));
        return desc;
    }

    private int scoin2Money(int scoin) {
        switch (scoin) {
            case 10:
            case 20:
            case 50:
            case 100:
            case 200:
            case 500:
                return scoin * 1000;
            default:
                return 0;
        }
    }

}
