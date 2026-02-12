package net.k2.dao.impl;

import net.k2.TimeUtil;
import net.k2.dao.MonthlyCardDao;
import net.k2.dao.model.MonthlyCard;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.Date;

@Repository
public class MonthlyCardDaoImpl implements MonthlyCardDao {

    private final RowMapper<MonthlyCard> mapper = new BeanPropertyRowMapper<>(MonthlyCard.class);
    private final JdbcTemplate jt;

    @Autowired
    public MonthlyCardDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public MonthlyCard selectLastMonthlyCard(String username, int serverId, int type) {
        final String sql = "SELECT * FROM monthly_card WHERE username=? AND server_id=? AND type=? ORDER BY id DESC LIMIT 1";
        try {
            return jt.queryForObject(sql, mapper, username, serverId, type);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(MonthlyCard o) {
        final String sql = "INSERT INTO monthly_card " +
                "(card_id, iap_id, to_time, username, server_id, type, item) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getCardId(),
                o.getIapId(),
                o.getToTime(),
                o.getUsername(),
                o.getServerId(),
                o.getType(),
                o.getItem());
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(Integer cardId, Integer iapId, Integer logId, Date toTime, String username, int serverId, int type, String item) {
        MonthlyCard o = new MonthlyCard();
        o.setCardId(cardId);
        o.setIapId(iapId);
        o.setLogId(logId);
        o.setToTime(toTime);
        o.setUsername(username);
        o.setServerId(serverId);
        o.setType(type);
        o.setItem(item);
        return insert(o);
    }


    @Override
    public boolean insertReceived(Integer userId, Integer cardType) {
        final String sql = "INSERT INTO monthly_card_received (user_id, card_type, date_created) VALUES (?, ?, ?)";
        int affectedRows = jt.update(sql, userId, cardType, new Date());
        return (affectedRows == 1);
    }

    @Override
    public boolean receivedToday(Integer userId, Integer cardType) {
        final String sql = "SELECT 1 FROM monthly_card_received WHERE user_id=? AND card_type=? AND date_created=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, userId, cardType, TimeUtil.today()) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public boolean vipReceivedToday(Integer userId) {
        final String sql = "SELECT 1 FROM monthly_card_received WHERE user_id=? AND date_created=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, userId, TimeUtil.today()) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public void updateNotify(int id) {
        final String sql = "UPDATE monthly_card SET notified_at=? WHERE id=?";
        jt.update(sql, new Date(), id);
    }
}
