package net.k2.dao.model;

import lombok.Data;

import java.sql.Date;

@Data
public class Card {

    private int id;
    private Date createdOn;
    private String provider;
    private String issuer;
    private String cardcode;
    private String serial;
    private String username;
    private String cp;
    private int serverId;
    private String response;
    private boolean success;
    private int cardvalue;

}
