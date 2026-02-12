package net.k2.component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import lombok.extern.slf4j.Slf4j;
import net.k2.Util;
import net.k2.controller.bean.Config;
import net.k2.dao.ConfigDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class Cache {

    private static final int EXPIRE = 5;
    private static final String LOG_PREFIX = "CACHE_REFRESH";

    private static ConfigDao configDao;
    private static ObjectMapper mapper;

    @Autowired
    public Cache(ConfigDao configDao, ObjectMapper mapper) {
        Cache.configDao = configDao;
        Cache.mapper = mapper;
    }

    private static final LoadingCache<String, Integer> CONFIG_INTEGER = CacheBuilder.newBuilder()
            .refreshAfterWrite(EXPIRE, TimeUnit.SECONDS)
            .build(new CacheLoader<String, Integer>() {
                @Override
                public Integer load(String k) {
                    String v = configDao.select0(k);
                    log.debug("{} k:{} v:{}", LOG_PREFIX, k, v);
                    return Util.isEmpty(v) ? 0 : Integer.parseInt(v);
                }
            });
    private static final LoadingCache<String, Config.EventApi> CONFIG_EVENT_API = CacheBuilder.newBuilder()
            .refreshAfterWrite(EXPIRE, TimeUnit.SECONDS)
            .build(new CacheLoader<String, Config.EventApi>() {
                @Override
                public Config.EventApi load(String cp) {
                    String k = "event_api";
                    String v = configDao.select0(k, cp, null, null, true);
                    log.debug("{} k:{} cp:{} v:{}", LOG_PREFIX, k, cp, v);
                    if (!Util.isEmpty(v)) {
                        try {
                            return mapper.readValue(v, Config.EventApi.class);
                        } catch (Exception e) {
                            log.error(e.getMessage());
                        }
                    }
                    return new Config.EventApi();
                }
            });
    private static final LoadingCache<String, Boolean> CONFIG_BOOLEAN = CacheBuilder.newBuilder()
            .refreshAfterWrite(EXPIRE, TimeUnit.SECONDS)
            .build(new CacheLoader<String, Boolean>() {
                @Override
                public Boolean load(String k) {
                    String v = configDao.select0(k);
                    log.debug("{} k:{} v:{}", LOG_PREFIX, k, v);
                    return "1".equals(v);
                }
            });


    public static int ccuLimit() {
        return Cache.CONFIG_INTEGER.getUnchecked("ccu_limit");
    }

    public static Config.EventApi eventApi(String cp) {
        return Cache.CONFIG_EVENT_API.getUnchecked(cp);
    }

    public static boolean mailQueueOn() {
        return Cache.CONFIG_BOOLEAN.getUnchecked("mail_queue_processor");
    }
}
