package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class LogNapKoin {

    private int id;
    private Date createdOn;
    private int type;
    private int money;
    private String username;
    private int koinInit;
    private int koin;
    private int oldKoin;
    private int newKoin;
    private String cp;
    private int serverId;
    private String os;
    private String device;
    private String lastLoginIp;
    private String udid;
    private int mainUserId;
    private int userId;

}
