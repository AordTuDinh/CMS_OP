package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class LogForRetentionRate {
    private int id;
    private int userId;
    private int serverId;
    private Date createdOn;
    private Date updatedOn;
    private int consecutiveLoginDays;
}
