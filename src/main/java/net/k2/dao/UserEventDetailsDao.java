package net.k2.dao;

import net.k2.dao.model.UserEventDetails;

public interface UserEventDetailsDao {

    UserEventDetails select1(int userId, int eventId);

    boolean insert(UserEventDetails o);

    boolean update(UserEventDetails o);

    boolean exist(int userId, int eventId);
}
