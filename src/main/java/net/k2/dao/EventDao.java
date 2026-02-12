package net.k2.dao;

import net.k2.dao.model.Event;
import net.k2.dao.model.User1;

import java.util.List;

public interface EventDao {

    Event select(int id);

    boolean exist(int serverId, String cp);

    List<Integer> selectServerIds(String cp);

    List<Event> getDailyMiniEvents(int serverId, String cp);

    Event getEventByType(int serverId, String cp, int type, int typeId);

    boolean dailyMiniEventReceivedToday(Integer userId, Integer eventId);

    boolean insertDailyMiniEventReceived(Integer userId, Integer eventId, String reward);

    List<Integer> selectEventTypes(int serverId, String cp, User1 user1);

    List<Integer> getEventIdsByTypeId(int serverId, String cp, int typeId);
}
