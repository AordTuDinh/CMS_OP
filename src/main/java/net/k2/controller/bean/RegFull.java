package net.k2.controller.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RegFull {

    private String id;
    private String email;
    private String dob;
    private String name;

}
