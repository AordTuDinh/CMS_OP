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
import net.k2.dao.model.Ibanking;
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
public class IbankingController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final IbankingDao ibankingDao;
    private final LogNapKoinDao logNapKoinDao;
    private final VipFirstTopupDao vipFirstTopupDao;
    private final UserDao userDao;
    private final ConfigDao configDao;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;
    private final MygApi mygApi;
    private final CommonService commonService;

    @Autowired
    public IbankingController(IbankingDao ibankingDao,
                              LogNapKoinDao logNapKoinDao,
                              VipFirstTopupDao vipFirstTopupDao,
                              UserDao userDao,
                              ConfigDao configDao,
                              ObjectMapper mapper,
                              RedisRepo redisRepo,
                              MygApi mygApi,
                              CommonService commonService) {
        this.ibankingDao = ibankingDao;
        this.logNapKoinDao = logNapKoinDao;
        this.vipFirstTopupDao = vipFirstTopupDao;
        this.userDao = userDao;
        this.configDao = configDao;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
        this.mygApi = mygApi;
        this.commonService = commonService;
    }

    @RequestMapping(value = "/bankUrl")
    public Message getBankUrl(
            @RequestParam String username,
            @RequestParam Integer money,
            @RequestParam String type,
            @RequestParam String cp,
            @RequestParam Integer serverId,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        serverId = userDao.unifyServerId(username, serverId);
        Result result = mygApi.getBankUrl(username, money, type, cp, serverId);
        Message message = new Message();
        message.setStatus(result.getStatus().getValue());
        message.setDesc(result.getMessage());
        log.info(String.valueOf(message));
        return message;
    }

    @RequestMapping(value = "/ibanking2")
    public Message ibanking2(
            @RequestParam String transId,
            @RequestParam Integer money,
            @RequestParam String checksum,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc;

        if (Util.isValidChecksum(transId + money, checksum)) {
            Ibanking ibanking = ibankingDao.selectIbanking(transId);
            if (ibanking == null) {
                desc = "Giao dịch không tồn tại";
            } else {
                synchronized (IbankingController.class) {
                    status = Status.SUCCESS;
                    String username = ibanking.getUsername();
                    String cp = ibanking.getCp();
                    int serverId = ibanking.getServerId();
                    int moneyDB = ibanking.getMoney();
                    if (moneyDB > 0) {
                        //desc = "Giao dịch đã thành công !";
                        desc = ibanking.getMessage();
                    } else {
                        ibanking.setMoney(money);
                        desc = logNapKoin(username, cp, serverId, money);
                        ibanking.setMessage(desc);
                        ibankingDao.updateOnSuccess(ibanking);
                    }
                }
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

    @RequestMapping(value = "/ibanking")
    public Message ibanking(
            @RequestParam String transId,
            @RequestParam Integer money,
            @RequestParam String username,
            @RequestParam String checksum,
            String cp,
            Integer serverId,
            @RequestParam(required = false) String data,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc;
        String provider = "MYG";
        if (cp.equalsIgnoreCase("APPOTA")) {
            provider = cp;
        }

        if (Util.isValidChecksum(transId + money + username, checksum)) {
            serverId = userDao.unifyServerId(username, serverId);
            Ibanking ibanking = ibankingDao.selectIbanking(transId);
            if (ibanking == null) {
                status = Status.SUCCESS;
                ibankingDao.insert(transId, null, money, username, cp, serverId, provider);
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
        int koinInit = Util.ibanking2Koin(money, exchangeRates);
        int koin = koinInit;

        // special offers (1)
        boolean isFirstNap = false;
        int firstNapBonusPercent = 0;
        Config.SOFirstNap soFirstNap = mapper.readValue(configDao.select("special_offers_first_bank"), Config.SOFirstNap.class);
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
        Config.SOBank soTime = mapper.readValue(configDao.select("special_offers_bank"), Config.SOBank.class);
        if (TimeUtil.isNowBetween(soTime.getFromTime(), soTime.getToTime())) {
            Config.SOBank.BankType bonusPercents = soTime.getBonusPercents();
            switch (money) {
                case 2000000:
                    soTimeBonusPercent = bonusPercents.getBank2000();
                    break;
                case 1000000:
                    soTimeBonusPercent = bonusPercents.getBank1000();
                    break;
                case 500000:
                    soTimeBonusPercent = bonusPercents.getBank500();
                    break;
                case 300000:
                    soTimeBonusPercent = bonusPercents.getBank300();
                    break;
                case 200000:
                    soTimeBonusPercent = bonusPercents.getBank200();
                    break;
                case 100000:
                    soTimeBonusPercent = bonusPercents.getBank100();
                    break;
                case 50000:
                    soTimeBonusPercent = bonusPercents.getBank50();
                    break;
                case 30000:
                    soTimeBonusPercent = bonusPercents.getBank30();
                    break;
                case 20000:
                    soTimeBonusPercent = bonusPercents.getBank20();
                    break;
                case 10000:
                    soTimeBonusPercent = bonusPercents.getBank10();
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

        // Events
        commonService.checkEvents(username, serverId, cp, koinInit);

        int newKoin = currentKoin + koin;
        TopupType type = TopupType.IBANKING;
        logNapKoinDao.insert(type, money, username, koinInit, koin, currentKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

        // Check VIP overstepped
        int vip = commonService.checkVip(user, serverId, koinInit);
        userKoin.setVip(vip);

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
                                //|| nextVipFirstTopupSO
                                ? "≡Tổng: " + koin + " GOLD.\n" : "") +
                        "Số GOLD trước khi nạp: %d, sau khi nạp: %d.",
                koinInit, username, currentKoin, newKoin);

        int sumKoinInitNow = sumKoinInit + koinInit;
        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(type.getValue(), user1.getId(), user.getUsername(), desc, money, koin, koinInit, sumKoinInitNow, sumKoinInitNow, cp, isFirstNap)));

        return desc;
    }

}
