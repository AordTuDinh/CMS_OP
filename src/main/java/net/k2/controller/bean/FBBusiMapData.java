package net.k2.controller.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FBBusiMapData {

    private long id;
    private Map<String, String> app;

}
