package net.k2.dao;

import net.k2.dao.model.Scoin;

public interface ScoinDao {

    Scoin selectScoin(String orderId);

    boolean insert(Scoin o);

    boolean insert(String username, String cp, int serverId, String responseBody, int scoin, boolean success, String orderId);

}
