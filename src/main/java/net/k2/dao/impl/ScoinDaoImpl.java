package net.k2.dao.impl;

import net.k2.dao.ScoinDao;
import net.k2.dao.model.Scoin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ScoinDaoImpl implements ScoinDao {

    private final RowMapper<Scoin> scoinMapper = new BeanPropertyRowMapper<>(Scoin.class);
    private final JdbcTemplate jt;

    @Autowired
    public ScoinDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public Scoin selectScoin(String orderId) {
        final String sql = "SELECT * FROM scoin WHERE order_id=?";
        try {
            return jt.queryForObject(sql, scoinMapper, orderId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(Scoin o) {
        final String sql = "INSERT INTO scoin " +
                "(username, cp, server_id, response, success, scoin, order_id) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getUsername(),
                o.getCp(),
                o.getServerId(),
                o.getResponse(),
                o.isSuccess(),
                o.getScoin(),
                o.getOrderId());
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(String username, String cp, int serverId, String responseBody, int scoin, boolean success, String orderId) {
        Scoin o = new Scoin();
        o.setUsername(username);
        o.setCp(cp);
        o.setServerId(serverId);
        o.setResponse(responseBody);
        o.setSuccess(success);
        o.setScoin(scoin);
        o.setOrderId(orderId);
        return insert(o);
    }

}
