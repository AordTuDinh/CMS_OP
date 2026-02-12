package net.k2.dao.model;

import lombok.Data;

import java.sql.Date;

@Data
public class Ibanking {

    private int id;
    private Date createdOn;
    private String transId;
    private String type;
    private int money;
    private String username;
    private String cp;
    private int serverId;
    private String provider;
    private String message;

}
