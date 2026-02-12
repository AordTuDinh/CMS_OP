package net.k2.config;

import net.spy.memcached.AddrUtil;
import net.spy.memcached.MemcachedClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Configuration
public class SpymemConfig {

    @Value("${memcached.servers}")
    private String servers;

    @Bean
    public MemcachedClient memcachedClient() {
        MemcachedClient memcachedClient = null;
        try {
            memcachedClient = new MemcachedClient(AddrUtil.getAddresses(servers));
        } catch (IOException e) {
            e.printStackTrace();
        }
        return memcachedClient;
    }
}
