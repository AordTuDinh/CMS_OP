package net.k2.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EventXmasGifts implements Serializable {
    private Sock[] socks;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Sock {
        private boolean bought;
        private int notReceivedDays;
        private boolean received;
        private String rewardToday;
    }

    @Data
    public static class SockStatus {
        @JsonProperty("b")
        boolean bought = false;
        @JsonProperty("rd")
        int receivedDays = 0;
        @JsonProperty("lrr")
        String lastReceivedReward;
    }
}
