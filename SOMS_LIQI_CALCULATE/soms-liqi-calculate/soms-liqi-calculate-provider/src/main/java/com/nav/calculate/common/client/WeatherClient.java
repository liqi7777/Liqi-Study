package com.nav.calculate.common.client;

import com.alibaba.fastjson.JSONObject;
import com.dtflys.forest.annotation.Get;

public interface WeatherClient {

    /**
     * 根据城市代码获取城市天气情况
     */
    @Get("http://t.weather.itboy.net/api/weather/city/{0}")
    JSONObject getCityWeatherInfo(Long cityKey);
}
