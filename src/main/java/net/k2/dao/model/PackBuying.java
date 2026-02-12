package net.k2.dao.model;

import lombok.Data;

import java.io.Serializable;

@Data
public class PackBuying implements Serializable {
    private int id; // counter: start from 0
    private String item;
    private int total;
    private int quantity;
    private int price;
    private int vipExp;

    private int userId;
    private int eventId;

    private String data;

    private String iapProductId;
}
