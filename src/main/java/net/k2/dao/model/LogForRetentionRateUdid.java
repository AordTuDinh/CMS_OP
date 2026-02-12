package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class LogForRetentionRateUdid {
    private int id;
    private String udid;
    private int serverId;
    private Date createdOn;
    private Date updatedOn;
    private int consecutiveLoginDays;
}
