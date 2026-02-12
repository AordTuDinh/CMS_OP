package net.k2.dao.impl;

import net.k2.dao.MemRepo;
import net.spy.memcached.MemcachedClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class MemRepoImpl implements MemRepo {

    private final MemcachedClient mc;

    @Autowired
    public MemRepoImpl(MemcachedClient mc) {
        this.mc = mc;
    }

    @Override
    public String get(String k) {
        Object result = mc.get(k);
        return (result != null ? result.toString() : null);
    }

    @Override
    public void set(String k, String v) {
        mc.set(k, 0, v);
    }

    @Override
    public void set(String k, String v, int second) {
        mc.set(k, second, v);
    }

    @Override
    public void del(String k) {
        mc.delete(k);
    }
}
