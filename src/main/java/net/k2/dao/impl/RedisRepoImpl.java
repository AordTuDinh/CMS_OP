package net.k2.dao.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import net.k2.Const;
import net.k2.TimeUtil;
import net.k2.dao.RedisRepo;
import net.k2.dao.model.UserMail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Repository
public class RedisRepoImpl implements RedisRepo {

    private final StringRedisTemplate stringRedis3;
    @Resource(name = "redisTemplate")
    private final RedisTemplate<String, String> redis3;
    @Resource(name = "redisTemplate1")
    private final RedisTemplate<String, String> redis1;
    @Resource(name = "redisTemplate2")
    private final RedisTemplate<String, String> redis2;

    private final ObjectMapper mapper;

    @Autowired
    public RedisRepoImpl(StringRedisTemplate stringRedis3,
                         RedisTemplate<String, String> redis3,
                         RedisTemplate<String, String> redis1,
                         RedisTemplate<String, String> redis2,
                         ObjectMapper mapper) {
        this.stringRedis3 = stringRedis3;
        this.redis3 = redis3;
        this.redis1 = redis1;
        this.redis2 = redis2;
        this.mapper = mapper;
    }

    @Override
    public String get(String k) {
        return stringRedis3.opsForValue().get(k);
    }

    @Override
    public void set(String k, String v) {
        stringRedis3.opsForValue().set(k, v);
    }

    @Override
    public void set(String k, String v, int second) {
        stringRedis3.opsForValue().set(k, v, second, TimeUnit.SECONDS);
    }

    @Override
    public void del(String k) {
        stringRedis3.delete(k);
    }

    @Override
    public List<String> multiGet(Collection<String> ks) {
        return stringRedis3.opsForValue().multiGet(ks);
    }

    @Override
    public void multiSet(Map<String, String> kvs) {
        stringRedis3.opsForValue().multiSet(kvs);
    }

    @Override
    public void publish(String channel, String msg) {
        redis1.convertAndSend(channel, msg);
    }

    @Override
    public Long sAdd(String key, String e) {
        return redis3.opsForSet().add(key, e);// number of elements that were added to the set (return 1: new, 0: old)
    }

    @Override
    public int getScore(int eventId, int userId) {
        String key = Const.Cache.EVENT_KEY.replace("<eventId>", String.valueOf(eventId));
        String value = String.valueOf(userId);
        Double score = redis1.opsForZSet().score(key, value);
        if (score != null) {
            return score.intValue();
        }
        return 0;
    }

    @Override
    public void storeNewUserId(int serverId, int userId) {
        String key = Const.CACHE_REGISTER_USER_IDS_KEY
                .replace("<date>", TimeUtil.today())
                .replace("<serverId>", String.valueOf(serverId));
        setForRetentionRate(key, userId);
    }

    @Override
    public void storeLoginUserId(int serverId, int userId) {
        String key = Const.CACHE_LOGIN_USER_IDS_KEY
                .replace("<date>", TimeUtil.today())
                .replace("<serverId>", String.valueOf(serverId));
        setForRetentionRate(key, userId);
    }

    private void setForRetentionRate(String key, int userId) {
        long nofElements = sAdd(key, String.valueOf(userId));
        if (nofElements > 0) redis3.expireAt(key, TimeUtil.datePlus31(new Date()));
    }

    @Override
    public void rightPushEventQueue(String json) {
        redis2.opsForList().rightPush(Const.Event.DATA_QUEUE_KEY, json);
    }

    @Override
    public String hGet(String key, String hashKey) {
        Object o = redis3.opsForHash().get(key, hashKey);
        return o == null ? null : String.valueOf(o);
    }

    @Override
    public void hSet(String key, String hashKey, String hashVal, int second) {
        redis3.opsForHash().put(key, hashKey, String.valueOf(hashVal));
        redis3.expire(key, second, TimeUnit.SECONDS);
    }

    @Override
    public boolean setIsMember(String key, String member) {
        Boolean isMember = redis3.opsForSet().isMember(key, member);
        return isMember != null && isMember;
    }

    @Override
    public boolean setStringIsMember(String key, String member) {
        Boolean isMember = stringRedis3.opsForSet().isMember(key, member);
        return isMember != null && isMember;
    }

    @Override
    public boolean setAdd(String key, String member, int day) {
        Long add = redis3.opsForSet().add(key, member);
        boolean result = add != null && add > 0;
        if (result) redis3.expire(key, day, TimeUnit.DAYS);
        return result;
    }

    @Override
    public String setStringPop(String key) {
        return stringRedis3.opsForSet().pop(key);
    }

    @Override
    public boolean setStringAdd(String key, String member, int hour) {
        Long add = stringRedis3.opsForSet().add(key, member);
        boolean result = add != null && add > 0;
        if (result) stringRedis3.expire(key, hour, TimeUnit.HOURS);
        return result;
    }

    @Override
    public boolean queueMail(UserMail o) {
        try {
            String json = mapper.writeValueAsString(o);
            log.info("⧫ MAIL_QUEUE: {}", json);
            redis2.opsForList().rightPush(Const.Event.MAIL_QUEUE_KEY, json);
            return true;
        } catch (Exception e) {
            log.error(Const.EXC_PREFIX + o, e);
            return false;
        }
    }
}
