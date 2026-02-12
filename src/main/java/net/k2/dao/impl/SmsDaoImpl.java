package net.k2.dao.impl;

import net.k2.dao.SmsDao;
import net.k2.dao.model.Sms;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

@Repository
public class SmsDaoImpl implements SmsDao {

    private final JdbcTemplate jt;

    @Autowired
    public SmsDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public int insert(Sms o) {
        SimpleJdbcInsert sji = new SimpleJdbcInsert(jt)
                .withTableName("sms")
                .usingGeneratedKeyColumns("id");
        Map<String, String> params = new HashMap<>();
        params.put("sender", o.getSender());
        params.put("recipient", o.getRecipient());
        params.put("mo", o.getMo());
        params.put("mo_id", o.getMoId());
        Number key = sji.executeAndReturnKey(new MapSqlParameterSource(params));
        return key.intValue();
    }

    @Override
    public Sms insert(String sender, String recipient, String mo, String moId) {
        Sms o = new Sms();
        o.setSender(sender);
        o.setRecipient(recipient);
        o.setMo(mo);
        o.setMoId(moId);
        o.setId(insert(o));
        return o;
    }

    @Override
    public void updateMT(Sms o) {
        final String sql = "UPDATE sms SET recipient=?, mt=? WHERE id=?";
        jt.update(sql, o.getRecipient(), o.getMt(), o.getId());
    }

}
