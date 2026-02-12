package net.k2.myg;

import net.k2.Const;
import net.k2.Status;
import net.k2.Util;
import net.k2.dao.CacheRepo;
import net.k2.dao.IbankingDao;
import net.k2.dao.UserUdidDao;
import net.k2.myg.bean.Response;
import net.k2.myg.bean.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.text.SimpleDateFormat;
import java.util.Date;

@Service
public class MygApi {

    private final Logger log = LoggerFactory.getLogger(this.getClass());

    private boolean sandbox = false;
    private String urlPrefix = "http" + (sandbox ? "" : "s") + "://" + (sandbox ? "sandbox." : "") + "graph.myg.vn/";
    private String clientId = (sandbox ? "UH8DN779CWCMnCyeXGrm2BRqiTlJajUyZUEM0Kc" : "8kxAKDHSmM09b08KuiTHrw");
    private String clientSecret = (sandbox ? "1rOEMk8hvYAzxjCaT8Y5oBt0LJjgNuPbYspFVCbBw4wbKAHnwFcB5JfcUshZ" : "pZEMxnT4ofH22hPcIAnopTYzlX66gIlo");
    private String urlPrefix2 = "http" + (sandbox ? "" : "s") + "://" + (sandbox ? "sandbox." : "") + "id.myg.vn/";
    private String paymentSecret = (sandbox ? "1ef62460640fa7fdf3e2fbeeac54152e" : "ef0979d498054bfbc47499b3ad10bc81");

    private final RestTemplate restTemplate;
    private final RestTemplate newRestTemplate;
    private final RestTemplate restTemplate2;
    private final CacheRepo cacheRepo;
    private final UserUdidDao userUdidDao;
    private final IbankingDao ibankingDao;

    @Autowired
    public MygApi(RestTemplate restTemplate,
                  RestTemplate newRestTemplate,
                  RestTemplate restTemplate2,
                  @Qualifier("memRepoImpl") CacheRepo cacheRepo,
                  UserUdidDao userUdidDao,
                  IbankingDao ibankingDao) {
        this.restTemplate = restTemplate;
        this.newRestTemplate = newRestTemplate;
        this.restTemplate2 = restTemplate2;
        this.cacheRepo = cacheRepo;
        this.userUdidDao = userUdidDao;
        this.ibankingDao = ibankingDao;
    }

