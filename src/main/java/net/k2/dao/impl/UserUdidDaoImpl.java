package net.k2.dao.impl;

import net.k2.dao.UserUdidDao;
import net.k2.dao.model.UserUdid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

@Repository
public class UserUdidDaoImpl implements UserUdidDao {

    private final RowMapper<UserUdid> userUdidMapper = new BeanPropertyRowMapper<>(UserUdid.class);
    private final JdbcTemplate jt;

    @Autowired
    public UserUdidDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public UserUdid select(String udid) {
        final String sql = "SELECT * FROM user_udid WHERE udid=?";
        try {
            return jt.queryForObject(sql, userUdidMapper, udid);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public int insertAndReturnId(String udid) {
        SimpleJdbcInsert sji = new SimpleJdbcInsert(jt)
                .withTableName("user_udid")
                .usingGeneratedKeyColumns("id");
        Map<String, String> params = new HashMap<>();
        params.put("udid", udid);
        Number key = sji.executeAndReturnKey(new MapSqlParameterSource(params));
        return key.intValue();
    }

    @Override
    public boolean insert(String udid) {
        final String sql = "INSERT IGNORE INTO user_udid (udid) VALUES (?)";
        int affectedRows = jt.update(sql, udid);
        return (affectedRows == 1);
    }

    @Override
    public void updateMygUsername(int id, String mygUsername) {
        final String sql = "UPDATE user_udid SET myg_username=? WHERE id=?";
        jt.update(sql, mygUsername, id);
    }

    @Override
    public String selectMygUsername(int id) {
        final String sql = "SELECT myg_username FROM user_udid WHERE id=?";
        try {
            return jt.queryForObject(sql, String.class, id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public int selectId(String mygUsername) {
        final String sql = "SELECT id FROM user_udid WHERE myg_username=?";
        try {
            return jt.queryForObject(sql, Integer.class, mygUsername);
        } catch (EmptyResultDataAccessException e) {
            return 0;
        }
    }

    @Override
    public boolean exist(String udid) {
        final String sql = "SELECT 1 FROM user_udid WHERE udid=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, udid) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }
}
