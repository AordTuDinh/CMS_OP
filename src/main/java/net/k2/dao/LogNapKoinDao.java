package net.k2.dao;

import net.k2.TopupType;
import net.k2.dao.model.LogNapKoin;

import java.util.Date;

public interface LogNapKoinDao {

    boolean insert(LogNapKoin o);

    boolean insert(TopupType type, int money, String username, int koinInit, int koin, int currentKoin, int newKoin, String cp, int serverId, String os, String device, String lastLoginIp, String udid, int mainUserId, int userId);

    boolean hasType(String username, int[] types, int serverId);

    boolean hasFirstTopup(int mainUserId);

    boolean hasFirstTopup(String username, int serverId);

    boolean hasFirstGoldTopup(String username, int serverId);

    boolean hasFirstTopup(String username, int serverId, Date fromTime, Date toTime);

    int sumKoin(String username, int serverId);

    int sumKoinInit(String username, int serverId);

    LogNapKoin selectFirstTopup(int userId);
}
