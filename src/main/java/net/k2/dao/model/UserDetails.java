package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class UserDetails {

    private String userId;
    private Date blockUntil;
    private String blockReason;

}
