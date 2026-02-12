package net.k2.controller.bean;

import lombok.Data;

@Data
public class PubNap {

    private final int type;
    private final int userId;
    private final String username;
    private final String message;
    private final int money;
    private final int gold;
    private final int goldInit;
    private final int totalGold;
    private final int totalGoldInit;
    private final String cp;
    private final boolean firstNap;

}
