package net.k2.dao.impl;

import net.k2.dao.IbankingDao;
import net.k2.dao.model.Ibanking;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class IbankingDaoImpl implements IbankingDao {

    private final RowMapper<Ibanking> ibankingMapper = new BeanPropertyRowMapper<>(Ibanking.class);
    private final JdbcTemplate jt;

    @Autowired
    public IbankingDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public Ibanking selectIbanking(String transId) {
        final String sql = "SELECT * FROM ibanking WHERE trans_id=?";
        try {
            return jt.queryForObject(sql, ibankingMapper, transId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(Ibanking o) {
        final String sql = "INSERT INTO ibanking " +
                "(trans_id, type, money, username, cp, server_id, provider) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getTransId(),
                o.getType(),
                o.getMoney(),
                o.getUsername(),
                o.getCp(),
                o.getServerId(),
                o.getProvider());
        return (affectedRows == 1);
    }

    @Override
    public boolean insert(String transId, String type, int money, String username, String cp, int serverId, String provider) {
        Ibanking o = new Ibanking();
        o.setTransId(transId);
        o.setType(type);
        o.setMoney(money);
        o.setUsername(username);
        o.setCp(cp);
        o.setServerId(serverId);
        o.setProvider(provider);
        return insert(o);
    }

    @Override
    public boolean updateOnSuccess(Ibanking o) {
        final String sql = "UPDATE ibanking SET money=?, message=? WHERE trans_id=?";
        int affectedRows = jt.update(sql, o.getMoney(), o.getMessage(), o.getTransId());
        return (affectedRows == 1);
    }

}
