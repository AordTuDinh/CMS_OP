package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class User {
    private int id;
    private Date createdOn;
    private String name;
    private String username;
    private String email;
    private int emailActivated;
    private String emailInGame;
    private int emailInGameActivated;
    private String hpass;
    private String cp;
    private String os;
    private String osVersion;
    private String device;
    private Date lastLogin;
    private String lastLoginIp;
    private String udid;
    private String lastUdid;
    private String version;
    private String mobile;
    private String serverIds;
    private String subcp;
    private String info;
    private String regIp;
    private String usernameLink;
    private String hpassLink;
    private String operator;
    private byte foreign;
    private boolean firstUdid;
    private String country;
}
