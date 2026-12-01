package com.nav.calculate.iotdbSession;

import cn.hutool.core.util.StrUtil;
import com.nav.calculate.utils.DataConvertUtils;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;


@NoArgsConstructor
public class IotWrapperAnalysis {

    private static final String SPACE = " ";
    private static final String AND = " and ";
    private static final String WHERE = "where";

    public static String analysisQueryToSql(IotWrapper wrapper, String tableName) {
        StringBuilder builder = new StringBuilder();
        String sql = "";
        builder.append("select * from ").append(tableName).append(SPACE);
        if (!CollectionUtils.isEmpty(wrapper.getParams()) || !CollectionUtils.isEmpty(wrapper.getGt())
                || !CollectionUtils.isEmpty(wrapper.getLt())) {
            builder.append(WHERE).append(SPACE);
            if (!CollectionUtils.isEmpty(wrapper.getParams())) {
                wrapper.getParams().forEach((k, v) -> {
                    builder.append(k).append(" = ").append(castData(v)).append(SPACE).append(AND);
                });
            }
            if (!CollectionUtils.isEmpty(wrapper.getGt())) {
                wrapper.getGt().forEach((k, v) -> {
                    builder.append(k).append(" > ").append(castData(v)).append(SPACE).append(AND);
                });
            }
            if (!CollectionUtils.isEmpty(wrapper.getLt())) {
                wrapper.getLt().forEach((k, v) -> {
                    builder.append(k).append(" < ").append(castData(v)).append(SPACE).append(AND);
                });
            }
            sql = builder.substring(0, builder.lastIndexOf(AND));
        } else {
            sql = builder.toString();
        }
        return sql;
    }

    public static String analysisLambdaQueryToSql(IotDbQueryWrapper iotDbQueryWrapper, String tableName) {
        StringBuilder builder = new StringBuilder();
        String sql = "";
        sql = builder.append("select * from ").append(tableName).append(SPACE).append(WHERE).append(SPACE).append(iotDbQueryWrapper.getSqlSegment()).toString();
        return sql;
    }

    private static String castData(Object o) {
        Object s = o instanceof String ? ("'" + (String) o + "'") : o;
        return DataConvertUtils.convertDataType(s);
    }

    ;

}
