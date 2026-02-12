package net.k2.controller.bean;

import lombok.Data;

@Data
public class MessageLoginWeb extends Message {
    private final int userId;
    private final String name;
}
