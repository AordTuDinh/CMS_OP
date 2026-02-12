package net.k2.dao.impl;

import net.k2.dao.IapDao;
import net.k2.dao.model.Iap;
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
public class IapDaoImpl implements IapDao {

    private final RowMapper<Iap> iapMapper = new BeanPropertyRowMapper<>(Iap.class);
    private final JdbcTemplate jt;

    @Autowired
    public IapDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public Iap selectIap(String transId) {
        final String sql = "SELECT * FROM iap WHERE trans_id=?";
        try {
            return jt.queryForObject(sql, iapMapper, transId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(Iap o) {
        final String sql = "INSERT INTO iap " +
                "(trans_id, money, username, cp, server_id, response, os, sandbox) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getTransId(),
                o.getMoney(),
                o.getUsername(),
                o.getCp(),
                o.getServerId(),
                o.getResponse(),
                o.getOs(),
                o.isSandbox());
        return (affectedRows == 1);
    }

    @Override
    public int insertAndReturnId(Iap o) {
        SimpleJdbcInsert sji = new SimpleJdbcInsert(jt)
                .withTableName("iap")
                .usingGeneratedKeyColumns("id");
        Map<String, String> params = new HashMap<>();
        params.put("trans_id", o.getTransId());
        params.put("money", String.valueOf(o.getMoney()));
        params.put("username", o.getUsername());
        params.put("cp", o.getCp());
        params.put("server_id", String.valueOf(o.getServerId()));
        params.put("response", o.getResponse());
        params.put("os", String.valueOf(o.getOs()));
        params.put("sandbox", String.valueOf(o.isSandbox()));
        Number key = sji.executeAndReturnKey(new MapSqlParameterSource(params));
        return key.intValue();
    }

    @Override
    public int insertAndReturnId(String transId, int money, String username, String cp, int serverId, String response, int os, boolean sandbox) {
        Iap o = new Iap();
        o.setTransId(transId);
        o.setMoney(money);
        o.setUsername(username);
        o.setCp(cp);
        o.setServerId(serverId);
        o.setResponse(response);
        o.setOs(os);
        o.setSandbox(sandbox);
        return insertAndReturnId(o);
    }

}
