package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import net.k2.*;
import net.k2.controller.bean.Config;
import net.k2.controller.bean.Pay1Result;
import net.k2.controller.bean.PubNap;
import net.k2.controller.bean.VmgResult;
import net.k2.dao.*;
import net.k2.dao.model.*;
import net.k2.myg.MygApi;
import net.k2.myg.bean.Result;
import net.k2.niscocard.wsdl.WebServiceReceiveMOLocator;
import net.k2.niscocard.wsdl.WebServiceReceiveMOSoap_PortType;
import net.k2.service.CommonService;
import net.k2.service.EventService;
import net.k2.vmgcard.wsdl.ServiceProvider;
import net.k2.vmgcard.wsdl.ServiceProviderServiceLocator;
import org.apache.http.client.config.CookieSpecs;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.protocol.HttpClientContext;
import org.apache.http.protocol.HttpContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@RestController
public class CardController implements IController {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private final CardDao cardDao;
    private final MonthlyCardDao monthlyCardDao;
    private final LogNapKoinDao logNapKoinDao;
    private final VipFirstTopupDao vipFirstTopupDao;
    private final UserDao userDao;
    private final ConfigDao configDao;
    private final RestTemplate restTemplate;
    private final ObjectMapper mapper;
    private final RedisRepo redisRepo;
    private final MygApi mygApi;
    private final EventService eventService;
    private final CommonService commonService;

    @Autowired
    public CardController(CardDao cardDao,
                          MonthlyCardDao monthlyCardDao,
                          LogNapKoinDao logNapKoinDao,
                          VipFirstTopupDao vipFirstTopupDao,
                          UserDao userDao,
                          ConfigDao configDao,
                          RestTemplate restTemplate,
                          ObjectMapper mapper,
                          RedisRepo redisRepo,
                          MygApi mygApi,
                          EventService eventService,
                          CommonService commonService) {
        this.cardDao = cardDao;
        this.monthlyCardDao = monthlyCardDao;
        this.logNapKoinDao = logNapKoinDao;
        this.vipFirstTopupDao = vipFirstTopupDao;
        this.userDao = userDao;
        this.configDao = configDao;
        this.restTemplate = restTemplate;
        this.mapper = mapper;
        this.redisRepo = redisRepo;
        this.mygApi = mygApi;
        this.eventService = eventService;
        this.commonService = commonService;
    }

