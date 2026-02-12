package net.k2.controller;

import net.k2.App;
import net.k2.Const;
import net.k2.Util;
import net.k2.controller.bean.FBBusiMap;
import net.k2.controller.bean.FBBusiMapData;
import net.k2.controller.bean.FBUser;
import net.k2.controller.bean.Message;
import net.k2.dao.MemRepo;
import net.k2.dao.RedisRepo;
import net.k2.dao.UserDao;
import net.k2.dao.model.User;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.SpringApplicationConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@RunWith(SpringJUnit4ClassRunner.class)
@SpringApplicationConfiguration(classes = App.class)
@SuppressWarnings("SpringJavaAutowiringInspection")
public class UserControllerTest {

    @Autowired
    private UserDao userDao;
    @Autowired
    private RedisRepo redisRepo;
    @Autowired
    private MemRepo memRepo;
    @Autowired
    private RestTemplate restTemplate;
    @Autowired
    private RestTemplate newRestTemplate;
    @Autowired
    private RestTemplate restTemplate2;

    @Before
    public void before() {
        // Set a breakpoint here to debug restTemplate
    }

    @After
    public void after() {
    }

    @Test
    public void testDB() {
        int count = userDao.count();
        System.out.println(">>>>>>>>>>>>>>>" + count);
    }

    @Test
    public void testDB2() {
        User user = userDao.selectUser(1);
        System.out.println(">>>>>>>>>>" + user);
    }

    @Test
    public void testDB3() {
        String[] usernames = new String[]{"truong", "truong1"};
        List<User> users = userDao.selectUsers(usernames);
        System.out.println(">>>>>>" + users);
    }

    @Test
    public void testRedis() {
        Map<String, String> fruits = new HashMap<>();
        fruits.put("apple", "red");
        fruits.put("mango", "yellow");
        fruits.put("papaya", "green");
        redisRepo.multiSet(fruits);
        List<String> fruits2 = redisRepo.multiGet(Arrays.asList("apple", "papaya"));
        System.out.println(">>>>>>>" + fruits2);

        final String k = "tempkey";
        redisRepo.set(k, "dtq", 10);
        String v = redisRepo.get(k);
        System.out.println(">>>>>>>>>>>>>>" + v);
        redisRepo.del(k);
    }

    @Test
    public void testMem() {
        String k = "tempkey";
        memRepo.set(k, "wow", 20);
        String v = memRepo.get(k);
        System.out.println(">>>>>>>>" + v);
    }

    @Test
    public void testFacebookApi() {
        String accessToken = "CAAKZAZCtIrHSYBALCQFRdZC8N5ZAlS3oxvUTKklzpOEXv20RKfhp0ww4KqO0Olba8ywdpiX5usXFMnDriTevB9bLKlZBUBUnW4CQZAaNMZAxx6T0priUgk8AGBJdWVnsM9K1dSBbuftCYNEA6HKizpmXaIWpSBhG1vMCzXZBUURqYZCJC1fOPhZCaFoGZCCjcfTnxWcZA2s0aiddXu5zZAD3wVIJi";

        FBUser fbUser = restTemplate.getForObject(Const.FACEBOOK_ACCESS_TOKEN_API, FBUser.class, accessToken);
        System.out.println(">>>>>>>>>>>>>>>>>>>>>" + fbUser);

        FBBusiMap fbBusiMap = restTemplate.getForObject(Const.FACEBOOK_ACCESS_TOKEN_BUSINESS_API, FBBusiMap.class, accessToken);
        System.out.println("++++++" + fbBusiMap);

        List<FBBusiMapData> appList = fbBusiMap.getData();

        int appListSize = appList.size();
        String[] fbUsernames = new String[appListSize];
        for (int i = 0; i < appListSize; i++) {
            long id = appList.get(i).getId();
            fbUsernames[i] = Util.usernameFb(String.valueOf(id));
            System.out.println("-" + i + "-:" + fbUsernames[i]);
        }

    }

    @Test
    public void testRegister() {
        String url = "http://api.datamquoc.com:9010/register" +
                "?username={username}" +
                "&password={password}" +
                "&salt={salt}" +
                "&checksum={checksum}" +
                "&udid={udid}" +
                "&cp={cp}" +
                "&os={os}" +
                "&osVersion={osVersion}" +
                "&device={device}" +
                "&version={version}" +
                "&mobile={mobile}" +
                "&regFull={regFull}";
        String username = "truong100";
        String password = "123456";
        String salt = "154";
        String udid = "idid";
//        String checksum = Util.hash(username + password + salt); // old
        String checksum = Util.hash(username + password + salt + udid); // new
        System.out.println(checksum);
        String cp = "cp7";
        String os = "WIN";
        String osVersion = "10-Ten";
        String device = "Truong+O.E.M.";
        String version = "1.0.0";
        String mobile = "0777777777";
        String regFull = "{\"id\":\"013052465\",\"email\":\"dang@grepgame.com\",\"dob\":\"16/6/1990\",\"name\":\"Dinh La Thang\"}";

        // Test rate limiter
        for (int i = 0; i < 1; i++) {
            Message result = restTemplate.getForObject(url, Message.class,
                    username,
                    password,
                    salt,
                    checksum,
                    udid,
                    cp,
                    os,
                    osVersion,
                    device,
                    version,
                    mobile,
                    regFull
            );
            System.out.println(result);
        }
    }

