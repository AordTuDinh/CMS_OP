package net.k2.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import net.k2.*;
import net.k2.component.Cache;
import net.k2.component.Lang;
import net.k2.controller.bean.*;
import net.k2.dao.*;
import net.k2.dao.model.*;
import net.k2.myg.AccountType;
import net.k2.myg.MygApi;
import net.k2.myg.bean.Result;
import net.k2.service.CommonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import redis.clients.jedis.JedisPool;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Slf4j
@RestController
public class UserController implements IController {

    private final UserDao userDao;
    private final UserDetailsDao userDetailsDao;
    private final BlockGenericDao blockGenericDao;
    private final ConfigDao configDao;
    private final UserUdidDao userUdidDao;
    private final RedisRepo redisRepo;
    private final CacheRepo cacheRepo;
    private final RestTemplate restTemplate;
    private final RestTemplate newRestTemplate;
    private final ObjectMapper mapper;
    private final JedisPool jedisPool;
    private final PoisonWord poisonWord;
    private final IpChecking ipChecking;
    private final MygApi mygApi;
    private final EventDao eventDao;
    private final CommonService commonService;
    private final LogForRetentionRateDao logForRetentionRateDao;
    private final LogNapKoinDao logNapKoinDao;
    private final PasswordEncoder passwordEncoder;

    @Value("${myg_auth}")
    private Boolean MYG;
    @Value("${gamo_auth}")
    private Boolean GAMO;
    @Value("${app_name}")
    private String APP_NAME;

    private enum UserType {NORMAL, LINK, FACEBOOK, INSTANT, GOSU}

    private final List<String> noPrecheckUsers = Arrays.asList(
            // Funtap
            "lov3then@gmail.com",
            "duongnd.ptit174@gmail.com",
            "linhptn@funtap.vn",
            "hat29051999@gmail.com",
            "anhtu@funtap.vn",
            "ngothanhbinh5@gmail.com",
            "quangtrung941999@gmail.com",
            "caohoainam2508@gmail.com",
            // K2
            "dang@grepgame.com",
            "chuchocon2013@gmail.com",
            "truong@k2tek.net",
            "dev3@grepgame.com",
            "huynguyennd0711@gmail.com"
    );

    @Autowired
    public UserController(UserDao userDao,
                          UserDetailsDao userDetailsDao,
                          BlockGenericDao blockGenericDao,
                          ConfigDao configDao,
                          UserUdidDao userUdidDao,
                          RedisRepo redisRepo,
                          @Qualifier("memRepoImpl") CacheRepo cacheRepo,
                          RestTemplate restTemplate,
                          RestTemplate newRestTemplate,
                          ObjectMapper mapper,
                          JedisPool jedisPool,
                          PoisonWord poisonWord,
                          IpChecking ipChecking,
                          MygApi mygApi,
                          EventDao eventDao,
                          CommonService commonService,
                          LogForRetentionRateDao logForRetentionRateDao,
                          LogNapKoinDao logNapKoinDao,
                          PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.userDetailsDao = userDetailsDao;
        this.blockGenericDao = blockGenericDao;
        this.configDao = configDao;
        this.userUdidDao = userUdidDao;
        this.redisRepo = redisRepo;
        this.cacheRepo = cacheRepo;
        this.restTemplate = restTemplate;
        this.newRestTemplate = newRestTemplate;
        this.mapper = mapper;
        this.jedisPool = jedisPool;
        this.poisonWord = poisonWord;
        this.ipChecking = ipChecking;
        this.mygApi = mygApi;
        this.eventDao = eventDao;
        this.commonService = commonService;
        this.logForRetentionRateDao = logForRetentionRateDao;
        this.logNapKoinDao = logNapKoinDao;
        this.passwordEncoder = passwordEncoder;
    }

