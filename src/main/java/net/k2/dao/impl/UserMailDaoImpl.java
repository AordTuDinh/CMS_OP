package net.k2.dao.impl;

import lombok.extern.slf4j.Slf4j;
import net.k2.TimeUtil;
import net.k2.component.Cache;
import net.k2.component.Lang;
import net.k2.dao.MemRepo;
import net.k2.dao.RedisRepo;
import net.k2.dao.UserMailDao;
import net.k2.dao.model.UserMail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;

@Slf4j
@Repository
public class UserMailDaoImpl implements UserMailDao {

    @Resource(name = "jdbcTemplate2")
    private final JdbcTemplate jt2;
    private final MemRepo memRepo;
    private final RedisRepo redisRepo;

    @Autowired
    public UserMailDaoImpl(JdbcTemplate jt2, MemRepo memRepo, RedisRepo redisRepo) {
        this.jt2 = jt2;
        this.memRepo = memRepo;
        this.redisRepo = redisRepo;
    }

    @Override
    public void sendMail(int userId, String item, Object[] message, String origin) {
        sendMail(userId, item, new String[]{"system.mail"}, message, origin);
    }

    @Override
    public void sendMail(int userId, String item, Object[] title, Object[] message, String origin) {
        sendMail(userId, item, title, message, false, origin);
    }

    @Override
    public boolean sendMail(int userId, String item, Object[] title, Object[] message, boolean received, String origin) {
        //memRepo.set(Const.Cache.NEW_MAIL_KEY.replace("<userId>", String.valueOf(userId)), "1", 600);
        UserMail m = new UserMail();
        m.setUserId(userId);
        m.setTitle(Lang.value(title));
        m.setMessage(Lang.value(message));
        m.setBonus(item);
        m.setReceive(received ? 1 : 0);
        m.setOrigin(origin);
        m.setMailIdx(TimeUtil.today2());
        m.setTitleKey(Lang.key(title));
        m.setMessageKey(Lang.key(message));
        return Cache.mailQueueOn() ? addToQueue(m) : insert(m);
    }

    private boolean insert(UserMail o) {
        final String sql = "INSERT INTO dson.user_mail " +
                "(user_id, title, message, bonus, receive, origin, mail_idx, title_key, message_key) " +
                "VALUES " +
                "(?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int affectedRows;
        try {
            affectedRows = jt2.update(sql,
                    o.getUserId(),
                    o.getTitle(),
                    o.getMessage(),
                    o.getBonus(),
                    o.getReceive(),
                    o.getOrigin(),
                    o.getMailIdx(),
                    o.getTitleKey(),
                    o.getMessageKey());
        } catch (Exception e) {
            log.error(e.getMessage());
            return false;
        }
        return (affectedRows == 1);
    }

    private boolean addToQueue(UserMail o) {
        return redisRepo.queueMail(o);
    }
}