    @RequestMapping(value = "/card", produces = "text/plain;charset=UTF-8")
    public String card(
            @RequestParam String issuer,
            @RequestParam String cardcode,
            @RequestParam String serial,
            @RequestParam String username,
            String cp,
            Integer serverId,
            @RequestParam(required = false) Integer cardvalue,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String data, // Fork from dsonapi starts here
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        issuer = issuer.toUpperCase();
        String desc = "Kết nối ko thành công :(.\nBạn hãy thử lại sau ít phút.";
        Pair<String, String> cps = Util.splitCP(cp);
        cp = cps.l;
        String subcp = cps.r;
        String provider = cp;
        serverId = Util.normalizeServerId(serverId);
        serverId = userDao.unifyServerId(username, serverId);

        boolean monthlyCard = false;
        List<Integer> inactiveTypes = new ArrayList<>();
        if ("monthlycard".equalsIgnoreCase(type)) {
            monthlyCard = true;
            inactiveTypes = commonService.getInactiveTypes(username, serverId);

            if (inactiveTypes.size() == 0) {
                return String.format("Bạn đã mua tất cả [%d] loại thẻ tháng rồi.", Const.MONTHLY_CARD_TYPES.length);
            }
        }

        RetObj obj;
        int fakeCardvalue = Util.isFakeCard(cardcode);
        if (fakeCardvalue > 0) {
            cp = provider = "TEST";
            obj = new RetObj("");
            obj.setSuccess(true);
            obj.setCardvalue(fakeCardvalue);
        } else {
            provider = "MYG";
            obj = topupMygCard(issuer, cardcode, serial, username);
        }

        if (obj != null) {
            int cardId = cardDao.insertAndReturnId(issuer, cardcode, serial, username, cp, serverId, provider, obj.getResponse(), obj.getCardvalue(), obj.isSuccess());

            if (obj.isSuccess()) {
                boolean gotoDefault = true;

                if (monthlyCard) {
                    int monCardValue = obj.getCardvalue();
                    User user = userDao.selectUser(username);
                    User1 user1 = userDao.selectUser1(user.getId(), serverId);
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
                            monthlyCardDao.insert(cardId, null, null, nextMonth, username, serverId, i, Util.goldItemFmt(Util.monthlyCardDailyBonusKoin(i)));
                            logNapKoinDao.insert(TopupType.MONTHLY_CARD, monCardValue, username, 0, 0, 0, 0, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

                            // Bonus initial koin
                            int bonusKoin = Util.monthlyCardFirstBonusKoin(i);
                            UserKoin userKoin = new UserKoin();
                            userKoin.setServerId(serverId);
                            userKoin.setUsername(username);
                            userKoin.setKoin(bonusKoin);
                            userKoin.setKoinInit(bonusKoin);
                            // Check VIP overstepped
                            int vip = commonService.checkVip(user, serverId, bonusKoin);
                            userKoin.setVip(vip);
                            userDao.addKoin(userKoin);

                            desc = String.format("Bạn đã mua thẻ tháng [%d VNĐ] thành công.", i);

                            redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(TopupType.MONTHLY_CARD.getValue(), user1.getId(), user.getUsername(), desc, monCardValue, bonusKoin, bonusKoin, 0, 0, cp, false)));

                            gotoDefault = false;

                            // Today is received
                            //monthlyCardDao.insertReceived(user1.getId(), i);
                            commonService.receiveMonCard(user1);
                        }
                    }
                } else if (Util.isEventTopup(data)) {
                    String result = eventService.buy(serverId, data, desc, cp);
                    if (result != null) desc = result;
                    gotoDefault = false;
                }

                if (gotoDefault) {
                    desc = logNapKoin(username, cp, serverId, obj.getCardvalue(), issuer);
                }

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

    @RequestMapping(value = "/monthlycard")
    public List<MonthlyCard> monthlyCard(
            @RequestParam String username,
            Integer serverId) {
        serverId = userDao.unifyServerId(username, serverId);
        List<MonthlyCard> activeTypes = new ArrayList<>();
        for (int i : Const.MONTHLY_CARD_TYPES) {
            MonthlyCard obj = monthlyCardDao.selectLastMonthlyCard(username, serverId, i);
            if (obj != null && TimeUtil.isNowBefore(obj.getToTime())) {
                activeTypes.add(obj);
            }
        }
        return activeTypes;
    }

