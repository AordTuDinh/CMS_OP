package net.k2.dao.impl;

import net.k2.dao.UserEventDetailsDao;
import net.k2.dao.model.UserEventDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class UserEventDetailsDaoImpl implements UserEventDetailsDao {

    private final RowMapper<UserEventDetails> mapper = new BeanPropertyRowMapper<>(UserEventDetails.class);
    private final JdbcTemplate jt;

    @Autowired
    public UserEventDetailsDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public UserEventDetails select1(int userId, int eventId) {
        final String sql = "SELECT * FROM dson.user_event_details WHERE user_id=? AND event_id=? LIMIT 1";
        try {
            return jt.queryForObject(sql, mapper, userId, eventId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(UserEventDetails o) {
        final String sql = "INSERT INTO dson.user_event_details " +
                "(user_id, server_id, event_id, metadata, metadata2, reward) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?)";
        int affectedRows;
        try {
            affectedRows = jt.update(sql,
                    o.getUserId(),
                    o.getServerId(),
                    o.getEventId(),
                    o.getMetadata(),
                    o.getMetadata2(),
                    o.getReward());
        } catch (Exception e) {
            return false;
        }
        return (affectedRows == 1);
    }

    @Override
    public boolean update(UserEventDetails o) {
        final String sql = "UPDATE dson.user_event_details SET created_on=?, metadata=?, metadata2=?, reward=? WHERE user_id=? AND id=?";
        int affectedRows = jt.update(sql, o.getCreatedOn(), o.getMetadata(), o.getMetadata2(), o.getReward(), o.getUserId(), o.getId());
        return (affectedRows == 1);
    }

    @Override
    public boolean exist(int userId, int eventId) {
        final String sql = "SELECT 1 FROM dson.user_event_details WHERE user_id=? AND event_id=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, userId, eventId) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }
}
