package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class VipFirstTopup {

    private Date createdOn;
    private String username;
    private int serverId;
    private int sumKoinInit;

}