    private String logNapKoin(String username, String cp, int serverId, int cardvalue, String issuer) throws IOException {
        String desc;
        User user = userDao.selectUser(username);
        User1 user1 = userDao.selectUser1(user.getId(), serverId);

        UserKoin userKoin = new UserKoin();
        userKoin.setServerId(serverId);
        userKoin.setUsername(username);
        int currentKoin = userDao.getCurrentKoin(userKoin);

        Config.ExchangeRates exchangeRates = mapper.readValue(configDao.select("exchange_rates"), Config.ExchangeRates.class);
        int koinInit = Util.card2Koin(cardvalue, exchangeRates);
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
            switch (cardvalue) {
                case 5000000:
                    soTimeBonusPercent = bonusPercents.getCard5000();
                    break;
                case 2000000:
                    soTimeBonusPercent = bonusPercents.getCard2000();
                    break;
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

        // special offers (5)
        boolean isFirstNapBit = false;
        int firstNapBitBonusPercent = 0;
        String fromTime = "2018-04-21 00:00:00";
        String toTime = "2018-04-21 23:59:59";
        if (TimeUtil.isNowBetween(fromTime, toTime)
//                && "lamletung".equalsIgnoreCase(username)
                && issuer.equalsIgnoreCase("BIT")
                && cardvalue <= 2000000
                && cardDao.nofTopups(username, serverId, "BIT", fromTime, toTime) == 1 // [1] because it's been inserted above
        ) {
            isFirstNapBit = true;
            firstNapBitBonusPercent = 30;
            koin += koinInit * firstNapBitBonusPercent / 100;
        }

        // special offers (6)
        boolean kmNapBitGate = false;
        int bitGateBonusPercent = 0;
        fromTime = "2018-04-25 00:00:00";
        toTime = "2018-04-25 23:59:59";
        if (TimeUtil.isNowBetween(fromTime, toTime) && (issuer.equalsIgnoreCase("BIT") || issuer.equalsIgnoreCase("GATE"))) {
            kmNapBitGate = true;
            bitGateBonusPercent = 15;
            koin += koinInit * bitGateBonusPercent / 100;
        }

        // special offers (7)
        boolean kmNapAce = false;
        int aceBonusPercent = 0;
        fromTime = "2018-08-21 00:00:00";
        toTime = "2018-09-20 23:59:59";
        if (issuer.equalsIgnoreCase("ACE")) {
            kmNapAce = true;
            aceBonusPercent = TimeUtil.isNowBetween(fromTime, toTime) ? 20 : 15;
            koin += koinInit * aceBonusPercent / 100;
        }

        // Events
        commonService.checkEvents(username, serverId, cp, koinInit);

        int newKoin = currentKoin + koin;
        TopupType type = TopupType.CARD;
        logNapKoinDao.insert(type, cardvalue, username, koinInit, koin, currentKoin, newKoin, cp, serverId, user.getOs(), user.getDevice(), user.getLastLoginIp(), user.getUdid(), user.getId(), user1.getId());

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
                        (isFirstNapBit ? "≡Nạp lần đầu thẻ BIT: +" + firstNapBitBonusPercent + "%%.\n" : "") +
                        (kmNapBitGate ? "≡KM nạp thẻ: +" + bitGateBonusPercent + "%%.\n" : "") +
                        (kmNapAce ? "≡KM nạp thẻ: +" + aceBonusPercent + "%%.\n" : "") +
                        (isFirstNap
                                || inSOTime
                                || inThresholdSO
                                //|| vipFirstTopupSO
                                //|| nextVipFirstTopupSO
                                || isFirstNapBit
                                || kmNapBitGate
                                || kmNapAce
                                ? "≡Tổng: " + koin + " GOLD.\n" : "") +
                        "Số GOLD trước khi nạp: %d, sau khi nạp: %d.",
                koinInit, username, currentKoin, newKoin);

        int sumKoinInitNow = sumKoinInit + koinInit;
        redisRepo.publish(user1.getGameChannel(), "1@" + mapper.writeValueAsString(new PubNap(type.getValue(), user1.getId(), user.getUsername(), desc, cardvalue, koin, koinInit, sumKoinInitNow, sumKoinInitNow, cp, isFirstNap)));

        return desc;
    }


