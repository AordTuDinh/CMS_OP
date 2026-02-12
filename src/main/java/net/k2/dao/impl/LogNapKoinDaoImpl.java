package net.k2.dao.impl;

import net.k2.TopupType;
import net.k2.dao.LogNapKoinDao;
import net.k2.dao.UserDao;
import net.k2.dao.model.LogNapKoin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

import java.util.Date;

@Repository
public class LogNapKoinDaoImpl implements LogNapKoinDao {

    private final RowMapper<LogNapKoin> mapper = new BeanPropertyRowMapper<>(LogNapKoin.class);
    private final JdbcTemplate jt;
    private final UserDao userDao;

    @Autowired
    public LogNapKoinDaoImpl(JdbcTemplate jt,
                             UserDao userDao) {
        this.jt = jt;
        this.userDao = userDao;
    }

    @Override
    public boolean insert(LogNapKoin o) {
        userDao.setTopup(o.getUserId());
        boolean first = !hasFirstTopup(o.getUsername(), o.getServerId());
        final String sql = "INSERT INTO log_nap_koin " +
                "(type, money, username, koin_init, koin, old_koin, new_koin, cp, server_id, os, device, last_login_ip, udid, first, main_user_id, user_id) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getType(),
                o.getMoney(),
                o.getUsername(),
                o.getKoinInit(),
                o.getKoin(),
                o.getOldKoin(),
                o.getNewKoin(),
                o.getCp(),
                o.getServerId(),
                o.getOs(),
                o.getDevice(),
                o.getLastLoginIp(),
                o.getUdid(),
                first,
                o.getMainUserId(),
                o.getUserId());
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(TopupType type, int money, String username, int koinInit, int koin, int currentKoin, int newKoin, String cp, int serverId, String os, String device, String lastLoginIp, String udid, int mainUserId, int userId) {
        LogNapKoin o = new LogNapKoin();
        o.setType(type.getValue());
        o.setMoney(money);
        o.setUsername(username);
        o.setKoinInit(koinInit);
        o.setKoin(koin);
        o.setOldKoin(currentKoin);
        o.setNewKoin(newKoin);
        o.setCp(cp);
        o.setServerId(serverId);
        o.setOs(os);
        o.setDevice(device);
        o.setLastLoginIp(lastLoginIp);
        o.setUdid(udid);
        o.setMainUserId(mainUserId);
        o.setUserId(userId);
        return insert(o);
    }

    @Override
    public boolean hasType(String username, int[] types, int serverId) {
        String inTypes = StringUtils.arrayToCommaDelimitedString(ObjectUtils.toObjectArray(types));
        final String sql = "SELECT 1 FROM log_nap_koin WHERE type IN (" + inTypes + ") AND username=? AND server_id=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public boolean hasFirstTopup(int mainUserId) {
        final String sql = "SELECT 1 FROM log_nap_koin WHERE main_user_id=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, mainUserId) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public boolean hasFirstTopup(String username, int serverId) {
        final String sql = "SELECT 1 FROM log_nap_koin WHERE username=? AND server_id=? AND type<? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId, 100) > 0; // type is below 100
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public boolean hasFirstGoldTopup(String username, int serverId) {
        final String sql = "SELECT 1 FROM log_nap_koin WHERE username=? AND server_id=? AND type IN (?, ?) LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId, TopupType.GOSU_GOLD.getValue(), TopupType.IAP_GOLD.getValue()) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public boolean hasFirstTopup(String username, int serverId, Date fromTime, Date toTime) {
        final String sql = "SELECT 1 FROM log_nap_koin WHERE username=? AND server_id=? AND type<? AND created_on BETWEEN ? AND ? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId, 100, fromTime, toTime) > 0; // type is below 100
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public int sumKoin(String username, int serverId) {
        final String sql = "SELECT SUM(koin) FROM log_nap_koin WHERE username=? AND server_id=?";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public int sumKoinInit(String username, int serverId) {
        final String sql = "SELECT SUM(koin_init) FROM log_nap_koin WHERE username=? AND server_id=?";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public LogNapKoin selectFirstTopup(int userId) {
        final String sql = "SELECT * FROM log_nap_koin WHERE user_id=? LIMIT 1";
        try {
            return jt.queryForObject(sql, mapper, userId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }
}
