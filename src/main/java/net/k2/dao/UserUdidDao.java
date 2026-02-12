package net.k2.dao;

import net.k2.dao.model.UserUdid;

public interface UserUdidDao {

    UserUdid select(String udid);

    int insertAndReturnId(String udid);

    boolean insert(String udid);

    void updateMygUsername(int id, String mygUsername);

    String selectMygUsername(int id);

    int selectId(String mygUsername);

    boolean exist(String udid);
}
