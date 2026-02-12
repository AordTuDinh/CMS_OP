package net.k2.myg.bean;

import lombok.Data;
import net.k2.Status;

@Data
public class Result {

    private final Status status;
    private final String message;

}
