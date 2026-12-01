package com.nav.calculate.service.impl;

import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import com.nav.calculate.mapper.IecsMapRegionMapper;
import com.nav.calculate.entity.PO.IecsMapRegion;
import com.nav.calculate.service.IecsMapRegionService;

/**
 * @author liqi
 * create  2024/6/12 9:37 下午
 */
@Service
public class IecsMapRegionServiceImpl implements IecsMapRegionService {

    @Resource
    private IecsMapRegionMapper iecsMapRegionMapper;

    @Override
    public int deleteByPrimaryKey(Integer resionId) {
        return iecsMapRegionMapper.deleteByPrimaryKey(resionId);
    }

    @Override
    public int insert(IecsMapRegion record) {
        return iecsMapRegionMapper.insert(record);
    }

    @Override
    public int insertSelective(IecsMapRegion record) {
        return iecsMapRegionMapper.insertSelective(record);
    }

    @Override
    public IecsMapRegion selectByPrimaryKey(Integer resionId) {
        return iecsMapRegionMapper.selectByPrimaryKey(resionId);
    }

    @Override
    public int updateByPrimaryKeySelective(IecsMapRegion record) {
        return iecsMapRegionMapper.updateByPrimaryKeySelective(record);
    }

    @Override
    public int updateByPrimaryKey(IecsMapRegion record) {
        return iecsMapRegionMapper.updateByPrimaryKey(record);
    }

}
