package net.k2.dao;

import net.k2.dao.model.Ibanking;

public interface IbankingDao {

    Ibanking selectIbanking(String transId);

    boolean insert(Ibanking o);

    boolean insert(String transId, String type, int money, String username, String cp, int serverId, String provider);

    boolean updateOnSuccess(Ibanking o);

}
