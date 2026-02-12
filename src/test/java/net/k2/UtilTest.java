package net.k2;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.k2.controller.bean.Config;
import net.k2.dao.ConfigDao;
import org.junit.Before;
import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

//@RunWith(SpringJUnit4ClassRunner.class)
//@SpringApplicationConfiguration(classes = App.class)
public class UtilTest {

    @Autowired
    private ConfigDao configDao;

    @Test
    public void testHpass() {
        String username = "truongvodich";
        String password = "123456";
        String salt = "reset";
        String hash = Util.hash(username + password + salt);
        String hpass = Util.hpass(HashType.MD5, salt, hash);
        System.out.println(hash);
        System.out.println(hpass);
    }

    @Test
    public void testGenSession() {
        System.out.println(RandomUtil.genSessionId());
    }

    @Test
    public void testValidUsername() {
        System.out.println(Util.isValidUsername("FB123"));
        System.out.println(Util.isValidUsername("fab123"));
        System.out.println(Util.isValidUsername("admin1"));
        System.out.println(Util.isValidUsername("Admin"));
    }

    @Test
    public void testVersion2Int() {
        System.out.println(Util.convertVersion2Int("1.2.1"));
    }

    @Before
    public void beforeTestExRates() {
    }

    @Test
    public void testExRates() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        Config.ExchangeRates exchangeRates = mapper.readValue(configDao.select("exchange_rates"), Config.ExchangeRates.class);
        System.out.println(exchangeRates);
        int koinSms = Util.recipient2Koin("8685", exchangeRates);
        int koinCard = Util.card2Koin(100000, exchangeRates);
        System.out.println(">>>>>>>>>>>>> sms:" + koinSms);
        System.out.println(">>>>>>>>>>>> card:" + koinCard);
    }

    @Test
    public void testGenPass() {
        for (int i = 0; i < 100; i++) {
            System.out.println(RandomUtil.genPassword());
        }
    }

    @Test
    public void testNormalizeMobile() {
        System.out.println(">>>>>>>>>>" + Util.normalizeMobile("+84904294454"));
        System.out.println(">>>>>>>>>>" + Util.normalizeMobile("84904294454"));
        System.out.println(">>>>>>>>>>" + Util.normalizeMobile("0904294454"));
    }

    @Test
    public void testIssuer() {
        System.out.println(">>>>>>" + Util.getPay1Issuer("VINA"));
        System.out.println(">>>>>>" + Util.getPay1Issuer("VTT"));
        System.out.println(">>>>>>" + Util.getPay1Issuer("MEGA"));
    }

    @Test
    public void testHash() {
        System.out.println(">>>>>" + Util.hmacDigest("HmacSHA256", "data", "key"));
        // PHP: echo hash_hmac("sha256", "data", "key");
    }

    @Test
    public void testTime() {
        String from = "2014-08-06 16:00:00";
        String to = "2014-08-06 16:59:59";
        System.out.println(">>>>>>>>>>>" + TimeUtil.isNowBetween(from, to));
    }

    @Test
    public void testFakeCard() {
        System.out.println(">>>>>>>>>>" + Util.isFakeCard("27071983qwerty100000a"));
    }

    @Test
    public void testSwapNumber() {
        Integer[] arr = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
//        Util.swap(arr, 0, 9);
//        System.out.println(Arrays.toString(arr));

        int pos = 0;
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] % 3 == 0) {
                Util.swap(arr, i, pos++);
            }
        }
        System.out.println(Arrays.toString(arr));

        // method 1
        RandomUtil.shuffleArray(arr);
        for (int one : arr) {
            System.out.print(one + " ");
        }
        System.out.println();

        // method 2
        List l = Arrays.asList(arr);
        Collections.shuffle(l);
        System.out.println(l);
    }

    @Test
    public void testNormalizeUsername() {
        System.out.println(Util.isValidUsername("bo123_s11"));
        System.out.println(Util.normalizeUsername("aBA_s2"));
    }

    @Test
    public void testHttpGet() throws IOException {
        System.out.println(Util.sendHttpGet("https://farm01.myg.vn/dtq/assets/IOS/"));
    }

    @Test
    public void testExtractNumber() {
        System.out.println(Util.extractNumber("q02"));
        System.out.println(Util.extractNumber("5q"));
        System.out.println(Util.extractNumber("17|qqqq"));
        System.out.println(Util.extractNumber("Str87uyuy232"));
        System.out.println(Util.extractNumber("|9.4{q}"));
        System.out.println(Util.extractNumber(""));
        System.out.println(Util.extractNumber("q"));
    }

    @Test
    public void testGetLastServerId() {
        System.out.println(Util.getLastServerId(null));
        System.out.println(Util.getLastServerId(""));
        System.out.println(Util.getLastServerId("1,"));
        System.out.println(Util.getLastServerId("1,2,"));
        System.out.println(Util.getLastServerId("2,1,3,"));
        System.out.println(Util.getLastServerId("1,2"));
    }

    @Test
    public void testNextMonth() {
        System.out.println(TimeUtil.nextMonth(null));
    }

    @Test
    public void testNextWeek() {
        System.out.println(TimeUtil.nextWeek());
    }

    @Test
    public void testNormalizeItem() {
        System.out.println(Util.itemContainsUserLevel("[1,2]"));
        System.out.println(Util.itemContainsUserLevel("[1,2*lv]"));
        int userLevel = 2;
        System.out.println(Util.normalizeItem("[1,2]", userLevel));
        System.out.println(Util.normalizeItem("[1,2*lv]", userLevel));
        System.out.println(Util.normalizeItem("[1, 10*lv, 100, 1000*lv]", userLevel));
    }
}