    @RequestMapping("/timeout")
    public String timeout() {
        try {
            System.out.println("START timeout()");
            Thread.sleep(15 * 1000);
            System.out.println("END timeout()");
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        return null;
    }

    @RequestMapping("/register")
    public Message register(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String salt,
            @RequestParam String checksum,
            @RequestParam String udid,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String mobile,
            @RequestParam(required = false) String regFull,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);
        Message check = precheck(cp, os, ip, udid, UserType.NORMAL, null);
        if (check != null) {
            return check;
        }

        Status status = Status.ERROR;
        String desc = null;

        String regName = null;
        try {
            RegFull regObj = mapper.readValue(regFull, RegFull.class);
            regName = regObj.getName();
        } catch (Exception ignored) {
        }

        if (Util.isValidUsername(username) && !poisonWord.contains(username)) {
            if (!poisonWord.contains(regName)) {
                if (Util.isValidChecksum(username + password + salt, checksum) // old
                        || Util.isValidChecksum(username + password + salt + udid, checksum) // new
                ) {
                    username = username.toLowerCase();
                    User user = userDao.selectUser(username);
                    if (user == null) {

                        boolean pass = true;
                        if (MYG && request != null) { // login() calls register() with parameter request=null
                            Result register = mygApi.register(username, password, os, ip, mobile);
                            if (register.getStatus() != Status.SUCCESS) {
                                pass = false;
                                desc = register.getMessage();
                            }
                        }

                        if (pass) {
                            Pair<String, String> cps = Util.splitCP(cp);
                            cp = cps.l;
                            String subcp = cps.r;
                            String hash = Util.hash(username + password + salt);
                            String hpass = Util.hpass(HashType.MD5, salt, hash);
                            user = insertUser(username, hpass, cp, os, osVersion, device, udid, version, mobile, null, subcp, regFull, ip, false, country);
                            if (user != null) {
                                status = Status.SUCCESS;
                                desc = Lang.get("user.register.ok");
                            } else {
                                desc = Lang.get("db.error");
                            }
                        }
                    } else {
                        desc = Lang.get("username.exist");
                    }
                } else {
                    desc = Lang.get("user.register.fail");
                }
            } else {
                desc = Lang.get("fullname.invalid");
            }
        } else {
            desc = Lang.get("username.invalid");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/login")
    public Message login(
            @RequestParam(value = "username") String email,
            @RequestParam String password,
            @RequestParam String salt,
            @RequestParam String checksum,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String udid,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false, defaultValue = "true") boolean session,
            @RequestParam(required = false) String operator,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        //log.info("gsession=" + request.getHeader("gsession"));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);
        Message check = precheck(cp, os, ip, udid, UserType.NORMAL, email);
        if (session && check != null) {
            return check;
        }
        Status status = Status.ERROR;
        String desc;
        if (Util.isValidChecksum(email + password + salt, checksum)) {
            email = email.trim();
            password = password.trim();
            if ("".equals(email) || "".equals(password)) {
                return Message.build(log, status, "Email or password must not be empty.");
            }
            /*if (!email.contains("@")) {
                return Message.build(log, status, "Email is invalid.");
            }*/
            User user = userDao.selectByEmail(email);
            if (user != null) {
                if (
                        (email.equalsIgnoreCase(user.getEmail()) && user.getEmailActivated() != 2) ||
                                (email.equalsIgnoreCase(user.getEmailInGame()) && user.getEmailInGameActivated() != 2)) { // not activated
                    desc = "Email not activated yet";
                } else {
                    String hpass = user.getHpass();
                    UserType userType = UserType.NORMAL;
                    if (!Util.isEmpty(hpass)) {
                        if (passwordEncoder.matches(password, hpass)) {
                            if (userDao.nofLastUdids(udid) >= 5 && !userDao.hasLastUdid(user.getId(), udid)) {
                                desc = "Only 5 users can be registered on 1 device.";
                            } else {
                                updateLastLogin(user, os, osVersion, device, udid, version, operator, ip, country);
                                return loginOk(user, os, version, cp, ip, session, userType, operator);
                            }

                        } else {
                            desc = Lang.get("password.incorrect");
                        }
                    } else {
                        desc = Lang.get("username.can_not.login");
                    }
                }
            } else {
                desc = Lang.get("email.not.exist");
            }
        } else {
            desc = Lang.get("login.fail");
        }
        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginInstant")
    public Message loginInstant(
            @RequestParam String udid,
            @RequestParam String salt,
            @RequestParam String checksum,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false, defaultValue = "true") boolean session,
            @RequestParam(required = false) String operator,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);
        Message check = precheck(cp, os, ip, udid, UserType.INSTANT, udid);
        if (check != null) {
            return check;
        }

        Status status = Status.ERROR;
        String desc = null;

        if (!Util.isEmpty(udid)) {
            if (Util.isValidChecksum(udid + salt, checksum)) {
                if (udid.equalsIgnoreCase("new")) {
                    udid = RandomUtil.genSessionId();
                }

                UserUdid uu = userUdidDao.select(udid);
                boolean firstUdid = (uu == null);
                String username = Util.usernameNinnekoInstant(uu != null ? uu.getId() : userUdidDao.insertAndReturnId(udid));
                User user = userDao.selectUser(username);

                boolean pass = true;
                if (user != null) {
                    if (MYG) {
                        Result loginInstant = mygApi.loginInstant(AccountType.INSTANT_PLAY, username, null, os, ip);
                        if (loginInstant.getStatus() != Status.SUCCESS) {
                            pass = false;
                            desc = loginInstant.getMessage();

                            // FIX: accounts of the 2 systems do not match
                            Result registerInstant = mygApi.registerInstant(AccountType.INSTANT_PLAY, username, null, os);
                            if (registerInstant.getStatus() == Status.SUCCESS) {
                                pass = true;
                                desc = null;
                            }
                        }
                    }
                    if (pass) {
                        if (userDao.nofLastUdids(udid) >= 5 && !userDao.hasLastUdid(user.getId(), udid)) {
                            pass = false;
                            desc = "Only 5 users can be registered on 1 device.";
                        } else {
                            updateLastLogin(user, os, osVersion, device, udid, version, operator, ip, country);
                        }
                    }
                } else {
                    if (MYG) {
                        Result registerInstant = mygApi.registerInstant(AccountType.INSTANT_PLAY, username, null, os);
                        if (registerInstant.getStatus() != Status.SUCCESS) {
                            pass = false;
                            desc = registerInstant.getMessage();

                            // FIX: accounts of the 2 systems do not match
                            Result loginInstant = mygApi.loginInstant(AccountType.INSTANT_PLAY, username, null, os, ip);
                            if (loginInstant.getStatus() == Status.SUCCESS) {
                                pass = true;
                                desc = null;
                            }
                        }
                    }
                    if (userDao.nofLastUdids(udid) >= 5) {
                        pass = false;
                        desc = "Only 5 users can be registered on 1 device.";
                    }
                    if (pass) {
                        Pair<String, String> cps = Util.splitCP(cp);
                        cp = cps.l;
                        String subcp = cps.r;

                        user = insertUser(username, null, cp, os, osVersion, device, udid, version, null, null, subcp, null, ip, firstUdid, country);
                    }
                }
                if (user != null) {
                    if (pass) {
                        return loginOk(user, os, version, cp, ip, session, UserType.INSTANT, operator);
                    }
                }
            } else {
                desc = Lang.get("login.fail");
            }
        } else {
            desc = Lang.get("udid.not.exist");
        }

        return Message.build(log, status, desc);
    }


    @RequestMapping("/loginWeb")
    public Message loginWeb(
            @RequestParam(value = "username") String email,
            @RequestParam String password,
            @RequestParam String salt,
            @RequestParam String checksum,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc;
        if (Util.isValidChecksum(email + password + salt, checksum)) {
            email = email.trim();
            password = password.trim();
            if ("".equals(email) || "".equals(password)) {
                return Message.build(log, status, "Email or password must not be empty.");
            }
            /*if (!email.contains("@")) {
                return Message.build(log, status, "Email is invalid.");
            }*/
            User user = userDao.selectByEmail(email);
            if (user != null) {
                if (
                        (email.equalsIgnoreCase(user.getEmail()) && user.getEmailActivated() != 2) ||
                                (email.equalsIgnoreCase(user.getEmailInGame()) && user.getEmailInGameActivated() != 2)) { // not activated
                    desc = "Email not activated yet";
                } else {
                    String hpass = user.getHpass();
                    UserType userType = UserType.NORMAL;
                    if (!Util.isEmpty(hpass)) {
                        if (passwordEncoder.matches(password, hpass)) {
                            return new MessageLoginWeb(user.getId(), user.getName());
                        } else {
                            desc = Lang.get("password.incorrect");
                        }
                    } else {
                        desc = Lang.get("username.can_not.login");
                    }
                }
            } else {
                desc = Lang.get("email.not.exist");
            }
        } else {
            desc = Lang.get("login.fail");
        }
        return Message.build(log, status, desc);
    }

    @RequestMapping("/arenaWin")
    public ArenaWin arenaWin(
            @RequestParam int userId,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        User user = userDao.selectUser(userId);
        if (user == null) {
            return new ArenaWin(0, 0);
        }
        int arenaWin = redisRepo.setStringIsMember("arenawin:" + TimeUtil.today2(), String.valueOf(userId)) ? 1 : 0;
        return new ArenaWin(user.getCreatedOn().getTime() / 1000, arenaWin);
    }


