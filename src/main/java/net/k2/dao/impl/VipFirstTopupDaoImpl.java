package net.k2.dao.impl;

import net.k2.dao.VipFirstTopupDao;
import net.k2.dao.model.VipFirstTopup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class VipFirstTopupDaoImpl implements VipFirstTopupDao {

    private final JdbcTemplate jt;

    @Autowired
    public VipFirstTopupDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public boolean insert(VipFirstTopup o) {
        final String sql = "INSERT INTO vip_first_topup " +
                "(username, server_id, sum_koin_init) " +
                "VALUES " +
                "(?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getUsername(),
                o.getServerId(),
                o.getSumKoinInit());
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(String username, int serverId, int sumKoinInit) {
        VipFirstTopup o = new VipFirstTopup();
        o.setUsername(username);
        o.setServerId(serverId);
        o.setSumKoinInit(sumKoinInit);
        return insert(o);
    }

    @Override
    public boolean exist(String username, int serverId) {
        final String sql = "SELECT 1 FROM vip_first_topup WHERE username=? AND server_id=? LIMIT 1";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId) > 0;
        } catch (EmptyResultDataAccessException e) {
            return false;
        }
    }

}
