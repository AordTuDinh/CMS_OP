package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class MonthlyCard {

    private int id;
    private Integer cardId;
    private Integer iapId;
    private Integer logId;
    private Date fromTime;
    private Date toTime;
    private String username;
    private int serverId;
    private int type;
    private String item;
    private Date notifiedAt;

}
