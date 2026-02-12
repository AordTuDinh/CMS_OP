package net.k2.dataprocessing;

import lombok.extern.slf4j.Slf4j;
import net.k2.Const;
import net.k2.TimeUtil;
import net.k2.Util;
import net.k2.dao.LogForRetentionRateDao;
import net.k2.dao.RedisRepo;
import net.k2.dao.UserDao;
import net.k2.dao.model.LogForRetentionRate;
import net.k2.dao.model.LogForRetentionRateUdid;
import net.k2.dao.model.User;
import net.k2.dao.model.User1;
import net.k2.service.CommonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.Objects;

@Slf4j
@Component
public class SchedulingDataProcessor {

    private static final int FIXED_RATE = 10;
    private static final int WAIT_TIME = 2000;

    private final RedisRepo redisRepo;
    private final UserDao userDao;
    private final CommonService commonService;
    private final LogForRetentionRateDao logForRetentionRateDao;

    @Autowired
    public SchedulingDataProcessor(RedisRepo redisRepo,
                                   UserDao userDao,
                                   CommonService commonService,
                                   LogForRetentionRateDao logForRetentionRateDao) {
        this.redisRepo = redisRepo;
        this.userDao = userDao;
        this.commonService = commonService;
        this.logForRetentionRateDao = logForRetentionRateDao;
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule0() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule1() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule2() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule3() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule4() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule5() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule6() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule7() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule8() {
        afterLogin();
    }

    @Scheduled(fixedRate = FIXED_RATE)
    public void schedule9() {
        afterLogin();
    }


    private void afterLogin() {
        try {
            String userId = redisRepo.setStringPop(Const.LOGIN_QUEUE_KEY);
            if (userId != null) {
                boolean checkHourThreshold = !(userId.charAt(0) == ' ');
                if (checkHourThreshold) {
                    int hourThreshold = (LocalDateTime.now().getHour() / 2) * 2;
                    String key = String.format("%s:%s:%s", Const.LOGIN_QUEUE_KEY, TimeUtil.today2(), hourThreshold);
                    if (redisRepo.setStringAdd(key, userId, 2)) {
                        afterLogin(Integer.parseInt(userId));
                    }
                } else { // no threshold
                    afterLogin(Integer.parseInt(userId.trim()));
                }
            } else {
                Thread.sleep(WAIT_TIME);
            }
        } catch (Exception e) {
            try {
                log.error(Const.EXC_PREFIX, e);
                Thread.sleep(WAIT_TIME);
            } catch (InterruptedException ignored) {
            }
        }
    }

    private void afterLogin(int userId) {
        long startTime = System.currentTimeMillis();
        User1 user1 = userDao.selectUser1(userId);
        int serverId = user1.getServer();

        // Update recent serverIds
        User user = userDao.selectUser(user1.getMainId());
        if (user != null) {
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

        boolean result1 = commonService.receiveMonCard(user1);
        boolean result2 = commonService.receiveDailyMiniEventReward(user1);
        boolean newMail = result1 || result2;

        commonService.loginToday(user1);

        // Log for Retention Rate by User
        /*
        // - Redis method -
        Date created = user1.getDateCreated();
        if (Util.isToday(created)) {
            redisRepo.storeNewUserId(serverId, userId);
        } else if (Util.daysOld(created) <= 30) {
            redisRepo.storeLoginUserId(serverId, userId);
        }
        */
        // - Database method -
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
        String udid = Objects.requireNonNull(user).getUdid();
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
        log.info("{} ⏺ afterLogin({}): newMail={} ⏺ Time: {}", Thread.currentThread(), userId, newMail, System.currentTimeMillis() - startTime);
    }
}
