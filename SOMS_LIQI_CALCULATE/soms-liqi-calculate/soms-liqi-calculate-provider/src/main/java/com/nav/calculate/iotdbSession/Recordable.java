package com.nav.calculate.iotdbSession;


import cn.hutool.core.util.ReflectUtil;
import com.nav.calculate.utils.DataConvertUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;


public interface Recordable {

    default Record toRecord() {
        Record record = new Record();
        record.setTime(((getRecordableTime() == null || getRecordableTime() == 0L) ? System.currentTimeMillis() : getRecordableTime()));
        Class aClass = this.getClass();
        IotTableName iotTableName = this.getClass().getAnnotation(IotTableName.class);
        record.setDeviceId(IotEnum.ROOT.getPathPrefix() + IotEnum.SPACE.getPathPrefix() +
                IotEnum.LN.getPathPrefix() + IotEnum.SPACE.getPathPrefix() + iotTableName.value());
        Field[] declaredFields = aClass.getDeclaredFields();
        List<String> measurements = new ArrayList<>();
        List<String> records = new ArrayList<>();
        try {
            for (Field field : declaredFields) {
                IotTableField iotTableField = field.getAnnotation(IotTableField.class);
                if (iotTableField == null || !iotTableField.ignore()) {
                    measurements.add(field.getName());
                    records.add(DataConvertUtils.convertDataType(ReflectUtil.getFieldValue(this, field)));
                }
            }
            record.setMeasurements(measurements);
            record.setValues(records);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return record;
    }

    default Long getRecordableTime() {
        return null;
    }
}
