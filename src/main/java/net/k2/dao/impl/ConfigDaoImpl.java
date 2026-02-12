package net.k2.dao.impl;

import net.k2.Pair;
import net.k2.Util;
import net.k2.dao.ConfigDao;
import net.k2.dao.model.KeyVal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class ConfigDaoImpl implements ConfigDao {

    private final RowMapper<KeyVal> keyValMapper = new BeanPropertyRowMapper<>(KeyVal.class);
    private final JdbcTemplate jt;

    @Autowired
    public ConfigDaoImpl(JdbcTemplate jt) {
        this.jt = jt;
    }

    @Override
    public Map<String, String> selectAll() {
        final String sql = "SELECT * FROM config_api";
        try {
            List<KeyVal> kvs = jt.query(sql, keyValMapper);
            Map<String, String> map = new HashMap<>();
            for (KeyVal kv : kvs) {
                map.put(kv.getK(), kv.getV());
            }
            return map;
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public Map<String, Object> selectConfig(String cp) {
        Pair<String, String> cps = Util.splitCP(cp);
        cp = cps.l;
        final String sql = "SELECT * FROM config_api WHERE k NOT LIKE '%:%' OR k LIKE ?";
        try {
            List<KeyVal> kvs = jt.query(sql, keyValMapper, cp + ":%");
            Map<String, Object> map = new ConcurrentHashMap<>();
            for (KeyVal kv : kvs) {
                map.put(kv.getK(), kv.getV());
            }
            return map;
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Cacheable("config")
    @Override
    public String select(String k, String cp, String os, String version, boolean union) {
        return select0(k, cp, os, version, union);
    }

    @Cacheable("config")
    @Override
    public String select(String k, String cp, String os, String version) {
        return select(k, cp, os, version, true);
    }

    @Cacheable("config")
    @Override
    public String select(String k, String cp, String os, boolean union) {
        return select(k, cp, os, null, union);
    }

    @Cacheable("config")
    @Override
    public String select(String k, String cp, String os) {
        return select(k, cp, os, null, true);
    }

    @Cacheable("config")
    @Override
    public String select(String k, String cp, boolean union) {
        return select(k, cp, null, null, union);
    }

    @Cacheable("config")
    @Override
    public String select(String k, String cp) {
        return select(k, cp, null, null, true);
    }

    @Cacheable("config")
    @Override
    public String select(String k) {
        return select(k, null, null, null, false);
    }

    @Cacheable("config")
    @Override
    public String selectCfg(String k, boolean dev) {
        final String sql = "SELECT v FROM dson_main." + (dev ? "config_dev" : "config") + " WHERE k=?";
        try {
            return jt.queryForObject(sql, String.class, k);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public String select0(String k) {
        String sql = "SELECT v FROM dson_main.config_api WHERE k=?";
        try {
            return jt.queryForObject(sql, String.class, k);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public String select0(String k, String cp, String os, String version, boolean union) {
        Pair<String, String> cps = Util.splitCP(cp);
        cp = cps.l;
        String sql = "SELECT * FROM config_api WHERE k=?";
        KeyVal kv;
        try {
            if (Util.isEmpty(cp)) {
                kv = jt.queryForObject(sql, keyValMapper, k);
            } else {
                String prefix;
                if (os == null) {
                    prefix = cp;
                } else if (version == null) {
                    prefix = cp + "|" + os;
                } else {
                    prefix = cp + "|" + os + "|" + version;
                }
                String k2 = prefix + ":" + k;
                if (union) {
                    String sql2 = sql + " UNION " + sql + " LIMIT 1";
                    kv = jt.queryForObject(sql2, keyValMapper, k2, k);
                } else {
                    kv = jt.queryForObject(sql, keyValMapper, k2);
                }
            }
            return kv.getV();
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }
}