    protected Result getSalt(String username) {
        String url = getApiEndpoint("salt");
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("username", username);
        Response.Type1 response = restTemplate.postForObject(url, params, Response.Type1.class);
        String logPrefix = String.format("getSalt(%s): ", username);
        //log.info(logPrefix + response);

        Result result;
        if (response != null && response.get_code() == 1) {
            result = new Result(Status.SUCCESS, String.valueOf(response.get_data())); // salt
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }


    public Result register(String username, String password, String os, String ip, String mobile) {
        String url = getApiEndpoint("createandauthenticate");
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("username", username);
        params.add("password", Util.md5(password));
        params.add("channelId", "");
        params.add("RefCode", "");
        params.add("Agent", "");
        params.add("Platform", normalizePlatform(os));
        params.add("ip", ip);
        params.add("mobile", mobile);
        Response.Type2 response = restTemplate.postForObject(url, params, Response.Type2.class);
        String logPrefix = String.format("register(%s, %s): ", username, password);
        //log.info(logPrefix + response);

        Result result = parseRequestToken(response, logPrefix, username);
        //log.info(String.valueOf(result));
        return result;
    }


    protected Result login(String username, String password, String salt, String os, String ip) {
        String url = getApiEndpoint("login");
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("username", username);
        params.add("password", Util.md5(username + Util.md5(password) + salt));
        params.add("UserAgent", "");
        params.add("channelId", "");
        params.add("RefCode", "");
        params.add("Agent", "");
        params.add("Platform", normalizePlatform(os));
        params.add("ip", ip);
        Response.Type2 response = restTemplate.postForObject(url, params, Response.Type2.class);
        String logPrefix = String.format("login(%s, %s, %s): ", username, password, salt);
        //log.info(logPrefix + response);

        Result result = parseRequestToken(response, logPrefix, username);
        //log.info(String.valueOf(result));
        return result;
    }

    public Result login(String username, String password, String os, String ip) {
        Result salt = getSalt(username);
        return login(username, password, salt.getMessage(), os, ip);
    }


    protected Result getAccessToken(String code) {
        String url = getApiEndpoint("access_token") + "&code={code}&redirect_uri={url}";
        Response._Data2 response = newRestTemplate.getForObject(url, Response._Data2.class, code, "");
        String logPrefix = String.format("getAccessToken(%s): ", code);
        //log.info(logPrefix + response);

        Result result;
        if (response != null && !Util.isEmpty(response.getAccess_token())) {
            result = new Result(Status.SUCCESS, response.getAccess_token()); // accessToken
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }


    protected Result updatePassword(String accessToken, String username, String oldPassword, String newPassword) {
        String url = getApiEndpoint("updatepassword", accessToken);
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("username", username);
        params.add("oldPassword", Util.md5(oldPassword));
        params.add("newPassword", Util.md5(newPassword));
        Response.Type1 response = restTemplate.postForObject(url, params, Response.Type1.class);
        String logPrefix = String.format("updatePassword(%s, %s, %s, %s): ", accessToken, username, oldPassword, newPassword);
        //log.info(logPrefix + response);

        Result result;
        if (response != null) {
            if (response.get_code() == 1) {
                result = new Result(Status.SUCCESS, "Đổi mật khẩu thành công"); // response.get_data()="1": success
            } else {
                result = new Result(Status.ERROR, response.get_message());
            }
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }

    public Result updatePassword(String username, String oldPassword, String newPassword) {
        Result salt = getSalt(username);
        Result login = login(username, oldPassword, salt.getMessage(), "");
        Result accessToken = getAccessToken(login.getMessage());
        return updatePassword(accessToken.getMessage(), username, oldPassword, newPassword);
    }


    public Result registerInstant(AccountType aType, String username, String email, String os) {
        String url = getApiEndpoint("createaccountoauth");
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("username", username);
        params.add("OauthEmail", emailByAccountType(aType, username, email));
        params.add("OauthType", String.valueOf(aType.getValue())); // 1: Facebook, 2: Google, ..., 6: Instant play
        params.add("OAuthUsername", username);
        params.add("OAuthUserid", parseOauthUserId(username));
        params.add("OAuthFullname", "");
        params.add("channelId", "");
        params.add("RefCode", "");
        params.add("Agent", "");
        params.add("Platform", normalizePlatform(os));
        Response.Type2 response = restTemplate.postForObject(url, params, Response.Type2.class);
        String logPrefix = String.format("registerInstant(%s, %s): ", aType, username);
        //log.info(logPrefix + response);

        Result result = parseRequestToken(response, logPrefix, username);
        //log.info(String.valueOf(result));
        return result;
    }

    public Result loginInstant(AccountType aType, String username, String email, String os, String ip) {
        String url = getApiEndpoint("loginoauth");
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("OauthEmail", emailByAccountType(aType, username, email));
        params.add("OauthType", String.valueOf(aType.getValue())); // 1: Facebook, 2: Google, ..., 6: Instant play
        params.add("OAuthUsername", username);
        params.add("OAuthUserid", parseOauthUserId(username));
        params.add("UserAgent", "");
        params.add("channelId", "");
        params.add("RefCode", "");
        params.add("Agent", "");
        params.add("Platform", normalizePlatform(os));
        params.add("ip", ip);
        Response.Type2 response = restTemplate.postForObject(url, params, Response.Type2.class);
        String logPrefix = String.format("loginInstant(%s, %s): ", aType, username);
        //log.info(logPrefix + response);

        Result result = parseRequestToken(response, logPrefix, username);
        //log.info(String.valueOf(result));
        return result;
    }


    protected Result updateProfile(String accessToken, String mobile, String email) {
        String url = getApiEndpoint("update", accessToken);
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("fullname", "");
        params.add("gender", "0");
        params.add("address", "datamquoc.com");
        params.add("phoneNumber", mobile);
        params.add("emailUser", email);
        params.add("birthday", "");
        Response.Type1 response = restTemplate.postForObject(url, params, Response.Type1.class);
        String logPrefix = String.format("updateProfile(%s, %s, %s): ", accessToken, mobile, email);
        //log.info(logPrefix + response);

        Result result;
        if (response != null) {
            if (response.get_code() == 1) {
                result = new Result(Status.SUCCESS, "Cập nhật thông tin tài khoản thành công"); // response.get_data()="1": success
            } else {
                result = new Result(Status.ERROR, response.get_message());
            }
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }

    public Result updateProfile(String username, String password, String mobile, String email) {
        Result salt = getSalt(username);
        Result login = login(username, password, salt.getMessage(), "");
        Result accessToken = getAccessToken(login.getMessage());
        return updateProfile(accessToken.getMessage(), mobile, email);
    }

    public Result getProfile(String accessToken) {
        String url = getApiEndpoint("me", accessToken);
        Response.Type4 response = restTemplate.getForObject(url, Response.Type4.class);
        String logPrefix = String.format("getProfile(%s): ", accessToken);
        //log.info(logPrefix + response);

        Result result;
        if (response != null) {
            if (response.get_code() == 1) {
                Response._Data4 _data = response.get_data();
                String mobile = _data.getMobile();
                String email = _data.getEmail();
                result = new Result(Status.SUCCESS, mobile + "|" + email);
            } else {
                result = new Result(Status.ERROR, response.get_message());
            }
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }


    public Result topupCard(String username, String cardCode, String serial, String issuer) {
        String accessToken = ""; // accessToken is not required
        String url = getApiEndpoint("UseCardAndTopup", accessToken);
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("AccountName", username);
        params.add("CardCode", cardCode);
        params.add("CardSerial", serial);
        params.add("CardType", String.valueOf(Util.getMygIssuer(issuer)));
        params.add("Client_Id", clientId);
        params.add("Client_Secret", clientSecret);
        params.add("TransactionId", String.valueOf(System.currentTimeMillis()));
        params.add("ChannelId", "");
        params.add("RefCode", "");
        Response.Type3 response = restTemplate2.postForObject(url, params, Response.Type3.class);
        String logPrefix = String.format("topupCard(%s, %s, %s, %s): ", username, cardCode, serial, issuer);
        //log.info(logPrefix + response);

        Result result;
        if (response != null && response.get_data() != null) {
            Response._Data3 _data = response.get_data();
            int responseStatus = _data.getResponseStatus();
            if (responseStatus > 0) { // success
                result = new Result(Status.SUCCESS, String.valueOf(_data.getCardMoney())); // card value
            } else {
                String message; // if message starts with "::", we need to call checkCard()
                switch (responseStatus) {
                    case -12:
                        message = "::Thẻ không hợp lệ hoặc đã được sử dụng";
                        break;
                    case -13:
                        message = "::Thẻ đã sử dụng";
                        break;
                    case -14:
                        message = "Loại thẻ chưa được hỗ trợ";
                        break;
                    case -15:
                        message = "Thẻ đã khóa";
                        break;
                    case -16:
                        message = "Thẻ đã hết hạn sử dụng";
                        break;
                    case -17:
                        message = "Mã thẻ chưa được kích hoạt";
                        break;
                    case -18:
                        message = "Mã thẻ sai định dạng";
                        break;
                    case -19:
                        message = "Thẻ không tồn tại";
                        break;
                    case -20:
                        message = "Serial thẻ không đúng";
                        break;
                    case -21:
                        message = "Mã thẻ và seri thẻ không khớp";
                        break;
                    case -23:
                        message = "Nhập sai seri. Bạn lưu ý serial của thẻ BIT bắt đầu bằng 2 chữ cái";
                        break;
                    case -999:
                        message = "Lỗi hệ thống nhà mạng";
                        break;
                    case -98:
                    default:
                        message = "Lỗi không xác định, bạn hãy thử lại sau ít phút.";
                }
                result = new Result(Status.ERROR, message);
            }
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }

    public Result checkCard(String username, String serial, String issuer) {
        String accessToken = ""; // accessToken is always empty
        String url = getApiEndpoint("CheckCardStatus", accessToken);
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("AccountName", username);
        params.add("CardSerial", serial);
        params.add("CardType", String.valueOf(Util.getMygIssuer(issuer)));
        params.add("ClientId", clientId);
        params.add("ClientSecret", clientSecret);
        Response.Type3 response = restTemplate.postForObject(url, params, Response.Type3.class);
        String logPrefix = String.format("checkCard(%s, %s, %s): ", username, serial, issuer);
        //log.info(logPrefix + response);

        Result result;
        if (response != null && response.get_data() != null) {
            Response._Data3 _data = response.get_data();
            int responseStatus = _data.getResponseStatus();
            if (responseStatus > 0) { // success (&& topup date is within 7 days)
                result = new Result(Status.SUCCESS, String.valueOf(_data.getCardMoney())); // card value
            } else {
                result = new Result(Status.ERROR, _data.getDescription());
            }
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }


    public Result getBankUrl(String username, int money, String type, String cp, int serverId) {
        // TEST:
        /*
        String clientId = "UH8DN779CWCMnCyeXGrm2BRqiTlJajUyZUEM0Kc";
        String clientSecret = "1rOEMk8hvYAzxjCaT8Y5oBt0LJjgNuPbYspFVCbBw4wbKAHnwFcB5JfcUshZ";
        String urlPrefix2 = "http://sandbox.id.myg.vn/";
        String paymentSecret = "1ef62460640fa7fdf3e2fbeeac54152e";
        */
        //

        String accessToken = ""; // accessToken is not required
        String transId = String.valueOf(System.currentTimeMillis());
        String accountId = "";
        String orderInfo = "";
        String url = getApiEndpoint("BankService", accessToken);
        String data = String.format("ClientId=%s&TransId=%s&Amount=%s&Bank=%s&OrderInfo=%s&AccountId=%s&AccountName=%s&SecureHash=%s",
                clientId, transId, money, type, orderInfo, accountId, username, Util.md5(accountId + username + money + type + clientId + orderInfo + transId + paymentSecret));
        url += "&" + data;

        Response.Type6 response = restTemplate.getForObject(url, Response.Type6.class);
        String logPrefix = String.format("getBankUrl(%s, %s, %s): ", username, money, type);
        //log.info(logPrefix + response);

        Result result;
        if (response != null) {
            int code = response.getCode();
            if (code == 1) { // success
                ibankingDao.insert(transId, type, 0, username, cp, serverId, "MYG");
                result = new Result(Status.SUCCESS, response.getUrlCharging());
            } else {
                result = new Result(Status.ERROR, response.getMessage());
            }
        } else {
            result = error(logPrefix);
        }
        //log.info(String.valueOf(result));
        return result;
    }


    public void inputIAPLog(String transId, String username, int os, int money) {
        String logPrefix = String.format("inputIAPLog(%s, %s, %s, %s): ", transId, username, os, money);
        try {
            String key = Const.CACHE_MYG_ACCESS_TOKEN_KEY.replace("<username>", username);
            String accessToken = cacheRepo.get(key);
            //log.info("inputIAPLog() ▶ GET " + key + " = " + accessToken);

            String url = getApiEndpoint("InputIAPLog", accessToken);
            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("client_id", clientId);
            params.add("client_secret", clientSecret);
            params.add("AccountName", username);
            params.add("IAPType", String.valueOf(os2MygIapType(os))); // Android:1 - Apple:2 - Microsoft:3
            params.add("OrderId", transId);
            params.add("ProductId", "");
            params.add("PacketName", "");
            params.add("PartnerUser", "");
            params.add("PartnerAmount", String.valueOf(money));
            params.add("PartnerCurrency", "VND");
            params.add("PurchaseTime", String.valueOf(System.currentTimeMillis() / 1000L));
            params.add("ChannelId", "");
            params.add("RefCode", "");

            Response.Type3 response = restTemplate.postForObject(url, params, Response.Type3.class);
            //log.info(logPrefix + response);
        } catch (Exception e) {
            log.error("EXCEPTION ▶ " + logPrefix, e);
        }
    }


    public int getBalance(String username) {
        String logPrefix = String.format("getBalance(%s): ", username);
        try {
            String key = Const.CACHE_MYG_ACCESS_TOKEN_KEY.replace("<username>", username);
            String accessToken = cacheRepo.get(key);
            //log.info("getBalance() ▶ GET " + key + " = " + accessToken);

            if (!Util.isEmpty(accessToken)) {
                String url = getApiEndpoint("GetBalance", accessToken);
                Response.Type5 response = restTemplate.getForObject(url, Response.Type5.class);
                //log.info(logPrefix + response);

                Result result;
                if (response != null && response.get_data() != null) {
                    return response.get_data().getTotalGameBalance();
                } else {
                    result = error(logPrefix);
                    //log.info(String.valueOf(result));
                }
            } else {
                return 0;
            }
        } catch (Exception e) {
            log.error("EXCEPTION ▶ " + logPrefix, e);
        }
        return 0;
    }

    public Result buyItem(String username, int bitXu) {
        String logPrefix = String.format("buyItem(%s, %s): ", username, bitXu);
        try {
            int balance = getBalance(username);

            if (bitXu > 0 && balance >= bitXu) {
                String key = Const.CACHE_MYG_ACCESS_TOKEN_KEY.replace("<username>", username);
                String accessToken = cacheRepo.get(key);
                //log.info("buyItem() ▶ GET " + key + " = " + accessToken);

                String url = getApiEndpoint("BuyItems", accessToken);
                MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
                params.add("client_id", clientId);
                params.add("client_secret", clientSecret);
                params.add("itemcode", "0");
                params.add("itemprice", String.valueOf(bitXu));
                params.add("accountIP", "");
                params.add("description", "");
                params.add("transdate", new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()));
                params.add("transId", String.valueOf(System.currentTimeMillis() / 1000L));
                params.add("ChannelId", "");
                params.add("RefCode", "");

                Response.Type5 response = restTemplate.postForObject(url, params, Response.Type5.class);
                //log.info(logPrefix + response);

                Result result;
                if (response != null && response.get_data() != null) {
                    int remainBalance = response.get_data().getTotalGameBalance();
                    result = new Result(Status.SUCCESS, String.valueOf(remainBalance));
                } else {
                    result = error(logPrefix);
                }
                //log.info(String.valueOf(result));
                return result;
            } else {
                return new Result(Status.ERROR, "Bạn không đủ BIT XU để thực hiện giao dịch.");
            }
        } catch (Exception e) {
            log.error("EXCEPTION ▶ " + logPrefix, e);
        }
        return null;
    }


    private Result parseRequestToken(Response.Type2 response, String logPrefix, String username) {
        if (response != null) {
            if (response.get_code() == 1) {
                String requestToken = response.get_data().getCode(); // requestToken
                Result accessToken = getAccessToken(requestToken);
                if (accessToken.getStatus() == Status.SUCCESS) { // we need accessToken at some points, so we will save it here
                    String accessTokenStr = accessToken.getMessage(); // accessToken
                    String key = Const.CACHE_MYG_ACCESS_TOKEN_KEY.replace("<username>", username);
                    //log.info("CACHE ▶ " + key + " = " + accessTokenStr);
                    cacheRepo.set(key, accessTokenStr, Const.CACHE_MYG_TIMEOUT);

                    if (Util.isDtqUser(username)) {
                        String mygUsername = response.get_data().getUser();
                        key = Const.CACHE_MYG_USERNAME_KEY.replace("<username>", username);
                        //log.info("CACHE ▶ " + key + " = " + mygUsername);
                        cacheRepo.set(key, mygUsername);

                        int userUdidId = Util.userUdidIdFromDtqUser(username);
                        userUdidDao.updateMygUsername(userUdidId, mygUsername);
                    }
                }
                return new Result(Status.SUCCESS, requestToken);
            } else {
                return new Result(Status.ERROR, response.get_message());
            }
        } else {
            return error(logPrefix);
        }
    }

    private Result error(String logPrefix) {
        return new Result(Status.ERROR, logPrefix + "ERROR ▶ MYG_API");
    }

    private String getApiEndpoint(String apiName) {
        String urlFormat = urlPrefix;
        switch (apiName) {
            case "access_token":
                urlFormat += "oauth";
                break;
            default:
                urlFormat += "authentication";
        }
        urlFormat += "/%s?client_id=%s&client_secret=%s";
        return String.format(urlFormat, apiName, clientId, clientSecret);
    }

    private String getApiEndpoint(String apiName, String accessToken) {
        String urlFormat = urlPrefix;
        switch (apiName) {
            case "UseCardAndTopup":
            case "CheckCardStatus":
            case "InputIAPLog":
            case "GetBalance":
            case "BuyItems":
                urlFormat += "billing";
                break;
            case "me": // get profile
                urlFormat += "";
                break;
            default:
                urlFormat += "user";
        }
        if (apiName.equals("BankService")) {
            //String urlPrefix2 = "http://sandbox.id.myg.vn/"; // TEST:
            urlFormat = urlPrefix2;
            urlFormat += "/%s?type=rqurl";
        } else {
            urlFormat += "/%s?access_token=%s";
        }
        return String.format(urlFormat, apiName, accessToken);
    }


    private int os2MygIapType(int os) {
        switch (os) {       // Mobile OS: K2 -> myG
            case 0:         // iOS: 0 -> 2
                return 2;
            case 1:         // Android: 1 -> 1
                return 1;
            case 2:         // Windows Phone: 2 -> 3
                return 3;
        }
        return 0;
    }

    private String emailByAccountType(AccountType aType, String username, String email) {
        if (!Util.isEmpty(email)) {
            return email;
        }
        switch (aType) {
            case FACEBOOK:
                return parseOauthUserId(username) + "@facebook.com";
            case INSTANT_PLAY:
                return parseOauthUserId(username) + "@datamquoc.com";
            default:
                return username + "@unknown";
        }
    }

    private String udid2username(String udid) {
        if (udid.length() > 24) {
            udid = udid.substring(0, 24);
        }
        return udid.replaceAll("-", "_");
    }

    private String parseOauthUserId(String username) {
        return username.replaceAll("^(fb|dtq_)", "");
    }

    private String normalizePlatform(String os) {
        switch (os) {
            case "WP":
                return "WINDOWSPHONE";
        }
        return os;
    }
}
