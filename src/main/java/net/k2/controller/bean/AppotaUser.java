package net.k2.controller.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AppotaUser {

    private boolean status;
    private int errorCode;
    private String message;
    private Map<String, String> data;

}
