package net.k2.dao.model;

import lombok.Data;

import java.sql.Date;

@Data
public class Sms {

    private int id;
    private Date createdOn;
    private String sender;
    private String recipient;
    private String mo;
    private String moId;
    private String mt;

}
