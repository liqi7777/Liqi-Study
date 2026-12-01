package com.nav.calculate.iotdbSession;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.lang.func.Func1;
import cn.hutool.core.map.WeakConcurrentMap;
import cn.hutool.core.util.ReflectUtil;

import java.io.Serializable;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.Field;

/**
 * @author liqi
 * create  2024/6/20 3:03 下午
 */
public class IotDbLambdaUtil {

    private static final WeakConcurrentMap<String, SerializedLambda> cache = new WeakConcurrentMap();

    private static SerializedLambda _resolve(Serializable func) {
        return (SerializedLambda) cache.computeIfAbsent(func.getClass().getName(), (key) -> {
            return (SerializedLambda) ReflectUtil.invoke(func, "writeReplace", new Object[0]);
        });
    }

    public static <T> SerializedLambda resolve(Func1<T, ?> func) {
        return _resolve(func);
    }

    public static <P> String getMethodName(Func1<P, ?> func) {
        return resolve(func).getImplMethodName();
    }

    public static <T> String getFieldName(String method) throws IllegalArgumentException {
        return BeanUtil.getFieldName(method);
    }

    public static <T> String getFieldName(Func1<T, ?> func) {
        SerializedLambda serializedLambda = resolve(func);
        String implClass = serializedLambda.getImplClass().replace('/', '.');
        String fieldName = getFieldName(serializedLambda.getImplMethodName());
        try {
            Class<?> clazz = Class.forName(implClass);
            Field field = clazz.getDeclaredField(fieldName);
            IotTableField annotation = field.getAnnotation(IotTableField.class);
            if (annotation != null) {
                if (annotation.timeFlag()) {
                    return "time";
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return fieldName;
    }

    public static void main(String[] args) {
        String fieldName = IotDbLambdaUtil.getFieldName(WeatherDataDTO::getTimestamp);
        System.out.println(fieldName);
    }

}
