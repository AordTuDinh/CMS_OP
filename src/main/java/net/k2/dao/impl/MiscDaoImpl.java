package net.k2.dao.impl;

import net.k2.dao.MiscDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MiscDaoImpl implements MiscDao {

    private final JdbcTemplate jt;

    @Autowired
    public MiscDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public List<String> selectAllPoisonWords() {
        final String sql = "SELECT * FROM poison_word";
        try {
            return jt.queryForList(sql, String.class);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

}
