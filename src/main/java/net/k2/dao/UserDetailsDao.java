package net.k2.dao;

import net.k2.dao.model.UserDetails;

public interface UserDetailsDao {

    UserDetails selectUserDetailsBlock(int userId);

}
