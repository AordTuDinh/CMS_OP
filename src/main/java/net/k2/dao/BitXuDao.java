package net.k2.dao;

import net.k2.dao.model.BitXu;

public interface BitXuDao {

    boolean insert(BitXu o);

    boolean insert(String username, String cp, int serverId, String responseBody, int bitXu, boolean success);

}
