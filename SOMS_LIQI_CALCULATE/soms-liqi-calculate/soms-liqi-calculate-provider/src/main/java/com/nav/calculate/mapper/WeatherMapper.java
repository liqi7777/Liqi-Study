package com.nav.calculate.mapper;

import com.nav.calculate.config.datasources.DataSourceNames;
import com.nav.calculate.config.datasources.annotation.DataSource;
import com.nav.calculate.entity.DTO.WeatherEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface WeatherMapper {
    @DataSource(name = DataSourceNames.SECOND)
    Integer addWeather(WeatherEntity weatherEntity);

    @DataSource(name = DataSourceNames.SECOND)
    List<WeatherEntity> pageWeather(@Param("pageSize") Integer pageSize, @Param("offset") Integer offset);

    @DataSource(name = DataSourceNames.SECOND)
    Integer deleteWeather(@Param("startTime") String startTime, @Param("endTime") String endTime);
}
