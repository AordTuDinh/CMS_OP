package net.k2.dao;

import net.k2.dao.model.VipFirstTopup;

public interface VipFirstTopupDao {

    boolean insert(VipFirstTopup o);

    boolean insert(String username, int serverId, int sumKoinInit);

    boolean exist(String username, int serverId);

}
