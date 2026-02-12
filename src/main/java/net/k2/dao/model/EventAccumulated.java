package net.k2.dao.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventAccumulated implements Serializable {

    protected int userId;
    protected int eventId;
    protected int vipExp;
    protected String iapProductId;

}