    @RequestMapping("/linkAcc")
    public Message linkAcc(
            @RequestParam(required = false) String udid,
            @RequestParam(required = false) String fbUsername,
            @RequestParam String usernameLink,
            @RequestParam String passwordLink,
            @RequestParam String salt,
            @RequestParam String checksum,
            @RequestParam(required = false) String mobile,
            HttpServletRequest request) {
        log.info(Util.getUrl(request));
        Status status = Status.ERROR;
        String desc = null;

        User user = null;
        if (!Util.isEmpty(fbUsername)) {
            if (Util.isValidChecksum(fbUsername + usernameLink + passwordLink + salt, checksum)) {
                user = userDao.selectUser(fbUsername);
            } else {
                desc = Lang.get("account.create.link.facebook.fail");
            }
        } else if (!Util.isEmpty(udid)) {
            if (Util.isValidChecksum(udid + usernameLink + passwordLink + salt, checksum)) {
                user = userDao.selectInstantUser(udid);
            } else {
                desc = Lang.get("account.create.link.instant.fail");
            }
        } else {
            desc = Lang.get("id.not.exist");
        }

        if (user != null) {
            String dbUsernameLink = user.getUsernameLink();
            if (Util.isEmpty(dbUsernameLink)) {

                boolean pass = true;
                if (MYG) {
                    Result register = mygApi.register(usernameLink, passwordLink, "NULL", "", mobile);
                    if (register.getStatus() != Status.SUCCESS) {
                        pass = false;
                        desc = register.getMessage();
                    }
                }

                if (pass) {
                    if (Util.isValidUsername(usernameLink) && !poisonWord.contains(usernameLink)) {
                        if (userDao.selectUser(usernameLink) == null) {
                            boolean ok = createLinkAccount(user, usernameLink, passwordLink, salt, mobile);
                            if (ok) {
                                status = Status.SUCCESS;
                                desc = Lang.get("user.create.link.ok");
                            } else {
                                desc = Lang.get("db.error");
                            }
                        } else {
                            desc = Lang.get("username.exist");
                        }
                    } else {
                        desc = Lang.get("username.invalid");
                    }
                }

            } else {
                desc = Lang.get("instant.play.connect.already");
            }
        } else {
            desc = Lang.get("account.not.exist");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginFB")
    public Message loginFB(
            @RequestParam String fbId,
            @RequestParam String accessToken,
            @RequestParam String salt,
            @RequestParam String checksum,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String udid,
            @RequestParam(required = false) String version,
            @RequestParam(required = false, defaultValue = "true") boolean session,
            @RequestParam(required = false) String operator,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);
        Message check = precheck(cp, os, ip, udid, UserType.FACEBOOK, fbId);
        if (check != null) {
            return check;
        }

        Status status = Status.ERROR;
        String desc = null;

        if (Util.isValidChecksum(fbId + accessToken + salt, checksum)) {
            FBUser fbUser = null;
//            FBBusiMap fbBusiMap; // Don't need FB business
            String username = null;
            try {
                /*
                fbBusiMap = restTemplate.getForObject(Const.FACEBOOK_ACCESS_TOKEN_BUSINESS_API, FBBusiMap.class, accessToken);
                List<FBBusiMapData> appList = fbBusiMap.getData();

                int appListSize = appList.size();
                String[] fbUsernames = new String[appListSize];
                for (int i = 0; i < appListSize; i++) {
                    long id = appList.get(i).getId();
                    fbUsernames[i] = Util.usernameFb(id);
                }
                username = fbUsernames[0];

                List<User> listFBUser = userDao.selectUsers(fbUsernames);
                if (listFBUser != null && listFBUser.size() > 0) {
                    username = listFBUser.get(0).getUsername();
                }
                */

                fbUser = restTemplate.getForObject(Const.FACEBOOK_ACCESS_TOKEN_API, FBUser.class, accessToken);
                fbId = String.valueOf(fbUser.getId());
                username = Util.usernameFb(fbId);
            } catch (Exception e) {
                log.error("EXCEPTION ▶ ", e);
            }

            if (username != null /*&& fbUser != null*/) {
                String email = fbUser.getEmail();
                User user = userDao.selectUser(username);

                boolean pass = true;
                if (user != null) {
                    if (MYG) {
                        Result loginInstant = mygApi.loginInstant(AccountType.FACEBOOK, username, email, os, ip);
                        if (loginInstant.getStatus() != Status.SUCCESS) {
                            pass = false;
                            desc = loginInstant.getMessage();

                            // FIX: accounts of the 2 systems do not match
                            Result registerInstant = mygApi.registerInstant(AccountType.FACEBOOK, username, email, os);
                            if (registerInstant.getStatus() == Status.SUCCESS) {
                                pass = true;
                                desc = null;
                            }
                        }
                    }
                    if (pass) {
                        updateLastLogin(user, os, osVersion, device, udid, version, operator, ip, country);
                    }
                } else {
                    if (MYG) {
                        Result registerInstant = mygApi.registerInstant(AccountType.FACEBOOK, username, email, os);
                        if (registerInstant.getStatus() != Status.SUCCESS) {
                            pass = false;
                            desc = registerInstant.getMessage();

                            // FIX: accounts of the 2 systems do not match
                            Result loginInstant = mygApi.loginInstant(AccountType.FACEBOOK, username, email, os, ip);
                            if (loginInstant.getStatus() == Status.SUCCESS) {
                                pass = true;
                                desc = null;
                            }
                        }
                    }
                    if (pass) {
                        Pair<String, String> cps = Util.splitCP(cp);
                        cp = cps.l;
                        String subcp = cps.r;
                        user = insertUser(username, null, cp, os, osVersion, device, udid, version, null, email, subcp, null, ip, false, country);
                    }
                }
                assert user != null;

                if (pass) {
                    return loginOk(user, os, version, cp, ip, session, UserType.FACEBOOK, operator);
                }
            } else {
                desc = Lang.get("facebook.connect.fail");
            }
        } else {
            desc = Lang.get("facebook.login.fail");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginGosu")
    public Message loginGosu(
            @RequestParam String accessToken,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String udid,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false, defaultValue = "true") boolean session,
            @RequestParam(required = false) String operator,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String country = Util.getCountry(request);

        Status status = Status.ERROR;
        String desc;

        if (Util.isEmpty(accessToken)) {
            desc = Lang.get("access_token.empty");
        } else {
            GosuUser gosuUser = null;
            try {
                if (GAMO) {
                    String url = Const.GAMO_ACCESS_TOKEN_API.replace("<accessToken>", accessToken);
                    Instant start = Instant.now();
                    GamoAccessTokenApiResult response = newRestTemplate.postForObject(url, null, GamoAccessTokenApiResult.class);
                    log.info("GAMO ▶ Time: {}", Duration.between(start, Instant.now()));
                    log.debug("GamoAccessTokenApiResult response = {}", response);
                    if (response != null) {
                        GamoAccessTokenApiResult.GamoUser user = response.getUser();
                        if (user != null) {
                            gosuUser = new GosuUser();
                            gosuUser.setUserId(user.getUserId());
                            gosuUser.setUsername(user.getUsername());
                            gosuUser.setEmail(user.getEmail());
                        }
                    }
                } else {
                    Instant start = Instant.now();
                    gosuUser = newRestTemplate.getForObject(Const.GOSU_ACCESS_TOKEN_API, GosuUser.class, accessToken);
                    log.info("GOSU ▶ Time: {}", Duration.between(start, Instant.now()));
                }
            } catch (Exception e) {
                log.error("EXCEPTION ▶ ", e);
            }
            if (gosuUser != null) {
                String gosuId = gosuUser.getUserId();
                String email = gosuUser.getEmail();
                String username = Util.usernameGosu(gosuId);

                String ip = Util.getIp(request);
                Message check = precheck(cp, os, ip, udid, UserType.GOSU, username);
                if (check != null) {
                    return check;
                }

                User user = userDao.selectUser(username);

                check = checkCCU(user);
                if (check != null) {
                    return check;
                }

                if (user != null) {
                    updateLastLogin(user, os, osVersion, device, udid, version, operator, ip, country);
                } else {
                    user = insertUser(username, null, cp, os, osVersion, device, udid, version, null, email, null, null, ip, false, country);
                }
                assert user != null;

                return loginOk(user, os, version, cp, ip, session, UserType.GOSU, operator);
            } else {
                desc = GAMO ? Lang.get("gamo.connect.fail") : Lang.get("gosu.connect.fail");
            }
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginGosuById")
    public Message loginGosuById(
            @RequestParam String id,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String udid,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false) String operator,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);

        Status status = Status.ERROR;
        String desc;

        String username = Util.usernameGosu(id);
        User user = userDao.selectUser(username);
        if (user != null) {
            updateLastLogin(user, os, osVersion, device, udid, version, operator, ip, country);
            return loginOk(user, os, version, cp, ip, true, UserType.GOSU, operator);
        } else {
            desc = Lang.get("user.not.exist");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginById")
    public Message loginById(
            @RequestParam int id,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String udid,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false) String operator,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);
        Status status = Status.ERROR;
        String desc;
        User user = userDao.selectUser(id);
        if (user != null) {
            updateLastLogin(user, os, osVersion, device, udid, version, operator, ip, country);
            log.warn("user==" + user);
            return loginOk(user, os, version, cp, ip, true, UserType.NORMAL, operator);
        } else {
            desc = Lang.get("user.not.exist");
        }
        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginAppota")
    public Message loginAppota(
            @RequestParam String accessToken,
            @RequestParam(required = false) String os,
            @RequestParam(required = false) String osVersion,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String udid,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String cp,
            @RequestParam(required = false, defaultValue = "true") boolean session,
            @RequestParam(required = false) String operator,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);
        Message check = precheck(cp, os, ip, udid, null, null);
        if (check != null) {
            return check;
        }

        Status status = Status.ERROR;
        String desc;

        AppotaUser appotaUser = null;
        try {
            appotaUser = restTemplate.getForObject(Const.APPOTA_ACCESS_TOKEN_API, AppotaUser.class, accessToken);
        } catch (Exception ignored) {
        }
        if (appotaUser != null) {
            String username = appotaUser.getData().get("username");
            username = Util.usernameAppota(username);
            User user = userDao.selectUser(username);
            if (user != null) {
                updateLastLogin(user, os, osVersion, device, udid, version, operator, ip, country);
            } else {
                user = insertUser(username, null, "appota", os, osVersion, device, udid, version, null, null, null, null, ip, false, country);
            }
            assert user != null;

            return loginOk(user, os, version, cp, ip, session, null, operator);
        } else {
            desc = Lang.get("appota.connect.fail");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginZing")
    public Message loginZing(
            @RequestParam String zingId,
            @RequestParam String nonce,
            @RequestParam String checksum,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String ip = Util.getIp(request);
        String country = Util.getCountry(request);
        String cp = "zing";
        String os = "WEBGL";

        Status status = Status.ERROR;
        String desc;

        if (Util.isValidChecksum(zingId + nonce, checksum)) {
            String username = Util.usernameZing(zingId);
            User user = userDao.selectUser(username);
            if (user != null) {
                updateLastLogin(user, os, null, null, null, null, null, ip, country);
            } else {
                user = insertUser(username, null, cp, os, null, null, null, null, null, null, null, null, ip, false, country);
            }
            assert user != null;

            return loginOk(user, os, null, cp, ip, true, null, null);
        } else {
            desc = Lang.get("zing.login.fail");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/loginSoha")
    public Message loginSoha(
            @RequestParam String sohaId,
            @RequestParam String nonce,
            @RequestParam String checksum,
            HttpServletRequest request) throws IOException {
        log.info(Util.getUrl(request));
        String country = Util.getCountry(request);
        String ip = Util.getIp(request);
        String cp = "soha";
        String os = "WEBGL";

        Status status = Status.ERROR;
        String desc;

        if (Util.isValidChecksum(sohaId + nonce, checksum)) {
            String username = Util.usernameSoha(sohaId);
            User user = userDao.selectUser(username);
            if (user != null) {
                updateLastLogin(user, os, null, null, null, null, null, ip, country);
            } else {
                user = insertUser(username, null, cp, os, null, null, null, null, null, null, null, null, ip, false, country);
            }
            assert user != null;

            return loginOk(user, os, null, cp, ip, true, null, null);
        } else {
            desc = Lang.get("soha.login.fail");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/changePassword")
    public Message changePassword(
            @RequestParam String username,
            @RequestParam String oldPassword,
            @RequestParam String salt,
            @RequestParam String checksum,
            @RequestParam String newPassword) {
        Status status = Status.ERROR;
        String desc = null;

        if (Util.isValidChecksum(username + oldPassword + salt, checksum)) {
            username = Util.normalizeUsername(username);

            boolean pass = true;
            if (MYG) {
                Result upPass = mygApi.updatePassword(username, oldPassword, newPassword);
                if (upPass.getStatus() != Status.SUCCESS) {
                    pass = false;
                    desc = upPass.getMessage();
                }
            }

            if (pass) {
                User user = userDao.selectUser(username);
                if (user != null) {
                    // is Normal User OR Link User
                    String hpass;
                    UserType userType;
                    if (username.equalsIgnoreCase(user.getUsernameLink())) {
                        hpass = user.getHpassLink();
                        userType = UserType.LINK;
                    } else {
                        hpass = user.getHpass();
                        userType = UserType.NORMAL;
                    }

                    if (!Util.isEmpty(hpass)) {
                        String[] arr = hpass.split(",");
                        int hashTypeValue = Integer.parseInt(arr[0]);
                        String dbSalt = arr[2];
                        String dbHash = arr[3];

                        HashType hashType = HashType.get(hashTypeValue);
                        switch (hashType) {
                            case MD5:
                                String hash = Util.hash(username + oldPassword + dbSalt);
                                if (hash.equals(dbHash)) { // oldPassword is correct
                                    boolean ok;
                                    if (userType == UserType.LINK) {
                                        ok = updateHpassLink(username, newPassword, salt);
                                    } else {
                                        ok = updateHpass(username, newPassword, salt);
                                    }
                                    if (ok) {
                                        status = Status.SUCCESS;
                                        desc = Lang.get("password.change.ok");
                                    } else {
                                        desc = Lang.get("db.error");
                                    }
                                } else {
                                    desc = Lang.get("password.incorrect");
                                }
                                break;

                            default:
                                desc = Lang.get("hash.function.does.not.exist");
                        }
                    } else {
                        desc = Lang.get("user.can_not.change.password");
                    }
                } else {
                    desc = Lang.get("username.not.exist");
                }
            }

        } else {
            desc = Lang.get("password.change.fail");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/updateProfile")
    public Message updateProfile(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String mobile,
            @RequestParam String email,
            @RequestParam String salt,
            @RequestParam String checksum) {
        Status status = Status.ERROR;
        String desc = null;

        if (Util.isValidChecksum(username + password + mobile + email + salt, checksum)) {
            username = Util.normalizeUsername(username);

            User user = userDao.selectUser(username);
            if (user != null) {
                boolean updatedAlready = (!Util.isEmpty(user.getMobile()) && !Util.isEmpty(user.getEmail())); // allow changing 01 time only
                if (!updatedAlready) { // allow to change multiple times
                    boolean pass = true;
                    if (MYG) {
                        Result upProfile = mygApi.updateProfile(username, password, mobile, email);
                        if (upProfile.getStatus() != Status.SUCCESS) {
                            pass = false;
                            desc = upProfile.getMessage();
                        }
                    }

                    if (pass) {
                        // is Normal User OR Link User
                        String hpass;
                        if (username.equalsIgnoreCase(user.getUsernameLink())) {
                            hpass = user.getHpassLink();
                        } else {
                            hpass = user.getHpass();
                        }

                        if (!Util.isEmpty(hpass)) {
                            String[] arr = hpass.split(",");
                            int hashTypeValue = Integer.parseInt(arr[0]);
                            String dbSalt = arr[2];
                            String dbHash = arr[3];

                            HashType hashType = HashType.get(hashTypeValue);
                            switch (hashType) {
                                case MD5:
                                    String hash = Util.hash(username + password + dbSalt);
                                    if (hash.equals(dbHash)) { // oldPassword is correct
                                        boolean ok = updateProfile(username, mobile, email);
                                        if (ok) {
                                            status = Status.SUCCESS;
                                            desc = Lang.get("info.update.ok");
                                        } else {
                                            desc = Lang.get("db.error");
                                        }
                                    } else {
                                        desc = Lang.get("password.incorrect");
                                    }
                                    break;

                                default:
                                    desc = Lang.get("hash.function.does.not.exist");
                            }
                        } else {
                            desc = Lang.get("user.can_not.change.password");
                        }
                    }
                } else {
                    desc = Lang.get("information.updated.to.activated.mobile.email");
                }
            } else {
                desc = Lang.get("username.not.exist");
            }

        } else {
            desc = Lang.get("info.update.fail");
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/genFBPass")
    public Message genFBPass(@RequestParam String accessToken) {
        Status status = Status.ERROR;
        String desc = Lang.get("facebook.connect.fail");

        FBBusiMap fbBusiMap;
        String username = null;
        try {
            fbBusiMap = restTemplate.getForObject(Const.FACEBOOK_ACCESS_TOKEN_BUSINESS_API, FBBusiMap.class, accessToken);
            List<FBBusiMapData> appList = fbBusiMap.getData();

            int appListSize = appList.size();
            String[] fbUsernames = new String[appListSize];
            for (int i = 0; i < appListSize; i++) {
                long id = appList.get(i).getId();
                fbUsernames[i] = Util.usernameFb(String.valueOf(id));
            }

            List<User> listFBUser = userDao.selectUsers(fbUsernames);
            if (listFBUser != null && listFBUser.size() > 0) {
                username = listFBUser.get(0).getUsername();
            }
            if (username != null) {
                String newPassword = RandomUtil.genPassword();
                String salt = String.valueOf(System.currentTimeMillis());
                updateHpass(username, newPassword, salt);
                status = Status.SUCCESS;
                desc = username + "@" + newPassword;
            } else {
                desc = Lang.get("username.not.exist");
            }
        } catch (Exception ignored) {
        }

        return Message.build(log, status, desc);
    }

    @RequestMapping("/userInfo")
    public UserInfo userInfo(@RequestParam String username, @RequestParam(required = false) String serverId) {
        User user = userDao.selectUser(username);
        if (user != null) {
            if (Util.isInt(serverId)) {
                String serverIds = user.getServerIds();
                boolean update = false;
                if (serverIds == null) {
                    serverIds = serverId + ",";
                    update = true;
                } else if (!serverIds.contains(serverId + ",")) {
                    serverIds += serverId + ",";
                    update = true;
                }
                if (update) {
                    user.setServerIds(serverIds);
                    userDao.updateServerIds(user);
                }
            }

            UserInfo userInfo = new UserInfo();
            userInfo.setUserId(user.getId());
            userInfo.setCreatedOn(user.getCreatedOn());
            userInfo.setUsername(username);
            userInfo.setCp(user.getCp());
            userInfo.setOs(user.getOs());
            userInfo.setOsVersion(user.getOsVersion());
            userInfo.setDevice(user.getDevice());
            userInfo.setLastLogin(user.getLastLogin());
            userInfo.setUdid(user.getUdid());
            userInfo.setVersion(user.getVersion());
            userInfo.setMobile(user.getMobile());
            userInfo.setEmail(user.getEmail());
            userInfo.setServerIds(user.getServerIds());
            userInfo.setSubcp(user.getSubcp());
            return userInfo;
        }
        return null;
    }

    @RequestMapping("/listOfScreenNames")
    public List listOfScreenNames(@RequestParam String username) throws IOException {
        User user = userDao.selectUser(username);
        if (user != null) {
            String serverIdsStr = user.getServerIds();
            if (!Util.isEmpty(serverIdsStr)) {
                Config.Server[] servers = mapper.readValue(configDao.select("server_list", user.getCp()), Config.Server[].class);
                Map<Integer, String> serverMap = new HashMap<>();
                for (Config.Server e : servers) {
                    serverMap.put(e.getId(), e.getName());
                }

                List<Integer> serverIds = Util.parseServerIds(serverIdsStr);

                List<Map<String, Object>> screenNameList = userDao.selectScreenNames(username, serverIds);
                if (screenNameList != null) {
                    List<Config.AccountServer> result = new ArrayList<>();
                    int serverId;
                    String screenName;
                    String serverName;
                    for (Map<String, Object> e : screenNameList) {
                        serverId = ((Long) e.get("server_id")).intValue();
                        screenName = (String) e.get("screen_name");
                        serverName = serverMap.get(serverId);
                        result.add(new Config.AccountServer(serverId, serverName, screenName));
                    }
                    return result;
                }
            }
        }
        return null;
    }

    @RequestMapping("/afterLogin")
    public Message afterLogin(@RequestParam Integer userId, HttpServletRequest request) {
        log.info(Util.getUrl(request));
        User1 user1 = userDao.selectUser1(userId);
        String usernameMain = Util.extractUsernameMain(user1.getUsername());
        int serverId = user1.getServer();
        int serverIdByUsername = Util.extractServerId(user1.getUsername());

        // Unify into one function
        userInfo(usernameMain, String.valueOf(serverIdByUsername));

        boolean result1 = commonService.receiveMonCard(user1);
        boolean result2 = commonService.receiveDailyMiniEventReward(user1);
        boolean result = result1 || result2;
        Status status = result ? Status.SUCCESS : Status.NO_MAIL;

        commonService.loginToday(user1);

        // Log for Retention Rate by User
        /*
        // Redis method
        Date created = user1.getDateCreated();
        if (Util.isToday(created)) {
            redisRepo.storeNewUserId(serverId, userId);
        } else if (Util.daysOld(created) <= 30) {
            redisRepo.storeLoginUserId(serverId, userId);
        }
        */
        // Database method
        LogForRetentionRate rr = logForRetentionRateDao.select(userId);
        if (rr == null) {
            Date created = user1.getDateCreated();
            if (TimeUtil.isToday(created)) {
                logForRetentionRateDao.insert(userId, serverId);
            }
        } else {
            logForRetentionRateDao.update(rr);
        }

        // Log for Retention Rate by UDID
        String udid = userDao.selectUser(user1.getMainId()).getUdid();
        if (!Util.isEmpty(udid)) {
            boolean createdToday = TimeUtil.isToday(user1.getDateCreated());
            // UDID only
            LogForRetentionRateUdid rrUdid = logForRetentionRateDao.select(udid);
            if (rrUdid == null) {
                if (createdToday) {
                    logForRetentionRateDao.insert(udid);
                }
            } else {
                logForRetentionRateDao.update(rrUdid);
            }
            // UDID & Server
            rrUdid = logForRetentionRateDao.select(udid, serverId);
            if (rrUdid == null) {
                if (createdToday) {
                    logForRetentionRateDao.insert(udid, serverId);
                }
            } else {
                logForRetentionRateDao.update(rrUdid);
            }
        }

        return Message.build(log, status, status == Status.SUCCESS ? Lang.get("you've.got.mail") : null);
    }


    private void checkVersion(MessageLogin mLogin, String version, String os, String cp, String subcp, boolean isSubmitting) {
        if (!Util.isWeb(os) && version != null && !isSubmitting) {
            int currentVersionInt = Util.convertVersion2Int(version);
            String forceUpdateVersion = configDao.select("version_force_update", cp, os);
            int forceUpdateVersionInt = Util.convertVersion2Int(forceUpdateVersion);
            boolean forceUpdate = (currentVersionInt <= forceUpdateVersionInt);
            String showUpdateVersion = configDao.select("version_show_update", cp, os);
            int showUpdateVersionInt = Util.convertVersion2Int(showUpdateVersion);
            boolean showUpdate = (currentVersionInt <= showUpdateVersionInt);

            String latestVersion = null;
            String latestVersionUrl = null;
            if (os != null) {
                String defaultCP = "GREPGAME";
                latestVersion = configDao.select("version_latest", cp, os);
                if (latestVersion == null) { // default
                    latestVersion = configDao.select("version_latest", defaultCP, os);
                }
                latestVersionUrl = configDao.select("version_latest_url", cp, os);
                if (latestVersionUrl == null) { // default
                    latestVersionUrl = configDao.select("version_latest_url", defaultCP, os);
                }
            }
            int latestVersionInt = Util.convertVersion2Int(latestVersion);
            boolean isLatest = (currentVersionInt >= latestVersionInt);
            mLogin.setLatestVersion(isLatest ? version : (APP_NAME + " " + latestVersion));
            mLogin.setForceUpdate(forceUpdate);
            mLogin.setShowUpdate(forceUpdate ? 2 : (showUpdate ? 1 : 0));
            mLogin.setLatestVersionUrl(Util.unifyLatestVersionUrl(latestVersionUrl, subcp));
        } else {
            mLogin.setLatestVersion(version); // no update
        }

        //mLogin.setPaymentEnabled(!isSubmitting);
        boolean paymentEnabled2 = (Integer.parseInt(configDao.select("payment_enabled2", "*", os, version)) == 1);
        mLogin.setLevel(paymentEnabled2 ? 314 : 1314); // Client:: <1000: payment enabled; >1000: payment disabled
        mLogin.setCp(cp);
    }

    private User insertUser(String username, String hpass, String cp, String os, String osVersion, String device, String udid, String version, String mobile, String email, String subcp, String info, String regIp, boolean firstUdid, String country) {
        if ((udid == null || udid.equalsIgnoreCase("new"))) {
            //udid = Util.genSessionId();
        }
        if ("test".equals(cp)) { // Mistake: build production with cp='test'
            cp = "0test";
        }
        User newUser = new User();
        newUser.setUsername(username);
        newUser.setHpass(hpass);
        newUser.setCp(Util.unifyCP(cp));
        newUser.setOs(Util.unifyOS(os));
        newUser.setOsVersion(osVersion);
        newUser.setDevice(device);
        newUser.setUdid(udid);
        newUser.setVersion(version);
        newUser.setMobile(mobile);
        newUser.setEmail(email);
        newUser.setSubcp(subcp);
        newUser.setInfo(info);
        newUser.setRegIp(regIp);
        newUser.setFirstUdid(firstUdid);
        newUser.setCountry(country);
        if (userDao.insertUser(newUser)) {
            return newUser;
        }
        return null;
    }

    private void updateLastLogin(User user, String os, String osVersion, String device, String udid, String version, String operator, String ip, String country) {
        if (!("WEB".equalsIgnoreCase(os))) {
            user.setOs(Util.unifyOS(os));
            user.setOsVersion(osVersion);
            user.setDevice(device);
            user.setVersion(version);
            user.setOperator(operator);
            user.setLastLoginIp(ip);
            user.setCountry(country);
            if (Util.isEmpty(user.getUdid()) && !Util.isEmpty(udid)) {
                user.setUdid(udid);
                boolean exist = userUdidDao.exist(udid);
                if (!exist) {
                    user.setFirstUdid(true);
                    userUdidDao.insert(udid);
                }
            }
            if (!Util.isEmpty(udid)) {
                user.setLastUdid(udid);
            }
            userDao.updateLastLogin(user);
        }
    }

    private boolean updateHpass(String username, String newPassword, String salt) {
        User newUser = new User();
        newUser.setUsername(username);
        newUser.setHpass(Util.hpass(HashType.MD5, salt, Util.hash(username + newPassword + salt)));
        return userDao.updateHpass(newUser);
    }

    private boolean updateHpassLink(String username, String newPassword, String salt) {
        User newUser = new User();
        newUser.setUsernameLink(username);
        newUser.setHpassLink(Util.hpass(HashType.MD5, salt, Util.hash(username + newPassword + salt)));
        return userDao.updateHpassLink(newUser);
    }

    private boolean updateProfile(String username, String mobile, String email) {
        User newUser = new User();
        newUser.setUsername(username);
        newUser.setMobile(mobile);
        newUser.setEmail(email);
        return userDao.updateProfile(newUser);
    }

    private boolean createLinkAccount(User user, String usernameLink, String passwordLink, String salt, String mobile) {
        usernameLink = usernameLink.toLowerCase();
        String hash = Util.hash(usernameLink + passwordLink + salt);
        String hpassLink = Util.hpass(HashType.MD5, salt, hash);
        user.setUsernameLink(usernameLink);
        user.setHpassLink(hpassLink);
        user.setMobile(mobile);
        return userDao.updateLinkAccount(user);
    }

    private Message loginOk(User user, String os, String version, String clientCP, String ip, boolean session, UserType userType, String operator) throws IOException {
        Status status = Status.SUCCESS;
        String desc = "";

        String username = user.getUsername();
        String sessionId;
        if (session) {
            sessionId = RandomUtil.genSessionId();
            cacheRepo.set(Const.Cache.SESSION_KEY.replace("<username>", username), sessionId, Const.Cache.SESSION_TIMEOUT);
        } else {
            sessionId = "";
        }

        //boolean isFromVietnam = ipChecking.isFromVietnam(ip);

        MessageLogin mLogin = new MessageLogin(sessionId, username);
        mLogin.setStatus(status.getValue());
        mLogin.setDesc(desc);
        mLogin.setUdid(user.getUdid());
        mLogin.setIp(ip);
        mLogin.setUsernameLink(user.getUsernameLink());

        String accessToken = "";
        if (MYG && (userType == UserType.NORMAL || userType == UserType.LINK)) {
            try {
                if (userType == UserType.LINK) {
                    String key = Const.CACHE_MYG_ACCESS_TOKEN_KEY.replace("<username>", user.getUsernameLink());
                    accessToken = cacheRepo.get(key);
                    String key2 = Const.CACHE_MYG_ACCESS_TOKEN_KEY.replace("<username>", username);
                    cacheRepo.set(key2, accessToken, Const.CACHE_MYG_TIMEOUT);
                    log.info("loginOk() ▶ SET " + key2 + " = " + accessToken);
                } else {
                    String key = Const.CACHE_MYG_ACCESS_TOKEN_KEY.replace("<username>", username);
                    accessToken = cacheRepo.get(key);
                }

                Result profile = mygApi.getProfile(accessToken);
                if (profile.getStatus() == Status.SUCCESS) {
                    String str = profile.getMessage();
                    String[] arr = str.split("\\|", -1);
                    String mobile = arr[0];
                    String email = arr[1];
                    mLogin.setMobile(mobile);
                    mLogin.setEmail(email);
                }
            } catch (Exception e) {
                log.error("EXCEPTION ▶ ", e);
            }
        } else {
            mLogin.setMobile(user.getMobile());
            mLogin.setEmail(user.getEmail());
            mLogin.setEmailActivated(user.getEmailActivated());
            mLogin.setEmailInGame(user.getEmailInGame());
            mLogin.setEmailInGameActivated(user.getEmailInGameActivated());
        }

        /*
        if ("test".equals(clientCP)) { // Mistake: build production with cp='test'
            clientCP = "0test";
        }
        */
        //String cp = clientCP; // user's cp -> client's cp
        String cp = user.getCp();
        String subcp = user.getSubcp();
        String s;
        boolean isSubmitting = (Integer.parseInt(configDao.select("payment_enabled", clientCP, os, version)) == 0);

        if (isSubmitting) {
            s = configDao.select("server_list", "submitting"); // cp=submitting
        } else {
            if ("test77".equals(cp)) {
                s = configDao.select("server_list", "grepgame");
            } else {
                s = configDao.select("server_list", cp, os, version, false); // no UNION
                if (Util.isEmpty(s)) {
                    s = configDao.select("server_list", cp);
                }
            }
        }

        Config.Server[] servers = mapper.readValue(s, Config.Server[].class);
        String serverIds = user.getServerIds();
        int newCount = 0;
        int selectedCount = 0;
        if (!Util.isEmpty(serverIds)) {
            int lastServerId = Util.getLastServerId(serverIds);
            boolean useProxy = (Integer.parseInt(configDao.select("proxy")) == 1);
            boolean foreign = (user.getForeign() == 1);
            for (Config.Server server : servers) {
                if (server.getId() == lastServerId) {
                    server.setSelected(true);
                    server.setRecentLogin(true);
                    selectedCount++;
                    if (server.isNew()) newCount++;
                }
                //server.setRecentLogin(serverIds.contains(String.valueOf(server.getId()) + ","));

                /*
                if (!isSubmitting && !isFromVietnam) {
                    server.setAddress(server.getAddress().replace("sv.", "sv-foreign."));
                    log.info("Username: " + username + " - IP: " + ip + " - New address: " + server.getAddress());
                }
                */

                /*
                if (useProxy && foreign) {
                    server.setAddress(server.getAddress().replace("sv.", "sv-foreign."));
                    log.info("Username: " + username + " - New address: " + server.getAddress());
                }
                */
            }
        } else { // didn't login to any server yet
            for (Config.Server server : servers) {
                if (server.isNew()) {
                    server.setSelected(true);
                    selectedCount++;
                    if (server.isNew()) newCount++;
                }
            }
            /*
            // mix servers
            Util.shuffleArray(servers);
            int pos = 0;
            for (int i = 0; i < servers.length; i++) {
                if (servers[i].isNew()) {
                    Util.swap(servers, i, pos++);
                }
            }
            */
        }

        /*
        List<Integer> eventServerIds = eventDao.selectServerIds(cp);
        if (eventServerIds.size() > 0) {
            for (Config.Server server : servers) {
                if (eventServerIds.contains(server.getId())) {
                    server.setHasEvent(true);
                }
            }
        }
        */

        List<User1> user1s = userDao.selectUser1s(user.getId());
        if (user1s != null) {
            for (Config.Server server : servers) {
                for (User1 user1 : user1s) {
                    if (user1.getUsername().startsWith(server.getId() + "_")) {
                        server.setAvatar(user1.getAvatar());
                        server.setScreenName(user1.getName());
                        server.setLevel(user1.getLevel());
                        break;
                    }
                }
            }
        }

        List<Integer> usedServerIdList = Util.parseServerIds(serverIds);
        int selectedNew = (newCount > 1 && selectedCount != 1) ? RandomUtil.randomInt(1, newCount) : -1;
        List<Config.Server> serverList = new ArrayList<>();
        int currentNewCount = 0;
        for (int i = 0; i < servers.length; i++) {
            Config.Server server = servers[i];
            if (selectedNew > -1 && server.isNew()) {
                currentNewCount++;
                server.setSelected(currentNewCount == selectedNew);
            }
            int sId = server.getId();
            if (Util.isMergedServer(sId) && !usedServerIdList.contains(sId)) {
                // no add()
            } else {
                serverList.add(server);
            }
        }
        servers = serverList.toArray(new Config.Server[0]);

        mLogin.setServers(servers);

        /*
        if (!isSubmitting) {
            log.info("os=" + os + "; ip=" + ip + "; operator=" + operator);
            if (Util.isAndroid(os) && (!isFromVietnam || !Util.isVnOperator(operator))) {
                log.info("topUrls=null");
                mLogin.setTopUrls(null);
            } else {
                Config.TopupUrl[] topupUrls = mapper.readValue(configDao.select("topup_urls", clientCP, os), Config.TopupUrl[].class);
                for (Config.TopupUrl e : topupUrls) {
                    e.setUrl(e.getUrl()
                            .replace("<username>", username)
                            .replace("<sessionId>", sessionId)
                            .replace("<accessToken>", accessToken)
                    );
                }
                mLogin.setTopUrls(topupUrls);
            }
        }
        */

        // APIs for events
        final Config.EventApi eventApiConfig = Cache.eventApi(cp);
        String root = RandomUtil.chooseOne(eventApiConfig.getRoots());
        mLogin.setApiEventRoot(root);
        mLogin.setApiEventListUrl(root + eventApiConfig.getEventListingUrl());
        log.info("username: {}; cp: {}; apiEventRoot: {}", username, cp, root);

        checkVersion(mLogin, version, os, clientCP, subcp, isSubmitting);
        //log.info(String.valueOf(mLogin));
        mLogin.setNotice(configDao.select("notice"));
        mLogin.setNotices(configDao.select("notices"));
        return mLogin;
    }

    private Message checkMIP(String cp, String os) {
        if (Integer.parseInt(configDao.select("maintenance_in_progress", cp, os)) == 1) {
            String message = configDao.select("mip_message");
            String[] arr = message.split("₿");
            String desc = arr[0];
            if (arr.length < 3) {
                return Message.build(log, Status.MIP, desc);
            } else {
                String endAt = (arr[1]).trim();
                String link = arr[2].trim();
                return Message.build(log, Status.MIP, desc, endAt, link);
            }
        }
        return null;
    }

    private Message checkBlockUser(UserType userType, String str) {
        if (!Util.isEmpty(str)) {
            String username;
            if (userType == UserType.FACEBOOK) {
                username = Util.usernameFb(str);
            } else if (userType == UserType.INSTANT) {
                UserUdid uu = userUdidDao.select(str);
                if (uu != null) {
                    username = Util.usernameDtq(uu.getId());
                } else {
                    return null;
                }
            } else {
                username = str;
            }

            User user = userDao.selectUser(username);
            if (user != null) {
                int userId = user.getId();
                UserDetails userDetails = userDetailsDao.selectUserDetailsBlock(userId);
                if (userDetails != null) {
                    Date blockUntil = userDetails.getBlockUntil();
                    if (blockUntil != null) {
                        if (TimeUtil.isNowBefore(blockUntil)) {
                            String desc = Lang.get("lock.account.time.reason", userId, username, blockUntil, userDetails.getBlockReason());
                            return Message.build(log, Status.BLOCK, desc);
                        }
                    }
                }
            }
        }
        return null;
    }

    private Message checkBlockGeneric(String str, int type) {
        if (!Util.isEmpty(str) && type > 0) {
            BlockGeneric blockGeneric = blockGenericDao.selectBlockGeneric(str, type);
            if (blockGeneric != null) {
                Date blockUntil = blockGeneric.getBlockUntil();
                if (blockUntil != null) {
                    if (TimeUtil.isNowBefore(blockUntil)) {
                        String desc = null;
                        switch (type) {
                            case 1:
                                desc = Lang.get("lock.ip.time.reason", str, blockUntil, blockGeneric.getBlockReason());
                                break;
                            case 2:
                                desc = Lang.get("lock.time.reason", blockUntil, blockGeneric.getBlockReason());
                                break;
                        }
                        return Message.build(log, Status.BLOCK, desc);
                    }
                }
            }
        }
        return null;
    }

    private Message checkNofUdids(String udid) {
        int nofUdids = userDao.nofLastUdids(udid);
        if (nofUdids >= 5) {
            return Message.build(log, Status.TOO_MANY, "Only 5 users can be registered on 1 device.");
        }
        return null;
    }

    private Message checkRequestThreshold(String ip) {
        if (ip == null) {
            return null;
        }
        RateLimiter limit = new RateLimiter();
        limit.setPool(jedisPool);
        long timeToWait = limit.timeToWait("Register+Login:" + ip);
        if (timeToWait > 0) {
            log.warn("IP:" + ip + " - TTW:" + timeToWait);
            return Message.build(log, Status.TOO_MANY, Lang.get("request.too.fast"));
        }
        return null;
    }

    private Message checkCCU(User user) {
        int ccuLimit = Cache.ccuLimit();
        if (ccuLimit > 0) {
            if (user != null) {
                long daysOld = TimeUtil.daysOld(user.getCreatedOn());
                if (daysOld >= 15) {
                    String totalCCU = cacheRepo.get(Const.CACHE_TOTAL_CCU_KEY);
                    log.info("CCU: " + totalCCU);
                    if (!Util.isEmpty(totalCCU)) {
                        if (Integer.parseInt(totalCCU) > ccuLimit && !logNapKoinDao.hasFirstTopup(user.getId())) {
                            log.warn("⚠ CCU too high: " + totalCCU);
                            return Message.build(log, Status.BLOCK, Lang.get("ccu.too.high"));
                        }
                    }
                }
            }
        }
        return null;
    }

    private Message precheck(String cp, String os, String ip, String udid, UserType userType, String str) {
        if (str != null && noPrecheckUsers.contains(str)) return null;
        Message message = checkMIP(cp, os);
        if (message == null) {
            message = checkBlockUser(userType, str);
            if (message == null) {
                message = checkBlockGeneric(ip, 1);
                if (message == null) {
                    message = checkBlockGeneric(udid, 2);
                    if (message == null) {
                        if (userType == UserType.NORMAL && str == null) { // register only
                            message = checkNofUdids(udid);
                        }
                        if (message == null) {
                            message = checkRequestThreshold(ip);
                        }
                    }
                }
            }
        }
        return message;
    }
}
