package net.k2;


import net.k2.controller.bean.Config;
import org.apache.http.HttpResponse;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.HttpClientBuilder;
import org.springframework.util.DigestUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Util {

    public static String md5(String s) {
        return DigestUtils.md5DigestAsHex(s.getBytes());
    }

    public static String hpass(HashType ht, String salt, String hash) {
        return ht.getValue() + "," + "" + "," + salt + "," + hash; // type,options,salt,hash
    }

    public static String hash(String data) {
        return md5(md5(data));
    }

    public static boolean isValidChecksum(String data, String checksum) {
        try {
            String goodChecksum = hash(data);
            return checksum.equals(goodChecksum);
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isValidUsername(String username) {
        if (isEmpty(username)) {
            return false;
        }
        String regex = "(^(fb|gosu_|app_|dtq_|zing_|soha_|admin|mod|cskh|bot).*)|(.*_s[0-9]*$)";
        Matcher matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(username);
        return !matcher.matches();
    }

    public static int convertVersion2Int(String version) {
        return isEmpty(version) ? 0 : Integer.parseInt(version.replace(".", ""));
    }


    public static int parseSmsRecipient(String recipient) {
        return Integer.parseInt(String.valueOf(recipient.charAt(1)));
    }

    public static String parseSmsRecipient9029(String recipient) {
        Matcher matcher = Pattern.compile("^9029([A-Z])$").matcher(recipient);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    public static int recipient2money(String recipient) {
        String i = parseSmsRecipient9029(recipient);
        if (i != null) {
            switch (i) {
                case "A":
                    return 1000;
                case "B":
                    return 2000;
                case "C":
                    return 3000;
                case "D":
                    return 4000;
                case "E":
                    return 5000;
                case "F":
                    return 10000;
                case "G":
                    return 15000;
                case "H":
                    return 20000;
                case "I":
                    return 25000;
                case "J":
                    return 30000;
                case "K":
                    return 40000;
                case "L":
                    return 50000;
                case "M":
                    return 100000;
                default:
                    return 0;
            }
        } else {
            int j = parseSmsRecipient(recipient);
            switch (j) {
                case 7:
                    return 15000;
                case 6:
                    return 10000;
                case 5:
                    return 5000;
                case 4:
                    return 4000;
                case 3:
                    return 3000;
                case 2:
                    return 2000;
                case 1:
                    return 1000;
                case 0:
                    return 500;
                default:
                    return 0;
            }
        }
    }

    public static String normalizeSmsRecipient(String recipient, int smsIdx) {
        String append;
        switch (smsIdx) {
            case 10:
                append = "F";
                break;
            case 20:
                append = "H";
                break;
            case 30:
                append = "J";
                break;
            case 50:
                append = "L";
                break;
            case 100:
                append = "M";
                break;
            default:
                append = "";
        }
        return recipient + append;
    }

    public static int recipient2Koin(String recipient, Config.ExchangeRates exchangeRates) {
        String i = parseSmsRecipient9029(recipient);
        if (i != null) {
            switch (i) {
                case "A": // 1
                case "B": // 2
                case "C": // 3
                case "D": // 4
                case "E": // 5
                    return 0;
                case "F": // 10
                    return exchangeRates.getSmshigh10();
                case "G": // 15
                    return 0;
                case "H": // 20
                    return exchangeRates.getSmshigh20();
                case "I": // 25
                    return 0;
                case "J": // 30
                    return exchangeRates.getSmshigh30();
                case "K": // 40
                    return 0;
                case "L": // 50
                    return exchangeRates.getSmshigh50();
                case "M": // 100
                    return exchangeRates.getSmshigh100();
                default:
                    return 0;
            }
        } else {
            int j = parseSmsRecipient(recipient);
            switch (j) {
                case 7:
                    return exchangeRates.getSms7();
                case 6:
                    return exchangeRates.getSms6();
                case 5:
                    return exchangeRates.getSms5();
                default:
                    return 0;
            }
        }
    }

    public static int card2Koin(int cardvalue, Config.ExchangeRates exchangeRates) {
        if (cardvalue >= 1000000) {
            return exchangeRates.getCard1000() * (cardvalue / 1000000);
        }
        switch (cardvalue) {
            case 500000:
                return exchangeRates.getCard500();
            case 300000:
                return exchangeRates.getCard300();
            case 200000:
                return exchangeRates.getCard200();
            case 100000:
                return exchangeRates.getCard100();
            case 50000:
                return exchangeRates.getCard50();
            case 30000:
                return exchangeRates.getCard30();
            case 20000:
                return exchangeRates.getCard20();
            case 10000:
                return exchangeRates.getCard10();
            default:
                return 0;
        }
    }

    public static int iap2Koin(int usd, Config.ExchangeRates exchangeRates) {
        switch (usd) {
            case 450:
                return exchangeRates.getIap450();
            case 220:
                return exchangeRates.getIap220();
            case 100:
                return exchangeRates.getIap100();
            case 70:
                return exchangeRates.getIap70();
            case 50:
                return exchangeRates.getIap50();
            case 30:
                return exchangeRates.getIap30();
            case 20:
                return exchangeRates.getIap20();
            case 10:
                return exchangeRates.getIap10();
            case 5:
                return exchangeRates.getIap5();
            case 2:
                return exchangeRates.getIap2();
            case 1:
                return exchangeRates.getIap1();
            default:
                return 0;
        }
    }

    public static int ibanking2Koin(int money, Config.ExchangeRates exchangeRates) {
        if (money >= 1000000) {
            return exchangeRates.getBank1000() * (money / 1000000);
        }
        switch (money) {
            case 500000:
                return exchangeRates.getBank500();
            case 300000:
                return exchangeRates.getBank300();
            case 200000:
                return exchangeRates.getBank200();
            case 100000:
                return exchangeRates.getBank100();
            case 50000:
                return exchangeRates.getBank50();
            case 30000:
                return exchangeRates.getBank30();
            case 20000:
                return exchangeRates.getBank20();
            case 10000:
                return exchangeRates.getBank10();
            default:
                return 0;
        }
    }


    public static String normalizeMobile(String mobile) {
        return mobile.replaceFirst("^\\+?84", "0");
    }

    public static String normalizeUsername(String username) {
        return username.replaceAll("_s[0-9]*$", "").toLowerCase();
    }

    public static String serverId_Username(String username, int serverId) {
        return serverId + "_" + username; // Table dson.user: username -> 1_username
    }

    public static String usernameFb(String id) {
        return "fb" + id;
    }

    public static String usernameAppota(String id) {
        return "app_" + id;
    }

    public static String usernameZing(String id) {
        return "zing_" + id;
    }

    public static String usernameSoha(String id) {
        return "soha_" + id;
    }

    public static String usernameDtq(int id) {
        return "dtq_" + id;
    }

    public static String usernameNinneko(int id) {
        return "gg:" + id;
    }

    public static String usernameNinnekoInstant(int id) {
        return "gg_i:" + id;
    }

    public static String usernameGosu(String id) {
        return "gosu_" + id;
    }

    public static boolean isDtqUser(String username) {
        return username.startsWith("dtq_");
    }

    public static boolean isFastUser(String username) {
        return username.startsWith("fast_");
    }

    public static int userUdidIdFromDtqUser(String username) {
        return Integer.parseInt(username.replace("dtq_", ""));
    }

    public static int normalizeServerId(Integer serverId) {
        if (serverId == null || serverId == 0) {
            serverId = 1;
        }
        return serverId;
    }

    public static String getPay1Issuer(String issuer) {
        Const.Issuers i = Const.Issuers.valueOf(issuer);
        switch (i) {
            case VINA:
                return "VINAPHONE";
            case MOBI:
                return "MOBIFONE";
            case VTT:
                return "VIETTEL";
            default:
                return "";
        }
    }

    public static String getVmgIssuer(String issuer) {
        Const.Issuers i = Const.Issuers.valueOf(issuer);
        switch (i) {
            case VINA:
                return "VNP";
            case MOBI:
                return "VMS";
            case VTT:
                return "VTT";
            default:
                return "";
        }
    }

    public static String getNiscoIssuer(String issuer) {
        Const.Issuers i = Const.Issuers.valueOf(issuer);
        switch (i) {
            case VINA:
                return "VNP";
            case MOBI:
                return "VMS";
            case VTT:
                return "VTE";
            default:
                return "";
        }
    }

    public static String getPaydirectIssuer(String issuer) {
        Const.Issuers i = Const.Issuers.valueOf(issuer);
        switch (i) {
            case VINA:
                return "VINA";
            case MOBI:
                return "MOBI";
            case VTT:
                return "VT";
            case BIT:
                return "BIT";
            default:
                return "";
        }
    }

    public static int getMygIssuer(String issuer) {
        Const.Issuers i = Const.Issuers.valueOf(issuer);
        switch (i) {
            case VINA:
                return 2;
            case MOBI:
                return 3;
            case VTT:
                return 1;
            case BIT:
                return 12;
            case GATE:
                return 7;
            case VCOIN:
                return 4;
            case ACE:
                return 16;
            default:
                return 0;
        }
    }

    public static String hmacDigest(String algo, String msg, String keyString) {
        String digest = "";
        try {
            if (keyString != null && keyString.length() > 0) {
                SecretKeySpec key = new SecretKeySpec((keyString).getBytes(StandardCharsets.UTF_8), algo);
                Mac mac = Mac.getInstance(algo);
                mac.init(key);
                byte[] bytes = mac.doFinal(msg.getBytes(StandardCharsets.US_ASCII));
                StringBuilder hash = new StringBuilder();
                for (byte aByte : bytes) {
                    String hex = Integer.toHexString(0xFF & aByte);
                    if (hex.length() == 1) {
                        hash.append('0');
                    }
                    hash.append(hex);
                }
                digest = hash.toString();
            }
        } catch (InvalidKeyException | NoSuchAlgorithmException ignored) {
        }
        return digest;
    }

    public static boolean isInt(String str) {
        if (str == null) {
            return false;
        }
        int length = str.length();
        if (length == 0) {
            return false;
        }
        int i = 0;
        if (str.charAt(0) == '-') {
            if (length == 1) {
                return false;
            }
            i = 1;
        }
        for (; i < length; i++) {
            char c = str.charAt(i);
            if (c <= '/' || c >= ':') {
                return false;
            }
        }
        return true;
    }

    public static TopupType osInt2TopupType(int os) {
        switch (os) {
            case 0:
                return TopupType.IAP_IOS;
            case 1:
                return TopupType.IAP_ANDROID;
        }
        return TopupType.UNDEFINED;
    }

    public static String osInt2OSStr(int os) {
        switch (os) {
            case 0:
                return "IOS";
            case 1:
                return "ANDROID";
        }
        return "UNKNOWN";
    }

    public static int isFakeCard(String cardcode) {
        if (cardcode != null) {
            String regex = "^7270783270783([0-9]+0000)$";
            Matcher matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(cardcode);
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1)); // cardvalue
            }
        }
        return 0;
    }

    public static String unifyCP(String cp) {
        if ("grepgame_bao".equalsIgnoreCase(cp)) return "cp2";
        return cp;
    }

    public static String unifyOS(String os) {
        if ("OTHER".equalsIgnoreCase(os)) return "PC";
        return os;
    }

    public static String unifyLatestVersionUrl(String url, String subcp) {
        if (url != null && subcp != null) {
            return url.replace("[subcp]", subcp);
        }
        return url;
    }

    public static Pair<String, String> splitCP(String cp) {
        if (cp == null) {
            cp = "";
        }
        String subcp = null;
        String splitter = "_";
        if (cp.contains(splitter)) {
            String[] sArr = cp.split(splitter, 2);
            cp = sArr[0];
            subcp = sArr[1];
        }
        return new Pair<>(cp, subcp);
    }

    public static int getArrayIdx(int[] arr, int val) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == val) return i;
        }
        return -1;
    }

    public static int matchArrayVal(int[] arr1, int val1, int[] arr2) {
        int i = getArrayIdx(arr1, val1);
        return i > -1 ? arr2[i] : 0;
    }

    public static String matchArrayVal(int[] arr1, int val1, String[] arr2) {
        int i = getArrayIdx(arr1, val1);
        return i > -1 ? arr2[i] : "?";
    }

    public static void swap(Object[] ar, int i, int j) {
        Object tmp = ar[j];
        ar[j] = ar[i];
        ar[i] = tmp;
    }

    public static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static String getIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String ip = request.getHeader("X-FORWARDED-FOR");
        if (!isEmpty(ip) && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0]; // first IP is client IP
        }
        return request.getRemoteAddr();
    }

    public static String getCountry(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        return request.getHeader("cf-ipcountry");
    }

    public static String sendHttpGet(String url) throws IOException {
        HttpClient client = HttpClientBuilder.create().build();
        HttpGet request = new HttpGet(url);
        HttpResponse response = client.execute(request);

        BufferedReader rd = new BufferedReader(new InputStreamReader(response.getEntity().getContent()));
        StringBuilder result = new StringBuilder();
        String line;
        while ((line = rd.readLine()) != null) {
            result.append(line);
        }

        return result.toString();
    }

    public static int overstepThreshold(int begin, int end, int[] thresholds) {
        int threshold;
        for (int i = 0; i < thresholds.length; i++) {
            threshold = thresholds[i];
            if (begin < threshold && threshold <= end) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isMobile(String os) {
        return "ANDROID".equalsIgnoreCase(os) || "IOS".equalsIgnoreCase(os);
    }

    public static boolean isAndroid(String os) {
        return "ANDROID".equalsIgnoreCase(os);
    }

    public static boolean isIos(String os) {
        return "IOS".equalsIgnoreCase(os);
    }

    public static boolean isWeb(String os) {
        return "WEB".equalsIgnoreCase(os);
    }

    public static boolean isVnOperator(String operator) {
        if (isEmpty(operator)) {
            return false;
        }
        List<String> vnOperators = Arrays.asList(
                "viettel",
                "vinaphone",
                "mobifone",
                "vietnamobile",
                "vinafone",
                "mobiphone");
        for (String e : vnOperators) {
            if (operator.toLowerCase().contains(e)) {
                return true;
            }
        }
        return false;
    }

    public static int extractNumber(String s) {
        Matcher matcher = Pattern.compile("\\d+").matcher(s);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group());
        }
        return -1;
    }

    public static int getLastServerId(String serverIds) {
        if (!isEmpty(serverIds)) {
            Matcher matcher = Pattern.compile("(\\d+),?$").matcher(serverIds);
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1));
            }
            return 0;
        }
        return 0;
    }

    public static List<Integer> parseServerIds(String serverIds) {
        List<Integer> serverList = new ArrayList<>();
        if (isEmpty(serverIds)) return serverList;
        String[] arr = serverIds.split(",");
        for (String e : arr) {
            if (!isEmpty(e)) {
                serverList.add(Integer.valueOf(e));
            }
        }
        return serverList;
    }

    public static boolean isMergedServer(int serverId) {
        return Const.mergedServerList.contains(serverId);
    }

    public static int vipExp2Vip(int vipExp) {
        if (vipExp >= 6_000_000) {
            return 18;
        } else if (vipExp >= 4_500_000) {
            return 17;
        } else if (vipExp >= 3_000_000) {
            return 16;
        } else if (vipExp >= 2_000_000) {
            return 15;
        } else if (vipExp >= 1_200_000) {
            return 14;
        } else if (vipExp >= 600_000) {
            return 13;
        } else if (vipExp >= 400_000) {
            return 12;
        } else if (vipExp >= 200_000) {
            return 11;
        } else if (vipExp >= 100_000) {
            return 10;
        } else if (vipExp >= 50_000) {
            return 9;
        } else if (vipExp >= 30_000) {
            return 8;
        } else if (vipExp >= 15_000) {
            return 7;
        } else if (vipExp >= 6_000) {
            return 6;
        } else if (vipExp >= 3_000) {
            return 5;
        } else if (vipExp >= 1_500) {
            return 4;
        } else if (vipExp >= 500) {
            return 3;
        } else if (vipExp >= 250) {
            return 2;
        } else if (vipExp >= 100) {
            return 1;
        }
        return 0;
    }

    public static boolean isEventTopup(String data) {
        String[] dataArr = {null, "", "-1", "0", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
        return !Arrays.asList(dataArr).contains(data);
    }

    public static String extractUsernameMain(String username) {
        return username.replaceFirst("\\d+_", "");
    }

    public static int extractServerId(String username) {
        return Integer.parseInt(username.replaceFirst("_.+", ""));
    }

    public static String getUrl(HttpServletRequest request) {
        if (request == null) return "'request' is null";
        return "★ " + request.getRequestURI() + "?" + request.getQueryString();
    }

    public static int monthlyCardFirstBonusKoin(int money) {
        return matchArrayVal(Const.MONTHLY_CARD_TYPES, money, Const.MONTHLY_CARD_FIRST_BONUS_KOINS);
    }

    public static int monthlyCardDailyBonusKoin(int money) {
        return matchArrayVal(Const.MONTHLY_CARD_TYPES, money, Const.MONTHLY_CARD_DAILY_BONUS_KOINS);
    }

    public static String monthlyCardName(int money) {
        return matchArrayVal(Const.MONTHLY_CARD_TYPES, money, Const.MONTHLY_CARD_NAMES);
    }

    public static int monthlyCardEventId(int money) {
        return matchArrayVal(Const.MONTHLY_CARD_TYPES, money, Const.MONTHLY_CARD_EVENT_IDS);
    }

    public static int usd2MonthlyCardValue(int usd) {
        return matchArrayVal(Const.MONTHLY_CARD_TYPES_USD, usd, Const.MONTHLY_CARD_TYPES);
    }

    public static int roundMonthlyCard(int money) {
        float percent = 0.2f; // 20%
        for (int i = Const.MONTHLY_CARD_TYPES.length - 1; i > -1; i--) { // backward
            int type = Const.MONTHLY_CARD_TYPES[i];
            if (type * (1 - percent) <= money && money <= type * (1 + percent)) {
                return type;
            }
        }
        return money;
    }

    public static String goldItemFmt(int gold) {
        return String.format("[2,%d]", gold);
    }

    public static String vipExpItemFmt(int vipExp) {
        return String.format("[9,%d]", vipExp);
    }

    public static String mergeItemsFmt(String s1, String s2) {
        if (isEmpty(s1) || "[]".equals(s1)) return s2;
        if (isEmpty(s2) || "[]".equals(s2)) return s1;
        return (s1 + s2).replace("][", ",");
    }

    public static boolean itemContainsUserLevel(String item) {
        return item.contains("*lv");
    }

    public static String normalizeItem(String item, int userLevel) {
        Matcher matcher = Pattern.compile("(\\d+)\\*lv").matcher(item);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            int found = Integer.parseInt(matcher.group(1));
            String replacement = String.valueOf(found * userLevel);
            matcher.appendReplacement(sb, replacement);
        }
        matcher.appendTail(sb);
        return sb.length() == 0 ? item : sb.toString();
    }
}
