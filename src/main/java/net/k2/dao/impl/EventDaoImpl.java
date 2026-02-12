package net.k2.dao.impl;

import net.k2.TimeUtil;
import net.k2.Util;
import net.k2.dao.EventDao;
import net.k2.dao.model.Event;
import net.k2.dao.model.User1;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;

@Repository
public class EventDaoImpl implements EventDao {

    private final RowMapper<Event> mapper = new BeanPropertyRowMapper<>(Event.class);
    private final JdbcTemplate jt;

    @Autowired
    public EventDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public Event select(int id) {
        final String sql = "SELECT * FROM dson.config_event WHERE id=?";
        try {
            return jt.queryForObject(sql, mapper, id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean exist(int serverId, String cp) {
        final String sql = "SELECT 1 FROM dson.config_event " +
                "WHERE (server_ids IS NULL OR server_ids=? OR server_ids LIKE ?) " +
                "AND (cp IS NULL OR cp='' OR cp=?) " +
                "AND (NOW() BETWEEN from_time AND to_time OR to_time IS NULL) " +
                "LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, serverId, "%;" + serverId + ";%", cp) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public List<Integer> selectServerIds(String cp) {
        final String sql = "SELECT server_ids FROM dson.config_event " +
                "WHERE server_ids!='' " + // NULL (all servers) is not included
                "AND (cp IS NULL OR cp='' OR cp=?) " +
                "AND (NOW() BETWEEN from_time AND to_time OR to_time IS NULL)";
        try {
            List<Event> list = jt.query(sql, mapper, cp);
            List<Integer> list2 = new ArrayList<>();
            for (Event e : list) {
                if (e.getServerIds() != null) {
                    String[] arr = e.getServerIds().split(";");
                    for (String f : arr) {
                        if (!Util.isEmpty(f)) {
                            list2.add(Integer.valueOf(f));
                        }
                    }
                }
            }
            return new ArrayList<>(new HashSet<>(list2));
        } catch (EmptyResultDataAccessException e) {
            return new ArrayList<>();
        }
    }

    @Override
    @Cacheable("event")
    public List<Event> getDailyMiniEvents(int serverId, String cp) {
        final String sql = "SELECT * FROM dson.config_event " +
                "WHERE (server_ids IS NULL OR server_ids=? OR server_ids LIKE ?) " +
                "AND (cp IS NULL OR cp='' OR cp=?) " +
                "AND (NOW() BETWEEN from_time AND to_time OR to_time IS NULL)" +
                "AND (daily_reward IS NOT NULL AND daily_reward != '')";
        try {
            return jt.query(sql, mapper, serverId, "%;" + serverId + ";%", cp);
        } catch (EmptyResultDataAccessException e) {
            return new ArrayList<>();
        }
    }

    @Override
    public Event getEventByType(int serverId, String cp, int type, int typeId) {
        final String sql = "SELECT * FROM dson.config_event " +
                "WHERE (server_ids IS NULL OR server_ids=? OR server_ids LIKE ?) " +
                "AND (cp IS NULL OR cp='' OR cp=?) " +
                "AND (NOW() BETWEEN from_time AND to_time OR to_time IS NULL) " +
                "AND type=? " +
                "AND type_id=? " +
                "ORDER BY id DESC " +
                "LIMIT 1";
        try {
            return jt.queryForObject(sql, mapper, serverId, "%;" + serverId + ";%", cp, type, typeId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean dailyMiniEventReceivedToday(Integer userId, Integer eventId) {
        final String sql = "SELECT 1 FROM dson.daily_mini_event_received WHERE user_id=? AND event_id=? AND date_created=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, userId, eventId, TimeUtil.today()) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

    @Override
    public boolean insertDailyMiniEventReceived(Integer userId, Integer eventId, String reward) {
        final String sql = "INSERT INTO dson.daily_mini_event_received (user_id, event_id, date_created, reward) VALUES (?, ?, ?, ?)";
        int affectedRows = jt.update(sql, userId, eventId, new Date(), reward);
        return (affectedRows == 1);
    }

    @Override
    @Cacheable(value = "event", key = "T(java.lang.String).format('%s.%s(%s)', #root.target.Class.simpleName, #root.methodName, #user1.id)")
    public List<Integer> selectEventTypes(int serverId, String cp, User1 user1) {
        final String sql = "SELECT DISTINCT event_type FROM dson.config_event " +
                "WHERE " +
                "(server_ids IS NULL OR server_ids=? OR server_ids LIKE ?) " +
                "AND (cp IS NULL OR cp='' OR cp=?) " +
                "AND (" +
                "   (from_time IS NOT NULL AND (NOW() BETWEEN COALESCE(show_time, from_time) AND COALESCE(hide_time, to_time) OR to_time IS NULL)) " +
                "   OR " +
                "   (from_time_type=1 AND (NOW() BETWEEN DATE_ADD(?, INTERVAL from_time_added_days DAY) AND DATE_ADD(?, INTERVAL to_time_added_days+1 DAY))) " +
                ") ";
        try {
            String createdDate = TimeUtil.dateFormat(user1.getDateCreated());
            return jt.queryForList(sql, Integer.class, serverId, "%;" + serverId + ";%", cp, createdDate, createdDate);
        } catch (EmptyResultDataAccessException e) {
            return new ArrayList<>();
        }
    }

    @Override
    @Cacheable("event")
    public List<Integer> getEventIdsByTypeId(int serverId, String cp, int typeId) {
        final String sql = "SELECT id FROM dson.config_event " +
                "WHERE (server_ids IS NULL OR server_ids=? OR server_ids LIKE ?) " +
                "AND (cp IS NULL OR cp='' OR cp=?) " +
                "AND (NOW() BETWEEN from_time AND to_time OR to_time IS NULL) " +
                "AND type_id=? ";
        try {
            return jt.queryForList(sql, Integer.class, serverId, "%;" + serverId + ";%", cp, typeId);
        } catch (EmptyResultDataAccessException e) {
            return new ArrayList<>();
        }
    }
}
