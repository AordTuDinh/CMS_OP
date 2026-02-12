package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.*;
import net.k2.controller.bean.Config;
import net.k2.controller.bean.Message;
import net.k2.controller.bean.PubNap;
import net.k2.dao.*;
import net.k2.dao.model.Sms;
import net.k2.dao.model.User;
import net.k2.dao.model.User1;
import net.k2.dao.model.UserKoin;
import net.k2.service.CommonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
public class SmsController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final SmsDao smsDao;
    private final LogNapKoinDao logNapKoinDao;
    private final VipFirstTopupDao vipFirstTopupDao;
    private final UserDao userDao;
    private final ConfigDao configDao;
    private final UserUdidDao userUdidDao;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;
    private final CommonService commonService;

    @Autowired
    public SmsController(SmsDao smsDao,
                         LogNapKoinDao logNapKoinDao,
                         VipFirstTopupDao vipFirstTopupDao,
                         UserDao userDao,
                         ConfigDao configDao,
                         UserUdidDao userUdidDao,
                         ObjectMapper mapper,
                         RedisRepo redisRepo,
                         CommonService commonService) {
        this.smsDao = smsDao;
        this.logNapKoinDao = logNapKoinDao;
        this.vipFirstTopupDao = vipFirstTopupDao;
        this.userDao = userDao;
        this.configDao = configDao;
        this.userUdidDao = userUdidDao;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
        this.commonService = commonService;
    }

    @RequestMapping("/sms")
    public Message sms(
            @RequestParam String sender,
            @RequestParam String recipient,
            @RequestParam String mo,
            @RequestParam String moId,
            @RequestParam String checksum,
            @RequestParam(required = false, defaultValue = "") String from,
            @RequestParam(required = false) String player,
            @RequestParam(required = false) Integer serverId,
            @RequestParam(required = false) String data,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc;

        if (Util.isValidChecksum(sender + recipient + mo + moId, checksum)) {
            Sms sms = smsDao.insert(sender, recipient, mo, moId);

            String cp = from;
            String action, username = null;
            try {
                if (from.equalsIgnoreCase("APPOTA")) {
                    action = "NAP";
                    username = player;
                } else {
                    action = "NAP";
                    if (recipient.equals("9029")) {
                        // mobi:    BX MG NAP[X] DTQ username serverId          -> 9029 (X = [10, 20, 30, 50])
                        // vina:    BX MG NAP[X] DTQ username serverId          -> 9029
                        // vtt:     QK [Y] MG DTQ username serverId             -> 9029 (Y = [10000, 20000, 30000, 50000, 100000]
                        // vtt:     BX TT NAP[X] MG DTQ@[username]@[serverId]   -> 9029 // 2018.06.09
                        String mobiVinaPattern = "^(?:VOL|BX) +MG +NAP(\\d+) +DTQ +(\\w+)(?: *)(\\d*)";
                        Matcher matcher = Pattern.compile(mobiVinaPattern, Pattern.CASE_INSENSITIVE).matcher(mo);
                        int smsIdx = 0;
                        if (matcher.find()) {
                            smsIdx = Integer.parseInt(matcher.group(1));
                            username = matcher.group(2);
                            String serverIdStr = matcher.group(3);
                            serverId = Util.isEmpty(serverIdStr) ? 1 : Integer.parseInt(serverIdStr);
                        } else {
                            String vttPattern = "^QK +(\\d+)000 +MG +DTQ +(\\w+)(?: *)(\\d*)";
                            matcher = Pattern.compile(vttPattern, Pattern.CASE_INSENSITIVE).matcher(mo);
                            if (matcher.find()) {
                                smsIdx = Integer.parseInt(matcher.group(1));
                                username = matcher.group(2);
                                String serverIdStr = matcher.group(3);
                                serverId = Util.isEmpty(serverIdStr) ? 1 : Integer.parseInt(serverIdStr);
                            } else {
                                vttPattern = "^BX +TT +NAP(\\d+) +MG +DTQ@(\\w+)@(\\d*)";
                                matcher = Pattern.compile(vttPattern, Pattern.CASE_INSENSITIVE).matcher(mo);
                                if (matcher.find()) {
                                    smsIdx = Integer.parseInt(matcher.group(1));
                                    username = matcher.group(2);
                                    String serverIdStr = matcher.group(3);
                                    serverId = Util.isEmpty(serverIdStr) ? 1 : Integer.parseInt(serverIdStr);
                                }
                            }
                        }
                        recipient = Util.normalizeSmsRecipient(recipient, smsIdx);
                    } else {
                        // MG DTQ username@serverId      --> 8X38 (X = [6, 7])
                        // MYG DTQ username@serverId     --> 8X77 (X = [6, 7])
                        String[] arr = mo.split("( )+");
                        action = "NAP";
                        String tmp = arr[2].toLowerCase();
                        arr = tmp.split("@");
                        username = arr[0];
                        serverId = Integer.valueOf(arr[1]);
                    }
                }
                serverId = Util.normalizeServerId(serverId);
                serverId = userDao.unifyServerId(username, serverId);

                if (!Util.isEmpty(username)) {
                    if (Util.isFastUser(username)) {
                        int userUdidId = userUdidDao.selectId(username);
                        String realUsername = Util.usernameDtq(userUdidId);
                        log.info("sms() - mygUsername ▶ username: " + username + " ▶ " + realUsername);
                        username = realUsername;
                    }

                    User user = userDao.selectUser(username);
                    if (user != null) {
                        if (username.equalsIgnoreCase(user.getUsernameLink())) { // is Link User
                            username = user.getUsername();
                        }
                        status = Status.SUCCESS;
                        if (action.equalsIgnoreCase("NAP")) {
                            if (Util.isEmpty(cp)) {
                                cp = user.getCp();
                            }
                            desc = logNapKoin(recipient, serverId, cp, username, user);
                        } else if (action.equalsIgnoreCase("RESET")) {
                            desc = resetPassword(sender, username, user);
                        } else {
                            status = Status.ERROR;
                            desc = "Tin nhan sai cu phap (!action)";
                        }
                    } else {
                        desc = "Tai khoan [" + username + "] khong ton tai.";
                    }
                } else {
                    desc = "Tin nhan sai cu phap (!username)";
                }

                sms.setRecipient(recipient);
                sms.setMt(desc);
                smsDao.updateMT(sms);
            } catch (Exception e) {
                log.error("EXCEPTION ▶ ", e);
                desc = "Tin nhan sai cu phap!!";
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

    private String logNapKoin(String recipient, int serverId, String cp, String username, User user) throws IOException {
        String desc;
        User1 user1 = userDao.selectUser1(user.getId(), serverId);

        UserKoin userKoin = new UserKoin();
        userKoin.setServerId(serverId);
        userKoin.setUsername(username);
        int currentKoin = userDao.getCurrentKoin(userKoin);

        Config.ExchangeRates exchangeRates = mapper.readValue(configDao.select("exchange_rates"), Config.ExchangeRates.class);
        int koinInit = Util.recipient2Koin(recipient, exchangeRates);
        int koin = koinInit;

        // special offers (1)
        boolean isFirstNap = false;
        int firstNapBonusPercent = 0;
        Config.SOFirstNap soFirstNap = mapper.readValue(configDao.select("special_offers_first_sms"), Config.SOFirstNap.class);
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
        Config.SOSms soTime = mapper.readValue(configDao.select("special_offers_sms"), Config.SOSms.class);
        if (TimeUtil.isNowBetween(soTime.getFromTime(), soTime.getToTime())) {
            soTimeBonusPercent = soTime.getBonusPercent();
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

        // special offers (5)
        boolean km9029 = false;
        int bonusPercent9029 = 0;
        String fromTime = "2018-04-27 00:00:00";
        String toTime = "2028-05-05 23:59:59";
        if (TimeUtil.isNowBetween(fromTime, toTime) && Util.parseSmsRecipient9029(recipient) != null) {
            km9029 = true;
            bonusPercent9029 = 40;
            koin += koinInit * bonusPercent9029 / 100;
        }

        // Events
        commonService.checkEvents(username, serverId, cp, koinInit);

        int newKoin = currentKoin + koin;
        TopupType type = TopupType.SMS;
        int money = Util.recipient2money(recipient);
        logNapKoinDao.insert(type, money, username, koinInit, koin, currentKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

        // Check VIP overstepped
        int vip = commonService.checkVip(user, serverId, koinInit);
        userKoin.setVip(vip);

        userKoin.setKoin(koin);
        userKoin.setKoinInit(koinInit);
        userDao.addKoin(userKoin);

        //nextVipFirstTopupSO = (nextVipFirstTopupSO && Util.vipExp2Vip(sumKoinInit) >= 7);
        desc = String.format("Ban da nap %d GOLD vao t/k [%s] thanh cong.\n" +
                        ((isFirstNap && firstNapBonusPercent > 0) ? "=Nap lan dau: +" + firstNapBonusPercent + "%%.\n" : "") +
                        (inSOTime ? "=Trong thoi gian km: +" + soTimeBonusPercent + "%%.\n" : "") +
                        (inThresholdSO ? "=Vuot muc nap: +" + thresholdSOBonusPercent + "%%.\n" : "") +
                        //(vipFirstTopupSO ? "=Thuong X2 GOLD cho lan nap dau tien vuot VIP 7.\n" : "") +
                        //(nextVipFirstTopupSO ? "=Ban da vuot VIP 7. Lan nap tiep theo se duoc X2 GOLD.\n" : "") +
                        (km9029 ? "=KM 9029: +" + bonusPercent9029 + "%%.\n" : "") +
                        (isFirstNap
                                || inSOTime
                                || inThresholdSO
                                //|| vipFirstTopupSO
                                //|| nextVipFirstTopupSO
                                || km9029
                                ? "=Tong: " + koin + " GOLD.\n" : "") +
                        "So GOLD truoc khi nap: %d, sau khi nap: %d.",
                koinInit, username, currentKoin, newKoin);

        int sumKoinInitNow = sumKoinInit + koinInit;
        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(type.getValue(), user1.getId(), user.getUsername(), desc, money, koin, koinInit, sumKoinInitNow, sumKoinInitNow, cp, isFirstNap)));

        return desc;
    }

    private String resetPassword(String sender, String username, User user) {
        String desc;

        if (user != null) {
            String mobile = user.getMobile();
            if (mobile != null && Util.normalizeMobile(mobile).equals(Util.normalizeMobile(sender))) {
                String newPassword = RandomUtil.genPassword();
                String salt = String.valueOf(System.currentTimeMillis());

                String newHash = Util.hash(username + newPassword + salt);
                String newHpass = Util.hpass(HashType.MD5, salt, newHash);

                user.setHpass(newHpass);
                userDao.updateHpass(user);

                desc = String.format("Ban da phuc hoi mat khau thanh cong.\nMat khau moi: %s", newPassword);
            } else {
                desc = String.format("SDT [%s] ko dung voi SDT da dang ky (%s)!", sender, mobile);
            }
        } else {
            desc = String.format("T/k [%s] khong ton tai!", username);
        }
        return desc;
    }

}
