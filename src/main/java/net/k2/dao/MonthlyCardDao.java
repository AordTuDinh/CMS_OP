package net.k2.dao;

import net.k2.dao.model.MonthlyCard;

import java.util.Date;

public interface MonthlyCardDao {

    MonthlyCard selectLastMonthlyCard(String username, int serverId, int type);

    boolean insert(MonthlyCard o);

    boolean insert(Integer cardId, Integer iapId, Integer logId, Date toTime, String username, int serverId, int type, String item);

    boolean insertReceived(Integer userId, Integer cardType);

    boolean receivedToday(Integer userId, Integer cardType);

    boolean vipReceivedToday(Integer userId);

    void updateNotify(int id);
}
