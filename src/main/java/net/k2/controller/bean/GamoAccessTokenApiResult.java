package net.k2.controller.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class GamoAccessTokenApiResult {
    @JsonProperty("Code")
    private int code;
    @JsonProperty("Message")
    private String message;
    @JsonProperty("Data")
    private GamoUser user;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GamoUser {
        @JsonProperty("CustomerID")
        private String userId;
        @JsonProperty("UserName")
        private String username;
        @JsonProperty("Email")
        private String email;
    }
}
