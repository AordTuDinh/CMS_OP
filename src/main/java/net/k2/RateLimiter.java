package net.k2;

import lombok.Data;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.Transaction;
import redis.clients.jedis.exceptions.JedisException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class RateLimiter {

    private JedisPool pool;
    private final String namespace = "RateLimiter:";
    private int interval = 10;      // seconds
    private int max = 1000;         // max request
    private long minDiff = 300;     // khoảng thời gian tối thiểu giữa mỗi lần request (mili giây)

    public long timeToWait(String id) {
        long interval = this.interval * 1000; // second -> milisecond

        long now = System.currentTimeMillis(); // milisecond
        String key = namespace + id;
        long clearBefore = now - interval;

        Jedis jedis = null;
        try {
            jedis = pool.getResource();
            Transaction trans = jedis.multi();
            // [++++++++++++++++++++++++] // current set
            trans.zremrangeByScore(key, 0, clearBefore);
            // [XXXXXXXXXXXXXXXXXX++++++] // remove old elements
            trans.zrange(key, 0, -1);
            // [                  ++++++] // current set
            trans.zadd(key, now, String.valueOf(now));
            // [                  ++++++*] // add 1
            trans.expire(key, this.interval);
            List<Object> transResults = trans.exec();

            LinkedHashSet<String> zRangeResults = (LinkedHashSet<String>) transResults.get(1);
            List<Long> userSet = zRangeResults.stream().map(Long::parseLong).collect(Collectors.toList());
            int size = userSet.size();
            // [                  +++++++] // size = 7

            boolean tooMany = (size >= max);

            long timeUntilNextInterval = 0;
            long timeSinceLastRequest = 0;

            boolean emptySet = true;
            if (size > 0) {
                emptySet = false;
                long oldest = userSet.get(0);
                long newest = userSet.get(size - 1);
                timeUntilNextInterval = oldest + interval - now;
                timeSinceLastRequest = now - newest;
            }

            long timeToWait = 0; // unit: milisecond
            if (tooMany) {
                timeToWait = timeUntilNextInterval;
            } else if (!emptySet && timeSinceLastRequest < minDiff) {
                long timeUntilNextMinDiff = minDiff - timeSinceLastRequest;
                timeToWait = Math.min(timeUntilNextInterval, timeUntilNextMinDiff);
            }

            return timeToWait;

        } catch (JedisException je) {
            if (jedis != null) {
                pool.returnBrokenResource(jedis);
                jedis = null;
            }
        } finally {
            if (jedis != null) {
                pool.returnResource(jedis);
            }
        }
        return 0;
    }
}
