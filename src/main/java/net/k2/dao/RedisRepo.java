package net.k2.dao;

import net.k2.dao.model.UserMail;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface RedisRepo extends CacheRepo {

    List<String> multiGet(Collection<String> ks);

    void multiSet(Map<String, String> kvs);

    void publish(String channel, String msg);

    Long sAdd(String key, String e);

    int getScore(int eventId, int userId);

    void storeNewUserId(int serverId, int userId);

    void storeLoginUserId(int serverId, int userId);

    void rightPushEventQueue(String json);

    String hGet(String key, String hashKey);

    void hSet(String key, String hashKey, String hashVal, int second);

    boolean setIsMember(String key, String member);

    boolean setStringIsMember(String key, String member);

    boolean setAdd(String key, String member, int day);

    String setStringPop(String key);

    boolean setStringAdd(String key, String member, int hour);

    boolean queueMail(UserMail o);
}
