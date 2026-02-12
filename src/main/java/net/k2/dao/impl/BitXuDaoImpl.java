package net.k2.dao.impl;

import net.k2.dao.BitXuDao;
import net.k2.dao.model.BitXu;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BitXuDaoImpl implements BitXuDao {

    private final JdbcTemplate jt;

    @Autowired
    public BitXuDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public boolean insert(BitXu o) {
        final String sql = "INSERT INTO bit_xu " +
                "(username, cp, server_id, response, success, bit_xu) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getUsername(),
                o.getCp(),
                o.getServerId(),
                o.getResponse(),
                o.isSuccess(),
                o.getBitXu());
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(String username, String cp, int serverId, String responseBody, int bitXu, boolean success) {
        BitXu o = new BitXu();
        o.setUsername(username);
        o.setCp(cp);
        o.setServerId(serverId);
        o.setResponse(responseBody);
        o.setSuccess(success);
        o.setBitXu(bitXu);
        return insert(o);
    }

}
