package com.nav.calculate.service;

import com.nav.calculate.entity.PO.IecsMapRegion;

/**
 * @author liqi
 * create  2024/6/12 9:37 下午
 */
public interface IecsMapRegionService {


    int deleteByPrimaryKey(Integer resionId);

    int insert(IecsMapRegion record);

    int insertSelective(IecsMapRegion record);

    IecsMapRegion selectByPrimaryKey(Integer resionId);

    int updateByPrimaryKeySelective(IecsMapRegion record);

    int updateByPrimaryKey(IecsMapRegion record);

}
