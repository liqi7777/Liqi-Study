package com.nav.calculate.iotdbSession;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class Record {
    private String deviceId;
    private long time;
    private List<String> measurements;
    private List<String> values;

}
