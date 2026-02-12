package net.k2.dao.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEventDetails implements Serializable {

    private int id;
    private Date createdOn;
    private int userId;
    private int serverId;
    private int eventId;
    private String metadata;
    private String metadata2;
    private String reward;

}
