package net.k2.dao.model;

import lombok.Data;

import java.sql.Date;

@Data
public class Iap {

    private int id;
    private Date createdOn;
    private String transId;
    private int money;
    private String username;
    private String cp;
    private int serverId;
    private String response;
    private int os;
    private boolean sandbox;

}
