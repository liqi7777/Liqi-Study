package com.nav.calculate.mapper;

import com.nav.calculate.config.datasources.DataSourceNames;
import com.nav.calculate.config.datasources.annotation.DataSource;
import com.nav.calculate.entity.PO.IecsMapRegion;

/**
 * @author liqi
 * create  2024/6/12 9:37 下午
 */
@DataSource(name = DataSourceNames.FIRST)
public interface IecsMapRegionMapper {
    int deleteByPrimaryKey(Integer resionId);

    int insert(IecsMapRegion record);

    int insertSelective(IecsMapRegion record);

    IecsMapRegion selectByPrimaryKey(Integer resionId);

    int updateByPrimaryKeySelective(IecsMapRegion record);

    int updateByPrimaryKey(IecsMapRegion record);
}