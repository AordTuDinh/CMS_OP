package net.k2.dao.impl;

import net.k2.dao.UserDetailsDao;
import net.k2.dao.model.UserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class UserDetailsDaoImpl implements UserDetailsDao {

    private final RowMapper<UserDetails> userDetailsMapper = new BeanPropertyRowMapper<>(UserDetails.class);
    private final JdbcTemplate jt;

    @Autowired
    public UserDetailsDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public UserDetails selectUserDetailsBlock(int userId) {
        final String sql = "SELECT * FROM auth_user_details WHERE user_id=? AND block_until IS NOT NULL ORDER BY block_until DESC LIMIT 1";
        try {
            return jt.queryForObject(sql, userDetailsMapper, userId);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

}
