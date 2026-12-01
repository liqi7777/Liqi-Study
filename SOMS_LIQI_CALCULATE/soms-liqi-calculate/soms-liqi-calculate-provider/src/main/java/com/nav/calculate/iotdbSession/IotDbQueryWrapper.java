package com.nav.calculate.iotdbSession;

import cn.hutool.core.lang.func.Func1;
import cn.hutool.core.lang.func.LambdaUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.nav.calculate.utils.DataConvertUtils;

import java.util.function.Function;

/**
 * @author liqi
 * create  2024/6/20 1:38 下午
 */
public class IotDbQueryWrapper<T> {

    private StringBuilder conditions;

    private Integer page;
    private Integer size;


    public IotDbQueryWrapper() {
        conditions = new StringBuilder();
    }

    public IotDbQueryWrapper<T> eq(Func1<T, ?> column, Object value) {
        String fieldName = IotDbLambdaUtil.getFieldName(column);
        value = value instanceof String ? ("'" + (String) value + "'") : value;
        conditions.append(fieldName).append(" = ").append(value).append(" ");
        return this;
    }

    public IotDbQueryWrapper<T> gt(Func1<T, ?> column, Object value) {
        String fieldName = IotDbLambdaUtil.getFieldName(column);
        conditions.append(fieldName).append(" > ").append(value).append(" ");
        return this;
    }

    public IotDbQueryWrapper<T> lt(Func1<T, ?> column, Object value) {
        String fieldName = IotDbLambdaUtil.getFieldName(column);
        conditions.append(fieldName).append(" < ").append(value).append(" ");
        return this;
    }

    public IotDbQueryWrapper<T> ge(Func1<T, ?> column, Object value) {
        String fieldName = IotDbLambdaUtil.getFieldName(column);
        conditions.append(fieldName).append(" >= ").append(value).append(" ");
        return this;
    }

    public IotDbQueryWrapper<T> le(Func1<T, ?> column, Object value) {
        String fieldName = IotDbLambdaUtil.getFieldName(column);
        conditions.append(fieldName).append(" <= ").append(value).append(" ");
        return this;
    }

    public IotDbQueryWrapper<T> and() {
        conditions.append(" and ");
        return this;
    }

    public IotDbQueryWrapper<T> or() {
        conditions.append(" or ");
        return this;
    }

    public IotDbQueryWrapper<T> page(Integer page, Integer size) {
        this.page = page;
        this.size = size;
        return this;
    }

    public String getSqlSegment() {
        String sql = conditions.toString().trim();
        if (page != null && size != null) {
            int offset = (page - 1) * size;
            sql += " limit " + size + " offset " + offset;
        }
        return sql;
    }


    public static void main(String[] args) {
        IotDbQueryWrapper<WeatherDataDTO> queryWrapper = new IotDbQueryWrapper<>();
        queryWrapper.eq(WeatherDataDTO::getCity, "上海").and().eq(WeatherDataDTO::getHumidity, 10);
        String sqlSegment = queryWrapper.getSqlSegment();
        System.out.println(sqlSegment);
    }

}
