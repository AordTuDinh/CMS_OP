package net.k2.dao;

import net.k2.dao.model.LogForRetentionRate;
import net.k2.dao.model.LogForRetentionRateUdid;

public interface LogForRetentionRateDao {

    LogForRetentionRate select(int userId);

    LogForRetentionRateUdid select(String udid);

    LogForRetentionRateUdid select(String udid, int serverId);

    boolean insert(int userId, int serverId);

    boolean insert(String udid);

    boolean insert(String udid, int serverId);

    boolean update(LogForRetentionRate o);

    boolean update(LogForRetentionRateUdid o);
}
