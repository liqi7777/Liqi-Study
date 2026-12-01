package com.nav.calculate.entity.DTO;

import lombok.Data;

@Data
public class VehiclePositionDTO implements java.io.Serializable {

    private static final long serialVersionUID = -2041370723257948954L;

    private String topic;
    private String vehicleId;
    private String longitude;
    private String latitude;
    private Long timestamp;

}
