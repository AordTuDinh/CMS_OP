package net.k2.dao.model;

import lombok.Data;

import java.util.Date;

@Data
public class MonthlyCardReceived {

    private int id;
    private int userId;
    private int cardType;
    private Date dateCreated;

}