    private RetObj topup1PayCard(String issuer, String cardcode, String serial, boolean toBeme) {
        String pay1Issuer = Util.getPay1Issuer(issuer);
        String data = String.format("access_key=%s&pin=%s&serial=%s&type=%s", toBeme ? Const.PAY1_CARD_ACCESS_KEY_BEME : Const.PAY1_CARD_ACCESS_KEY, cardcode, serial, pay1Issuer);
        String signature = Util.hmacDigest("HmacSHA256", data, toBeme ? Const.PAY1_CARD_SECRET_BEME : Const.PAY1_CARD_SECRET);

        HttpHeaders headers = new HttpHeaders();
        headers.add("User-Agent", "Mozilla/5.0");
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("access_key", toBeme ? Const.PAY1_CARD_ACCESS_KEY_BEME : Const.PAY1_CARD_ACCESS_KEY);
        params.add("pin", cardcode);
        params.add("serial", serial);
        params.add("type", pay1Issuer);
        params.add("signature", signature);
        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(params, headers);

        restTemplate.setRequestFactory(new HttpComponentsClientHttpRequestFactory() {
            @Override
            protected HttpContext createHttpContext(HttpMethod httpMethod, URI uri) {
                HttpClientContext context = HttpClientContext.create();
                RequestConfig.Builder builder = RequestConfig.custom()
                        .setCookieSpec(CookieSpecs.IGNORE_COOKIES);
                context.setRequestConfig(builder.build());
                return context;
            }
        });

        ResponseEntity<String> responseEntity;
        String response;
        try {
            responseEntity = restTemplate.exchange(Const.PAY1_CARD_API, HttpMethod.POST, request, String.class);
            response = responseEntity.getBody();
        } catch (Exception e) {
            return null;
        }

        RetObj obj = new RetObj(response);
        try {
            if (!RestUtil.isError(responseEntity.getStatusCode())) { // ok
                Pay1Result pay1Result = mapper.readValue(response, Pay1Result.class);

                String status = pay1Result.getStatus();
                boolean success = status.equals("00");
                obj.setSuccess(success);
                obj.setCardvalue(pay1Result.getAmount());

                if (!success) {
                    obj.setMessage(pay1Result.getDescription());
                }
            } else {
                return null;
            }
        } catch (IOException e) {
            obj.setMessage(e.getMessage());
        }
        return obj;
    }

    private RetObj topupMworkCard(String issuer, String cardcode, String serial, String subcp, String cp) {
        Pay1Result mworkResult;
        RetObj obj;
        try {
            String mworkIssuer = Util.getPay1Issuer(issuer);
            String provider = "";
            String data = String.format("pin=%s&serial=%s&type=%s&app_code=%s&refcode=%s&provider=%s&apikey=%s",
                    cardcode, serial, mworkIssuer, cp.equalsIgnoreCase("MWORK2") ? Const.MWORK_CARD_APP_CODE_2 : Const.MWORK_CARD_APP_CODE, (subcp == null ? "" : subcp), provider, Const.MWORK_CARD_API_KEY);
            mworkResult = restTemplate.getForObject(Const.MWORK_CARD_API + "?" + data, Pay1Result.class);
        } catch (Exception e) {
            obj = new RetObj(e.getMessage());
            return obj;
        }

        obj = new RetObj(mworkResult.toString());
        String status = mworkResult.getStatus();
        boolean success = status.equals("00");
        obj.setSuccess(success);
        obj.setCardvalue(mworkResult.getAmount());
        if (!success) {
            obj.setMessage(mworkResult.getDescription());
        }

        return obj;
    }

    private RetObj topupAppotaCard(int cardvalue) {
        RetObj obj = new RetObj("");
        obj.setSuccess(true);
        obj.setCardvalue(cardvalue);
        return obj;
    }

    private RetObj topupVmgCard(String issuer, String cardcode, String serial, String username, String cp) {
        String vmgIssuer = Util.getVmgIssuer(issuer);

        ServiceProvider service;
        String response;
        try {
            service = new ServiceProviderServiceLocator().getbillingService();
            response = service.receiveCharging("EPAY", username, vmgIssuer, cardcode, serial, cp);
        } catch (Exception e) {
            return null;
        }

        RetObj obj = new RetObj(response);
        try {
            VmgResult vmgResult = mapper.readValue(response, VmgResult.class);

            String status = vmgResult.getStatus();
            boolean success = status.equals("0");
            obj.setSuccess(success);
            obj.setCardvalue(vmgResult.getCardAmount());

            if (!success) {
                obj.setMessage(vmgResult.getDescription());
            }
        } catch (IOException e) {
            obj.setMessage(e.getMessage());
        }

        return obj;
    }

