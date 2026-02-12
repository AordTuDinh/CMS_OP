package net.k2.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.io.Serializable;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EventMetadata implements Serializable {
    private String reward;
    private String thresholds;
    private String subEvents;

    private String items;
}
