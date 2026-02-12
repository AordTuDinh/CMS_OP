package net.k2.dao;

import net.k2.dao.model.ZingXu;

public interface ZingXuDao {

    ZingXu selectZingXu(String billNo);

    boolean insert(ZingXu o);

    boolean insert(String username, String cp, int serverId, String responseBody, int zingXu, boolean success, String billNo);

}
