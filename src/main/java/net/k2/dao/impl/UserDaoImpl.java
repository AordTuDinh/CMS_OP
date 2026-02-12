package net.k2.dao.impl;

import lombok.extern.slf4j.Slf4j;
import net.k2.Const;
import net.k2.Util;
import net.k2.dao.UserDao;
import net.k2.dao.model.User;
import net.k2.dao.model.User1;
import net.k2.dao.model.UserKoin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.util.*;

@Slf4j
@Repository
public class UserDaoImpl implements UserDao {

    private final RowMapper<User> userMapper = new BeanPropertyRowMapper<>(User.class);
    private final RowMapper<User1> user1Mapper = new BeanPropertyRowMapper<>(User1.class);
    private final JdbcTemplate jt;

    @Autowired
    public UserDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    private String serverId2TableUser(int serverId) {
        return "dson.user"; // 1 DB only
        //return "dson" + ((serverId == 0 || serverId == 1) ? "" : serverId) + ".user";
    }

    @Override
    public User selectUser(int id) {
        final String sql = "SELECT * FROM user WHERE id=?";
        try {
            return jt.queryForObject(sql, userMapper, id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public User selectUser(String username) {
        final String sql = "SELECT * FROM user WHERE username=? OR username_link=?";
        try {
            return jt.queryForObject(sql, userMapper, username, username);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public User selectByEmail(String email) {
        final String sql = "SELECT * FROM user WHERE email=? OR email_in_game=? LIMIT 1";
        try {
            return jt.queryForObject(sql, userMapper, email, email);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public User selectInstantUser(String udid) {
        final String sql = "SELECT * FROM user WHERE udid=? AND username LIKE 'dtq_%' LIMIT 1";
        try {
            return jt.queryForObject(sql, userMapper, udid);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public List<User> selectUsers(int[] ids) {
        String inIds = StringUtils.arrayToCommaDelimitedString(ObjectUtils.toObjectArray(ids));
        final String sql = "SELECT * FROM user WHERE id IN (" + inIds + ")";
        try {
            return jt.query(sql, userMapper, inIds);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public List<User> selectUsers(String[] usernames) {
        NamedParameterJdbcTemplate npjt = new NamedParameterJdbcTemplate(jt);
        final String sql = "SELECT * FROM user WHERE username IN (:usernames) ORDER BY id";
        try {
            return npjt.query(sql, Collections.singletonMap("usernames", Arrays.asList(usernames)), userMapper);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insertUser(User user) {
        String sql = "INSERT INTO user " +
                "(username, hpass, cp, os, os_version, device, udid, version, mobile, email, subcp, info, reg_ip, first_udid, country) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int affectedRows;
        try {
            affectedRows = jt.update(sql,
                    user.getUsername(),
                    user.getHpass(),
                    user.getCp(),
                    user.getOs(),
                    user.getOsVersion(),
                    user.getDevice(),
                    user.getUdid(),
                    user.getVersion(),
                    user.getMobile(),
                    user.getEmail(),
                    user.getSubcp(),
                    user.getInfo(),
                    user.getRegIp(),
                    user.isFirstUdid(),
                    user.getCountry());
            sql = "UPDATE user SET name=CONCAT('ninja #', id) WHERE username=?";
            jt.update(sql, user.getUsername());
        } catch (Exception e) {
            return false;
        }
        return (affectedRows == 1);
    }

    @Override
    public boolean updateHpass(User user) {
        final String sql = "UPDATE user SET hpass=? WHERE username=?";
        int affectedRows = jt.update(sql, user.getHpass(), user.getUsername());
        return (affectedRows == 1);
    }

    @Override
    public boolean updateHpassLink(User user) {
        final String sql = "UPDATE user SET hpass_link=? WHERE username_link=?";
        int affectedRows = jt.update(sql, user.getHpassLink(), user.getUsernameLink());
        return (affectedRows == 1);
    }

    @Override
    public boolean updateProfile(User user) {
        final String sql = "UPDATE user SET mobile=?, email=? WHERE username=? OR username_link=?";
        int affectedRows = jt.update(sql, user.getMobile(), user.getEmail(), user.getUsername(), user.getUsername());
        return (affectedRows == 1);
    }

    @Override
    public int count() {
        final String sql = "SELECT COUNT(*) FROM user";
        return jt.queryForObject(sql, Integer.class);
    }

    @Override
    public void updateLastLogin(User user) {
        final String sql = "UPDATE user " +
                "SET last_login=?, login_times=login_times+1, last_login_ip=?, os=?, os_version=?, device=?, version=?, operator=?, udid=?, last_udid=?, first_udid=?, country=? " +
                "WHERE username=?";
        jt.update(sql,
                new Date(),
                user.getLastLoginIp(),
                user.getOs(),
                user.getOsVersion(),
                user.getDevice(),
                user.getVersion(),
                user.getOperator(),
                user.getUdid(),
                user.getLastUdid(),
                user.isFirstUdid(),
                user.getCountry(),
                // where
                user.getUsername()
        );
    }

    @Override
    public void addKoin(UserKoin o) {
        String table = serverId2TableUser(o.getServerId());
        int vip = o.getVip();
        if (vip > 0) { // if field 'vip' is set
            final String sql = "UPDATE " + table + " SET gem=gem+?, vip_exp=vip_exp+?, vip=? WHERE username=?";
            jt.update(sql, o.getKoin(), o.getKoinInit(), vip, Util.serverId_Username(o.getUsername(), o.getServerId()));
        } else {
            final String sql = "UPDATE " + table + " SET gem=gem+?, vip_exp=vip_exp+? WHERE username=?";
            jt.update(sql, o.getKoin(), o.getKoinInit(), Util.serverId_Username(o.getUsername(), o.getServerId()));
        }
    }

    @Override
    public int getCurrentKoin(UserKoin o) {
        String table = serverId2TableUser(o.getServerId());
        final String sql = "SELECT gem FROM " + table + " WHERE username=?";
        try {
            return jt.queryForObject(sql, Integer.class, Util.serverId_Username(o.getUsername(), o.getServerId()));
        } catch (EmptyResultDataAccessException e) {
            return 0;
        }
    }

    @Override
    public int getCurrentKoinVip(UserKoin o) {
        String table = serverId2TableUser(o.getServerId());
        final String sql = "SELECT vip_exp FROM " + table + " WHERE username=?";
        try {
            return jt.queryForObject(sql, Integer.class, Util.serverId_Username(o.getUsername(), o.getServerId()));
        } catch (EmptyResultDataAccessException e) {
            return 0;
        }
    }

    @Override
    public void updateServerIds(User user) {
        final String sql = "UPDATE user SET server_ids=? WHERE username=?";
        jt.update(sql, user.getServerIds(), user.getUsername());
    }

    @Override
    public boolean updateLinkAccount(User user) {
        final String sql = "UPDATE user SET username_link=?, hpass_link=?, mobile=? WHERE username=?";
        int affectedRows = jt.update(sql, user.getUsernameLink(), user.getHpassLink(), user.getMobile(), user.getUsername());
        return (affectedRows == 1);
    }

    @Override
    public List<Map<String, Object>> selectScreenNames(String username, List<Integer> serverIds) {
        NamedParameterJdbcTemplate npjt = new NamedParameterJdbcTemplate(jt);
        int noServers = serverIds.size();
        if (noServers > 0) {
            String table;
            StringBuilder sql = new StringBuilder();
            Map<String, String> params = new HashMap<>();
            for (int i = 0; i < noServers; i++) {
                int serverId = serverIds.get(i);
                table = serverId2TableUser(serverId);
                String paramName = String.format("username_%d", serverId);
                sql.append(String.format("SELECT %d AS server_id, name AS screen_name FROM %s WHERE username=:%s", serverId, table, paramName));
                params.put(paramName, Util.serverId_Username(username, serverId));
                if (i < noServers - 1) {
                    sql.append(" UNION ALL ");
                }
            }

            try {
                return npjt.queryForList(sql.toString(), params);
            } catch (EmptyResultDataAccessException e) {
                return null;
            }
        }
        return null;
    }

    @Cacheable("user")
    @Override
    public int unifyServerId(String username, int serverId) {
        if (Util.isMergedServer(serverId)) {
            final String sql = "SELECT id FROM dson.user WHERE username=?";
            try {
                if (jt.queryForObject(sql, Integer.class, Util.serverId_Username(username, serverId)) > 0) {
                    return serverId;
                }
            } catch (EmptyResultDataAccessException e) {
                return Const.mergedServerMap.get(serverId);
            }
        }
        return serverId;
    }


    @Override
    public User1 selectUser1(int id) {
        final String sql = "SELECT * FROM dson.user WHERE id=?";
        try {
            return jt.queryForObject(sql, user1Mapper, id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public User1 selectUser1(int mainUserId, int serverId) {
        final String sql = "SELECT * FROM dson.user WHERE main_id=? AND username LIKE ?";
        try {
            return jt.queryForObject(sql, user1Mapper, mainUserId, serverId + "\\_%");
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public List<User1> selectUser1s(int mainUserId) {
        final String sql = "SELECT * FROM dson.user WHERE main_id=?";
        try {
            return jt.query(sql, user1Mapper, mainUserId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public Date getPreviousLoginDay(int userId) {
        // get the 2nd record
        final String sql = "SELECT date_created FROM user_login_history WHERE user_id=? ORDER BY date_created DESC LIMIT 1, 1";
        try {
            return jt.queryForObject(sql, Date.class, userId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public void setTopup(int userId) {
        final String sql = "UPDATE dson.user SET topup=1 WHERE id=?";
        jt.update(sql, userId);
    }

    @Override
    public int nofLastUdids(String udid) {
        final String sql = "SELECT COUNT(*) FROM user WHERE last_udid IS NOT NULL AND last_udid=?";
        try {
            return jt.queryForObject(sql, Integer.class, udid);
        } catch (EmptyResultDataAccessException e) {
            return 0;
        }
    }

    @Override
    public boolean hasLastUdid(int id, String udid) {
        final String sql = "SELECT 1 FROM user WHERE id=? AND last_udid=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, id, udid) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }
}
