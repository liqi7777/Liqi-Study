package com.nav.calculate.iotdbSession;

import java.lang.annotation.*;

@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})
public @interface IotTableName {

    /**
     * 实体对应的表名
     */
    String value() default "";

}