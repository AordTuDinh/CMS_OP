package net.k2.dao;

public interface CacheRepo {

    String get(String k);

    void set(String k, String v);

    void set(String k, String v, int second);

    void del(String k);
}
