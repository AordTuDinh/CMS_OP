package net.k2.dao.impl;

import net.k2.dao.LogEventBuyPackDao;
import net.k2.dao.model.LogEventBuyPack;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LogEventBuyPackDaoImpl implements LogEventBuyPackDao {

    private final JdbcTemplate jt;

    @Autowired
    public LogEventBuyPackDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public boolean insert(LogEventBuyPack o) {
        final String sql = "INSERT INTO dson.log_event_buy_pack " +
                "(event_id, server_id, user_id, item, vip_exp, message, cp) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getEventId(),
                o.getServerId(),
                o.getUserId(),
                o.getItem(),
                o.getVipExp(),
                o.getMessage(),
                o.getCp());
        return (affectedRows == 1);
    }
}
