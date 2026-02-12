package net.k2.dao.impl;

import net.k2.dao.BlockGenericDao;
import net.k2.dao.model.BlockGeneric;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class BlockGenericDaoImpl implements BlockGenericDao {

    private final RowMapper<BlockGeneric> blockGenericMapper = new BeanPropertyRowMapper<>(BlockGeneric.class);
    private final JdbcTemplate jt;

    @Autowired
    public BlockGenericDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public BlockGeneric selectBlockGeneric(String str, int type) {
        final String sql = "SELECT * FROM block_generic WHERE str=? AND type=? AND block_until IS NOT NULL ORDER BY block_until DESC LIMIT 1";
        try {
            return jt.queryForObject(sql, blockGenericMapper, str, type);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

}
