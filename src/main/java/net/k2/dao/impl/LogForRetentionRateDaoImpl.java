package net.k2.dao.impl;

import net.k2.TimeUtil;
import net.k2.dao.LogForRetentionRateDao;
import net.k2.dao.model.LogForRetentionRate;
import net.k2.dao.model.LogForRetentionRateUdid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.Date;

@Repository
public class LogForRetentionRateDaoImpl implements LogForRetentionRateDao {

    private final RowMapper<LogForRetentionRate> mapper = new BeanPropertyRowMapper<>(LogForRetentionRate.class);
    private final RowMapper<LogForRetentionRateUdid> mapperUdid = new BeanPropertyRowMapper<>(LogForRetentionRateUdid.class);
    private final JdbcTemplate jt;

    @Autowired
    public LogForRetentionRateDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public LogForRetentionRate select(int userId) {
        final String sql = "SELECT * FROM dson.log_for_retention_rate WHERE user_id=?";
        try {
            return jt.queryForObject(sql, mapper, userId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public LogForRetentionRateUdid select(String udid) {
        final String sql = "SELECT * FROM dson.log_for_retention_rate_udid WHERE udid=?";
        try {
            return jt.queryForObject(sql, mapperUdid, udid);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public LogForRetentionRateUdid select(String udid, int serverId) {
        final String sql = "SELECT * FROM dson.log_for_retention_rate_udid_by_server WHERE udid=? AND server_id=?";
        try {
            return jt.queryForObject(sql, mapperUdid, udid, serverId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(int userId, int serverId) {
        final String sql = "INSERT IGNORE INTO dson.log_for_retention_rate " +
                "(user_id, server_id, created_on, updated_on, consecutive_login_days) " +
                "VALUES " +
                "(?, ?, ?, ?, ?)";
        Date now = new Date();
        int affectedRows = jt.update(sql, userId, serverId, now, now, 1);
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(String udid) {
        final String sql = "INSERT IGNORE INTO dson.log_for_retention_rate_udid " +
                "(udid, server_id, created_on, updated_on, consecutive_login_days) " +
                "VALUES " +
                "(?, ?, ?, ?, ?)";
        Date now = new Date();
        int affectedRows = jt.update(sql, udid, 0, now, now, 1);
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(String udid, int serverId) {
        final String sql = "INSERT IGNORE INTO dson.log_for_retention_rate_udid_by_server " +
                "(udid, server_id, created_on, updated_on, consecutive_login_days) " +
                "VALUES " +
                "(?, ?, ?, ?, ?)";
        Date now = new Date();
        int affectedRows = jt.update(sql, udid, serverId, now, now, 1);
        return (affectedRows == 1);
    }

    @Override
    public boolean update(LogForRetentionRate o) {
        Date updatedOn = o.getUpdatedOn();
        if (TimeUtil.isYesterday(updatedOn)) { // updatedOn = yesterday only
            final String sql = "UPDATE dson.log_for_retention_rate SET updated_on=?, consecutive_login_days=consecutive_login_days+? WHERE user_id=?";
            int affectedRows = jt.update(sql, new Date(), 1, o.getUserId());
            return (affectedRows == 1);
        }
        return false;
    }

    @Override
    public boolean update(LogForRetentionRateUdid o) {
        Date updatedOn = o.getUpdatedOn();
        if (TimeUtil.isYesterday(updatedOn)) { // updatedOn = yesterday only
            String table = o.getServerId() == 0 ? "log_for_retention_rate_udid" : "log_for_retention_rate_udid_by_server";
            final String sql = String.format("UPDATE dson.%s SET updated_on=?, consecutive_login_days=consecutive_login_days+? WHERE udid=? AND server_id=?", table);
            int affectedRows = jt.update(sql, new Date(), 1, o.getUdid(), o.getServerId());
            return (affectedRows == 1);
        }
        return false;
    }
}
