package com.nav.calculate.iotdbSession;

import java.lang.annotation.*;

/**
 * @author liqi
 * create  2024/6/19 1:53 下午
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.ANNOTATION_TYPE})
public @interface IotTableField {

    boolean ignore() default false;

    boolean timeFlag() default false;

}