    @Test
    public void testLogin() {
        String url = "http://api.datamquoc.com:9010/login" +
                "?username={username}" +
                "&password={password}" +
                "&salt={salt}" +
                "&checksum={checksum}" +
                "&os={os}" +
                "&osVersion={osVersion}" +
                "&device={device}" +
                "&udid={udid}" +
                "&version={version}" +
                "&cp={cp}";
        String username = "truong100";
        String password = "123456";
        String salt = "salt888";
        String checksum = Util.hash(username + password + salt);
        String os = "IOS";
        String osVersion = "10-Ten";
        String device = "Truong+O.E.M.";
        String udid = "new";
        String version = "1.0.0";
        String cp = "test";

        // Test rate limiter
        for (int i = 0; i < 1; i++) {
            Object result = restTemplate.getForObject(url, Object.class,
                    username,
                    password,
                    salt,
                    checksum,
                    os,
                    osVersion,
                    device,
                    udid,
                    version,
                    cp
            );
            System.out.println(result);
        }
    }

    @Test
    public void testLoginInstant() {
        String url = "http://api.datamquoc.com:9010/loginInstant" +
                "?udid={udid}" +
                "&salt={salt}" +
                "&checksum={checksum}" +
                "&os={os}" +
                "&osVersion={osVersion}" +
                "&device={device}" +
                "&version={version}" +
                "&cp={cp}";
        String udid = "ffffffff-ffff-ffff-ffff-ffffffffffff";
        String salt = "salt888";
        String checksum = Util.hash(udid + salt);
        String os = "IOS";
        String osVersion = "10-Ten";
        String device = "Truong+O.E.M.";
        String version = "1.0.0";
        String cp = "test";

        Object result = restTemplate.getForObject(url, Object.class,
                udid,
                salt,
                checksum,
                os,
                osVersion,
                device,
                version,
                cp);
        System.out.println(result);
    }

    @Test
    public void testLinkAcc() {
        String url = "http://api.datamquoc.com:9010/linkAcc" +
                "?udid={udid}" +
                "&usernameLink={usernameLink}" +
                "&passwordLink={passwordLink}" +
                "&salt={salt}" +
                "&checksum={checksum}";
        String udid = "496655b9-adca-4066-9b34-69a568214cb4"; // "5e81e830-195d-4383-ad8f-705b41cce67f";
        String usernameLink = "boooooom2_link";
        String passwordLink = "123456";
        String salt = "salty";
        String checksum = Util.hash(udid + usernameLink + passwordLink + salt); // new

        Message result = restTemplate.getForObject(url, Message.class,
                udid,
                usernameLink,
                passwordLink,
                salt,
                checksum
        );
        System.out.println(url);
        System.out.println(result);

        url = "http://api.datamquoc.com:9010/linkAcc" +
                "?fbUsername={fbUsername}" +
                "&usernameLink={usernameLink}" +
                "&passwordLink={passwordLink}" +
                "&salt={salt}" +
                "&checksum={checksum}";
        String fbUsername = "fb1072138412932532";
        usernameLink = "hoanganh_link";
        passwordLink = "123456";
        salt = "salty";
        checksum = Util.hash(fbUsername + usernameLink + passwordLink + salt);

        result = restTemplate.getForObject(url, Message.class,
                fbUsername,
                usernameLink,
                passwordLink,
                salt,
                checksum
        );
        System.out.println(url);
        System.out.println(result);
    }

    @Test
    public void testChangePassword() {
        String url = "http://api.datamquoc.com:9010/changePassword" +
                "?username={username}" +
                "&oldPassword={oldPassword}" +
                "&salt={salt}" +
                "&checksum={checksum}" +
                "&newPassword={newPassword}";
        String username = "truong1000";
        String oldPassword = "123456";
        String salt = "salty";
        String checksum = Util.hash(username + oldPassword + salt);
        String newPassword = "123456";

        Message result = restTemplate.getForObject(url, Message.class,
                username,
                oldPassword,
                salt,
                checksum,
                newPassword
        );
        System.out.println(url);
        System.out.println(result);
    }

    @Test
    public void testSelectScreenNames() {
        List<Integer> serverIds = new ArrayList<>();
        serverIds.add(1);
        serverIds.add(2);
        serverIds.add(1);
        List<Map<String, Object>> names = userDao.selectScreenNames("xnamdaigia", serverIds);
        System.out.println(names);
    }
}
