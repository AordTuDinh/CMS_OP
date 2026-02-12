package net.k2.dao;

import net.k2.dao.model.Card;

public interface CardDao {

    Card selectCard(String serial, String issuer);

    boolean insert(Card o);

    int insertAndReturnId(Card o);

    int insertAndReturnId(String issuer, String cardcode, String serial, String username, String cp, int serverId, String provider, String responseBody, int cardvalue, boolean success);

    int nofTopups(String username, int serverId, String issuer);

    int nofTopups(String username, int serverId, String issuer, String fromTime, String toTime);

}
