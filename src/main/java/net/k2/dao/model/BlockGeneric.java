package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class BlockGeneric {

    private String str;
    private int type;
    private Date blockUntil;
    private String blockReason;

}
