package net.k2.dao.model;

import lombok.Builder;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
@Builder
public class LogEventBuyPack implements Serializable {

    private int id;
    private Date createdOn;
    private int eventId;
    private int serverId;
    private int userId;
    private String item;
    private int vipExp;
    private String message;
    private String cp;

}
