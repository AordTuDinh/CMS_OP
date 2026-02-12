package net.k2.dao;

public interface UserMailDao {

    void sendMail(int userId, String item, Object[] message, String origin);

    void sendMail(int userId, String item, Object[] title, Object[] message, String origin);

    boolean sendMail(int userId, String item, Object[] title, Object[] message, boolean received, String origin);
}
