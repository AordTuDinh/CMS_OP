package net.k2.dao;

import net.k2.dao.model.Iap;

public interface IapDao {

    Iap selectIap(String transId);

    boolean insert(Iap o);

    int insertAndReturnId(Iap o);

    int insertAndReturnId(String transId, int money, String username, String cp, int serverId, String response, int os, boolean sandbox);

}
