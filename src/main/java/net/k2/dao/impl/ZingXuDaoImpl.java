package net.k2.dao.impl;

import net.k2.dao.ZingXuDao;
import net.k2.dao.model.ZingXu;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ZingXuDaoImpl implements ZingXuDao {

    private final RowMapper<ZingXu> zingXuMapper = new BeanPropertyRowMapper<>(ZingXu.class);
    private final JdbcTemplate jt;

    @Autowired
    public ZingXuDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public ZingXu selectZingXu(String billNo) {
        final String sql = "SELECT * FROM zing_xu WHERE bill_no=?";
        try {
            return jt.queryForObject(sql, zingXuMapper, billNo);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(ZingXu o) {
        final String sql = "INSERT INTO zing_xu " +
                "(username, cp, server_id, response, success, zing_xu, bill_no) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getUsername(),
                o.getCp(),
                o.getServerId(),
                o.getResponse(),
                o.isSuccess(),
                o.getZingXu(),
                o.getBillNo());
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(String username, String cp, int serverId, String responseBody, int zingXu, boolean success, String billNo) {
        ZingXu o = new ZingXu();
        o.setUsername(username);
        o.setCp(cp);
        o.setServerId(serverId);
        o.setResponse(responseBody);
        o.setSuccess(success);
        o.setZingXu(zingXu);
        o.setBillNo(billNo);
        return insert(o);
    }

}
