package net.k2;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.SpringApplicationConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import redis.clients.jedis.JedisPool;

@RunWith(SpringJUnit4ClassRunner.class)
@SpringApplicationConfiguration(classes = App.class)
public class RateLimiterTest {

    @Autowired
    private JedisPool jedisPool;

    @Test
    public void testLimit() throws InterruptedException {
        RateLimiter limit = new RateLimiter();
        limit.setPool(jedisPool);
        System.out.println(limit);
        for (int i = 0; i < 200; i++) {
            if (i % 10 == 0) {
                Thread.sleep(3000);
            }
            long timeToWait = limit.timeToWait("registera");
            System.out.println(timeToWait);
            Thread.sleep(1000);
        }
    }
}
