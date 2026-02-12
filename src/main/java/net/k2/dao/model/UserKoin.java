package net.k2.dao.model;

import lombok.Data;

@Data
public class UserKoin {
    private int serverId;
    private String username;
    private int koin;           // added
    private int koinInit;       // added
    private int vip;
}
