package net.k2.dao.model;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class UserMail implements Serializable {
    private int id;
    private int userId;
    private String title;
    private String message;
    private String bonus;
    private int receive;
    private Date dateCreated;
    private String origin;
    private String mailIdx;
    private String titleKey;
    private String messageKey;
}
