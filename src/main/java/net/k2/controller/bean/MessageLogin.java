package net.k2.controller.bean;

import lombok.Data;

@Data
public class MessageLogin extends Message {

    private final String sessionId;
    private final String username;
    private Config.Server[] servers;
    private String latestVersion;
    private boolean forceUpdate;
    private int showUpdate; //  0: hide update window
    //                          1: show - can bypass (forceUpdate=false)
    //                          2: show - can't bypass (forceUpdate=true)
    private String latestVersionUrl;
    //private boolean paymentEnabled;
    private String cp;
    private String udid;
    private String ip;
    private String usernameLink;
    private String mobile;
    private String email;
    private int emailActivated;
    private String emailInGame;
    private int emailInGameActivated;
    private Config.TopupUrl[] topUrls;

    private int level;

    private String apiEventListUrl;
    private String apiEventRoot;

    private String notice;
    private String notices;
}
