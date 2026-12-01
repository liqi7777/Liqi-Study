package com.nav.calculate.service;


import com.nav.calculate.entity.DTO.WeatherEntity;

import java.util.List;

public interface WeatherService {

    Integer addWeather(WeatherEntity weatherEntity);

    List<WeatherEntity> pageWeather(Integer page, Integer pageSize);

    Integer deleteWeather(String startTime, String endTime);
}
