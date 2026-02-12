package net.k2.controller.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class GosuUser {
    @JsonProperty("UserID")
    private String userId;
    @JsonProperty("UserName")
    private String username;
    @JsonProperty("FullName")
    private String fullName;
    @JsonProperty("Email")
    private String email;
}
