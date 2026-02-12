package net.k2.dao;

import net.k2.dao.model.User;
import net.k2.dao.model.User1;
import net.k2.dao.model.UserKoin;

import java.util.Date;
import java.util.List;
import java.util.Map;

public interface UserDao {

    User selectUser(int id);

    User selectUser(String username);

    User selectByEmail(String email);

    User selectInstantUser(String udid);

    List<User> selectUsers(int[] ids);

    List<User> selectUsers(String[] usernames);

    boolean insertUser(User user);

    boolean updateHpass(User user);

    boolean updateHpassLink(User user);

    boolean updateProfile(User user);

    int count();

    void updateLastLogin(User user);

    void addKoin(UserKoin o);

    int getCurrentKoin(UserKoin o);

    int getCurrentKoinVip(UserKoin o);

    void updateServerIds(User user);

    boolean updateLinkAccount(User user);

    List<Map<String, Object>> selectScreenNames(String username, List<Integer> serverIds);

    int unifyServerId(String username, int serverId);

    User1 selectUser1(int id);

    User1 selectUser1(int mainUserId, int serverId);

    List<User1> selectUser1s(int mainUserId);

    Date getPreviousLoginDay(int userId);

    void setTopup(int userId);

    int nofLastUdids(String udid);

    boolean hasLastUdid(int id, String udid);
}
