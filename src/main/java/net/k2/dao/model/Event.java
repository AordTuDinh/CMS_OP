package net.k2.dao.model;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class Event implements Serializable {
    private int id;
    private String name;
    private Date fromTime;
    private Date toTime;
    private String serverIds;
    private String dailyReward;
    private String mailMessage;
    private String metadata;
    private int type;
    private int typeId;
    private int template;
    private String urlNext;
}
