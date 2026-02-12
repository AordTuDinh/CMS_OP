package net.k2.dao;

import net.k2.dao.model.Sms;

public interface SmsDao {

    int insert(Sms o);

    Sms insert(String sender, String recipient, String mo, String moId);

    void updateMT(Sms o);

}
