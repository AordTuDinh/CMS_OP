package net.k2;

import net.k2.component.Lang;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public interface Const {

    int ONE_DAY_SEC = 24 * 60 * 60;

    interface Cache {
        int SESSION_TIMEOUT = ONE_DAY_SEC;
        String SESSION_KEY = "s:<username>";
        String NEW_MAIL_KEY = "mail:<userId>";
        String EVENT_KEY = "T:event:<eventId>";
    }

    interface Event {
        boolean WELCOME_BACK_EVENTS_ENABLED = false; // 2020-06-18 00:00:00 -> 2020-06-24 23:59:59
        boolean SEND_TO_GRPC_USING_REDIS = true;
        String DATA_QUEUE_KEY = "event_master";
        boolean HOAN_TRA_TUONG = false;
        boolean TOPUP_X2_GOLD_ENABLED = false;
        boolean RANDOM_API_URL = true;
        boolean XUC_XAC = true;
        boolean SANJI = true;
        boolean LUA_TEST = true;
        String MAIL_QUEUE_KEY = "queue:mail";
    }

    String LOGIN_QUEUE_KEY = "queue_login";
    String EXC_PREFIX = "EXCEPTION ▶ ";

    String EVENT_API_ROOT = "http://api3:65002"; // https:65001, http:65002
    String EVENT_API_2_ROOT = "http://api4:65002";
    String EVENT_URL_PREFIX = EVENT_API_ROOT + "/events";
    String EVENT_URL_2_PREFIX = EVENT_API_2_ROOT + "/events";

    int CACHE_MYG_TIMEOUT = ONE_DAY_SEC;
    String CACHE_MYG_ACCESS_TOKEN_KEY = "myg:access_token:<username>";
    String CACHE_MYG_USERNAME_KEY = "myg:username:<username>";
    String CACHE_TOTAL_CCU_KEY = "php:total_ccu";

    String CACHE_REGISTER_USER_IDS_KEY = "register:<date>:<serverId>";
    String CACHE_LOGIN_USER_IDS_KEY = "login:<date>:<serverId>";

    String PAY1_CARD_API = "https://api.1pay.vn/card-charging/v2/topup";
    String PAY1_CARD_ACCESS_KEY = "9qrvbb2xai12a6uej2v0";
    String PAY1_CARD_SECRET = "gkth341xl8o0ebc1pf7y1zzycayg9c57";
    String PAY1_CARD_ACCESS_KEY_BEME = "lzvietaeivq38by6tr0k";
    String PAY1_CARD_SECRET_BEME = "v9amuryyhg4lvg1e1lfea4bjwcy8ch34";

    String MWORK_CARD_API = "https://api.mwork.vn/card-charging/v2";
    String MWORK_CARD_API_KEY = "bb93305b37e4ef53d988e7a8a5b4fe72";
    String MWORK_CARD_APP_CODE = "datamquoc";
    String MWORK_CARD_APP_CODE_2 = "datamquoc_mwplay_wp";

    String NISCO_CARD_PASSWORD = "K2TEK!@#!@#";

    String PAYDIRECT_CARD_USE_API = "http://202.160.125.55/voucher/useCard.html";
    String PAYDIRECT_CARD_GET_API = "http://202.160.125.55/voucher/getTransactionDetail.html";
    String PAYDIRECT_CARD_PARTNER_CODE = "GREPGAME";
    String PAYDIRECT_CARD_PASSWORD = "grepg@me";
    String PAYDIRECT_CARD_SECRET_KEY = "sk_grepg@me@";

    String FACEBOOK_ACCESS_TOKEN_API = "https://graph.facebook.com/me?access_token={accessToken}";
    String FACEBOOK_ACCESS_TOKEN_BUSINESS_API = "https://graph.facebook.com/v2.0/me/ids_for_business?access_token={accessToken}";

    String APPOTA_ACCESS_TOKEN_API = "https://api.appota.com/user/info?access_token={accessToken}";

    String GOSU_ACCESS_TOKEN_API = "http://id.gosu.vn/auth/profile2?access_token={accessToken}";
    String GAMO_ACCESS_TOKEN_API = "https://api.gamocorp.com/api/gamo/verifyaccount?accesstoken=<accessToken>";


    int USD_VND_RATIO = 20000;

    enum Issuers {
        VINA,
        MOBI,
        VTT,
        BIT,
        GATE,
        VCOIN,
        ACE
    }

    int[] MONTHLY_CARD_TYPES = {100000, 200000};
    String[] MONTHLY_CARD_NAMES = {Lang.get("moncard.name.small"), Lang.get("moncard.name.big")};
    int[] MONTHLY_CARD_EVENT_IDS = {1669, 1668};
    int[] MONTHLY_CARD_FIRST_BONUS_KOINS = {500, 1000};
    int[] MONTHLY_CARD_DAILY_BONUS_KOINS = {75, 200};
    int[] MONTHLY_CARD_TYPES_USD = {5, 10};

    String[] MONTHLY_CARD_VIP_TO_DAILY_BONUS = {
            /*
            null,                               // VIP 0
            "[]",                               // VIP 1
            "[2,45,3,1,10,1]",                  // VIP 2
            "[2,55,3,1,10,1]",                  // ...
            "[2,85,3,1,10,1]",
            "[2,100,3,1,10,2]",
            "[2,120,3,1,10,2,3,2,30000,1]",
            "[2,130,3,1,10,3,3,2,30000,2]",
            "[2,150,3,1,10,3,3,2,30000,2]",
            "[2,180,3,1,10,4,3,2,30000,3]",
            "[2,200,3,1,10,4,3,2,30000,3]",
            "[2,225,3,1,10,5,3,2,30000,3]",
            "[2,240,3,1,10,5,3,2,30000,4]",
            "[2,255,3,1,10,5,3,2,30000,5]"
             */
    };

    String[] VIP_OVERSTEP_BONUS = {
            null,                               // VIP 0
            "[3,2,68,50]",                      // VIP 1
            "[6,14,1,6,56,1]",                  // VIP 2
            "[6,35,1,6,77,1]",                  // ...
            "[6,17,1,6,59,1]",
            "[6,38,1,6,80,1]",
            "[3,1,36,30]",
            "[3,2,107,50]",
            "[6,83,1,6,41,1,6,20,1,6,62,1]",
            "[3,1,36,80]",
            "[3,2,40014,50,3,1,36,50]",
            "[3,3,6,50]",
            "[3,1,53,1,3,3,6,50]",
            "[7,68,1,1]",
            "[7,70,1,1]",
            "[7,81,1,1]",
            "[7,82,1,1]",
            "[7,124,1,1]",
            "[7,125,1,1]",
    };

    List<Integer> mergedServerList = Arrays.asList(
        /*
            2, 3,           // +1
            5,              // +4
            7, 8,           // +6
            10,             // +9
            12,             // +11
            14,             // +13
            16, 17,         // +15
            19,             // +18
            21, 22, 23,     // 20
            25, 26, 27,     // 24
            29, 30, 31,     // 28
            33, 34, 35      // 32
        */
    );
    Map<Integer, Integer> mergedServerMap = new HashMap<Integer, Integer>() {{
        /*
        put(2, 1);
        put(3, 1);
        put(5, 4);
        put(7, 6);
        put(8, 6);
        put(10, 9);
        put(12, 11);
        put(14, 13);
        put(16, 15);
        put(17, 15);
        put(19, 18);
        put(21, 20);
        put(22, 20);
        put(23, 20);
        put(25, 24);
        put(26, 24);
        put(27, 24);
        put(29, 28);
        put(30, 28);
        put(31, 28);
        put(33, 32);
        put(34, 32);
        put(35, 32);
        */
    }};
}
