package com.nav.calculate.iotdbSession;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * @author liqi
 * create  2024/6/14 3:23 下午
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@IotTableName("weather")
public class WeatherDataDTO implements Recordable, Serializable {

    @IotTableField(ignore = true)
    private static final long serialVersionUID = 262337569007870269L;
    /**
     * 固定对应Time字段
     */
    @IotTableField(ignore = true, timeFlag = true)
    private Long timestamp;

    /**
     * 采样时间时间戳
     */
    private Long samplingTime;

    /**
     * 采样时间字符
     */
    private String samplingTimeStr;

    /**
     * 城市编码
     */
    private Long cityKey;

    /**
     * 城市
     */
    private String city;

    /**
     * 温度 ℃
     */
    private Float temperature;

    /**
     * 湿度 %
     */
    private Float humidity;

    /**
     * pm10
     */
    private Float pm10;

    /**
     * pm10
     */
    private Float pm25;

    /**
     * 空气质量
     */
    private String quality;

    /**
     * 天气描述
     */
    private String remark;

    @Override
    public Long getRecordableTime() {
        return this.timestamp;
    }


}
