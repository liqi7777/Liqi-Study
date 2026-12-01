package com.nav.calculate.controller;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpStatus;
import com.alibaba.fastjson.JSONObject;
import com.nav.calculate.common.client.WeatherClient;
import com.nav.calculate.entity.DTO.WeatherEntity;
import com.nav.calculate.iotdbSession.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@RestController
@Slf4j
public class IotDbSessionController {

    @Autowired
    private IotDbUtils iotDbUtils;
    @Resource
    private WeatherClient weatherClient;

    @GetMapping("save")
    public Object save() {
        Long cityKey = 101190101L;
        JSONObject rstJson = weatherClient.getCityWeatherInfo(cityKey);
        if (rstJson.getIntValue("status") == 200) {
            String time = rstJson.getString("time");
            DateTime dateTime = DateUtil.parse(time, DatePattern.NORM_DATETIME_PATTERN);
            JSONObject weatherData = rstJson.getJSONObject("data");
            String humidity = weatherData.getString("shidu");
            if (StrUtil.contains(humidity, "%")) {
                humidity = StrUtil.removeAll(humidity, "%");
            }
            WeatherDataDTO weatherDataDTO = WeatherDataDTO.builder()
                    .samplingTime(dateTime.getTime())
                    .samplingTimeStr(time)
                    .city("'" + rstJson.getJSONObject("cityInfo").getString("city") + "'")
                    .cityKey(cityKey)
                    .temperature(weatherData.getFloat("wendu"))
                    .humidity(NumberUtil.parseFloat(humidity))
                    .pm10(weatherData.getFloat("pm10"))
                    .pm25(weatherData.getFloat("pm25"))
                    .quality("'" + weatherData.getString("quality") + "'")
                    .remark("'" + weatherData.getString("ganmao") + "'")
                    .build();
            iotDbUtils.insertDataToIot(Collections.singletonList(weatherDataDTO));
        } else {
            log.error("定时调用API获取天气情况，返回失败结果：{}", rstJson);
        }
        return HttpStatus.HTTP_OK + "";
    }

    @GetMapping("get01")
    public Object get01() {
        IotWrapper wrapper = new IotWrapper();
        // wrapper.eq("pm25", 9.0);
        // wrapper.gt("pm25", 34.0);
        wrapper.lt("pm25", 34.0);
        wrapper.eq("city", "南京市");
        List<Recordable> list = iotDbUtils.queryDataToIot(WeatherDataDTO.class, wrapper);
        return list;
    }

    @GetMapping("get02")
    public Object get02() {
        IotDbQueryWrapper<WeatherDataDTO> iotDbQueryWrapper = new IotDbQueryWrapper();
        iotDbQueryWrapper
                .lt(WeatherDataDTO::getPm25, 34.0)
                .and()
                .eq(WeatherDataDTO::getCity, "南京市").
                page(1, 2);
        iotDbUtils.queryDataToIot(WeatherDataDTO.class, iotDbQueryWrapper);
        List<Recordable> list = iotDbUtils.queryDataToIot(WeatherDataDTO.class, iotDbQueryWrapper);
        return list;
    }

}