    private RetObj topupNiscoCard(String issuer, String cardcode, String serial, String username) {
        String niscoIssuer = Util.getNiscoIssuer(issuer);

        WebServiceReceiveMOSoap_PortType service;
        String response;
        try {
            service = new WebServiceReceiveMOLocator().getWebServiceReceiveMOSoap();
            response = service.NAPTHE(niscoIssuer, cardcode, serial, username, Const.NISCO_CARD_PASSWORD);
        } catch (Exception e) {
            return null;
        }

        RetObj obj = new RetObj(response);
        String[] arr = response.split("\\$");
        String message = arr[0];
        String status = arr[1];
        int cardvalue = (int) Float.parseFloat(arr[2]);

        boolean success = status.equals("1");
        obj.setSuccess(success);
        obj.setCardvalue(cardvalue);

        if (!success) {
            obj.setMessage(message.substring(message.indexOf(":") + 1, message.indexOf("|")));
        }

        return obj;
    }

    private RetObj topupPaydirectCard(String issuer, String cardcode, String serial) {
        RetObj obj;
        String response;
        try {
            String paydirectIssuer = Util.getPaydirectIssuer(issuer);
            String transRef = String.valueOf(System.currentTimeMillis());
            String signature = Util.md5(paydirectIssuer + cardcode + transRef + Const.PAYDIRECT_CARD_PARTNER_CODE + Const.PAYDIRECT_CARD_PASSWORD + Const.PAYDIRECT_CARD_SECRET_KEY);
            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("issuer", paydirectIssuer);
            params.add("cardSerial", serial);
            params.add("cardCode", cardcode);
            params.add("transRef", transRef);
            params.add("partnerCode", Const.PAYDIRECT_CARD_PARTNER_CODE);
            params.add("password", Const.PAYDIRECT_CARD_PASSWORD);
            params.add("signature", signature);
            response = restTemplate.postForObject(Const.PAYDIRECT_CARD_USE_API, params, String.class);
        } catch (Exception e) {
            obj = new RetObj(e.getMessage());
            return obj;
        }

        obj = new RetObj(response);
        String[] arr = response.trim().split("\\|");
        String status = arr[0];
        String message = arr[1];
        int cardvalue = 0;
        if (arr.length > 2 && arr[2].trim().length() > 0) {
            cardvalue = (int) Float.parseFloat(arr[2]);
        }

        boolean success = status.equals("01");
        obj.setSuccess(success);
        obj.setCardvalue(cardvalue);

        if (!success) {
            obj.setMessage(message);
        }

        return obj;
    }

    private RetObj topupMygCard(String issuer, String cardcode, String serial, String username) {
        username = commonService.getMygUsername(username);

        RetObj obj;
        try {
            Result topup = mygApi.topupCard(username, cardcode, serial, issuer);
            obj = new RetObj(String.valueOf(topup));
            if (topup.getStatus() == Status.SUCCESS) {
                obj.setSuccess(true);
                obj.setCardvalue(Integer.parseInt(topup.getMessage()));
            } else {
                String message = topup.getMessage();
                if (message.startsWith("::")) { // if message starts with "::", we need to verify again
                    Card card = cardDao.selectCard(serial, issuer);
                    if (card != null && card.getCardvalue() > 0) {
                        message = String.format("Thẻ %s, seri:%s đã nạp thành công trước đây rồi.", issuer, serial);
                    } else {
                        //message = String.format("Thẻ %s, seri:%s không tồn tại.", issuer, serial); // card == null
                        Result check = mygApi.checkCard(username, serial, issuer);
                        if (check.getStatus() == Status.SUCCESS) {
                            obj = new RetObj(String.valueOf(check));
                            obj.setSuccess(true);
                            obj.setCardvalue(Integer.parseInt(check.getMessage()));
                            return obj;
                        } else {
                            /*
                            String message2 = check.getMessage();
                            if (!Util.isEmpty(message2)) {
                                message = message2;
                            }
                            */
                        }
                    }
                }
                obj.setSuccess(false);
                obj.setMessage(message);
            }
        } catch (Exception e) {
            obj = new RetObj(e.getMessage());
            obj.setSuccess(false);
            obj.setMessage("Hệ thống nạp thẻ đang bận. Bạn hãy thử lại sau ít phút.");
            log.error("EXCEPTION ▶ " + obj, e);
        }
        return obj;
    }

    @Data
    private class RetObj {
        private final String response;
        private boolean success;
        private int cardvalue;
        private String message;
    }

}
