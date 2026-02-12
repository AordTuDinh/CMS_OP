package net.k2.controller.bean;

import lombok.Data;

import java.util.Date;

@Data
public class UserInfo {

    private int userId;
    private Date createdOn;
    private String username;
    private String cp;
    private String os;
    private String osVersion;
    private String device;
    private Date lastLogin;
    private String udid;
    private String version;
    private String mobile;
    private String email;
    private String serverIds;
    private String subcp;

}
