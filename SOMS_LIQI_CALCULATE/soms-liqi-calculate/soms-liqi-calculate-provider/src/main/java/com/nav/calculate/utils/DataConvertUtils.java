package com.nav.calculate.utils;

import cn.hutool.core.date.DateUtil;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;


public class DataConvertUtils {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Map<Class<?>, Function<Object, String>> typeToStringMap = new HashMap<>();

    static {
        typeToStringMap.put(String.class, o -> (String) o);
        typeToStringMap.put(BigDecimal.class, o -> o.toString());
        typeToStringMap.put(Date.class, o -> DateUtil.format((Date) o, DATE_FORMATTER));
        typeToStringMap.put(Integer.class, o -> o.toString());
        typeToStringMap.put(Long.class, o -> o.toString());
        typeToStringMap.put(Float.class, o -> o.toString());
        typeToStringMap.put(Double.class, o -> o.toString());

    }

    public static <T> String convertDataType(T o) {
        if (o == null) {
            return null;
        }
        Function<Object, String> converter = typeToStringMap.get(o.getClass());
        return converter != null ? converter.apply(o) : null;
    }
}
