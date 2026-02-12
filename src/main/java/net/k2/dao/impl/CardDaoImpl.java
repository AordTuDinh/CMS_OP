package net.k2.dao.impl;

import net.k2.dao.CardDao;
import net.k2.dao.model.Card;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class CardDaoImpl implements CardDao {

    private final RowMapper<Card> cardMapper = new BeanPropertyRowMapper<>(Card.class);
    private final JdbcTemplate jt;

    @Autowired
    public CardDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public Card selectCard(String serial, String issuer) {
        final String sql = "SELECT * FROM card WHERE serial=? AND issuer=?";
        try {
            Card first = null;
            List<Card> list = jt.query(sql, cardMapper, serial, issuer);
            for (Card e : list) {
                if (first == null) {
                    first = e;
                }
                if (e.getCardvalue() > 0) {
                    return e;
                }
            }
            return first;
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public boolean insert(Card o) {
        final String sql = "INSERT INTO card " +
                "(provider, issuer, cardcode, serial, username, cp, server_id, response, success, cardvalue) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int affectedRows = jt.update(sql,
                o.getProvider(),
                o.getIssuer(),
                o.getCardcode(),
                o.getSerial(),
                o.getUsername(),
                o.getCp(),
                o.getServerId(),
                o.getResponse(),
                o.isSuccess(),
                o.getCardvalue());
        return (affectedRows == 1);
    }

    @Override
    public int insertAndReturnId(Card o) {
        SimpleJdbcInsert sji = new SimpleJdbcInsert(jt)
                .withTableName("card")
                .usingGeneratedKeyColumns("id");
        Map<String, String> params = new HashMap<>();
        params.put("provider", o.getProvider());
        params.put("issuer", o.getIssuer());
        params.put("cardcode", o.getCardcode());
        params.put("serial", o.getSerial());
        params.put("username", o.getUsername());
        params.put("cp", o.getCp());
        params.put("server_id", String.valueOf(o.getServerId()));
        params.put("response", o.getResponse());
        params.put("success", String.valueOf(o.isSuccess()));
        params.put("cardvalue", String.valueOf(o.getCardvalue()));
        Number key = sji.executeAndReturnKey(new MapSqlParameterSource(params));
        return key.intValue();
    }

    @Override
    public int insertAndReturnId(String issuer, String cardcode, String serial, String username, String cp, int serverId, String provider, String responseBody, int cardvalue, boolean success) {
        Card o = new Card();
        o.setProvider(provider);
        o.setIssuer(issuer);
        o.setCardcode(cardcode);
        o.setSerial(serial);
        o.setUsername(username);
        o.setCp(cp);
        o.setServerId(serverId);
        o.setResponse(responseBody);
        o.setSuccess(success);
        o.setCardvalue(cardvalue);
        return insertAndReturnId(o);
    }

    @Override
    public int nofTopups(String username, int serverId, String issuer) {
        final String sql = "SELECT COUNT(*) FROM card WHERE success=1 AND username=? AND server_id=? AND issuer=?";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId, issuer);
        } catch (EmptyResultDataAccessException e) {
            return 0;
        }
    }

    @Override
    public int nofTopups(String username, int serverId, String issuer, String fromTime, String toTime) {
        final String sql = "SELECT COUNT(*) FROM card WHERE success=1 AND username=? AND server_id=? AND issuer=? AND created_on BETWEEN ? AND ?";
        try {
            return jt.queryForObject(sql, Integer.class, username, serverId, issuer, fromTime, toTime);
        } catch (EmptyResultDataAccessException e) {
            return 0;
        }
    }

}
