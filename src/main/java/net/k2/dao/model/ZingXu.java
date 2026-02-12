package net.k2.dao.model;

import lombok.Data;

import java.sql.Date;

@Data
public class ZingXu {

    private int id;
    private Date createdOn;
    private String username;
    private String cp;
    private int serverId;
    private String response;
    private boolean success;
    private int zingXu;
    private String billNo;

}
