package net.k2.dao;

import java.util.Map;

public interface ConfigDao {

    Map<String, String> selectAll();

    Map<String, Object> selectConfig(String cp);

    String select(String k, String cp, String os, String version, boolean union);

    String select(String k, String cp, String os, String version);

    String select(String k, String cp, String os, boolean union);

    String select(String k, String cp, String os);

    String select(String k, String cp, boolean union);

    String select(String k, String cp);

    String select(String k);

    String selectCfg(String k, boolean dev);

    String select0(String k);

    String select0(String k, String cp, String os, String version, boolean union);
}
