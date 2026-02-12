package net.k2.controller.bean;

import lombok.Data;

@Data
public class MessageNap extends Message {

    private int gem;
    private int gemBefore;
    private int gemAfter;

}
