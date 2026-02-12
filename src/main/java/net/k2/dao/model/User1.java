package net.k2.dao.model;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class User1 implements Serializable {
    private int id;
    private int server;
    private int mainId;
    private String username;
    private String cp;
    private int avatar;
    private String name;
    private int level;
    private int vip;
    private int vipExp;
    private Date dateCreated;
    private int gem;
    private String gameChannel;
}
