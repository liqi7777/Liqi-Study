package com.nav.calculate.interceptor.kafka;

import com.nav.calculate.entity.DTO.VehiclePositionDTO;
import org.apache.kafka.clients.producer.ProducerInterceptor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.poi.ss.formula.functions.T;

import java.util.Map;

/**
 * @author liqi
 * create  2024/6/28 10:47 上午
 */
public class TimeStampInterceptor implements ProducerInterceptor<String, Object> {
    @Override
    public ProducerRecord<String, Object> onSend(ProducerRecord<String, Object> record) {
        Object value = record.value();
        VehiclePositionDTO vehiclePositionDTO = (VehiclePositionDTO) value;
        if (value instanceof VehiclePositionDTO) {
            if (vehiclePositionDTO.getTimestamp() == null || vehiclePositionDTO.getTimestamp().equals(0L)) {
                vehiclePositionDTO.setTimestamp(System.currentTimeMillis());
            }
            return new ProducerRecord(record.topic(), record.partition(), record.timestamp(),
                    record.key(), vehiclePositionDTO, record.headers());
        }
        return record;
    }

    @Override
    public void onAcknowledgement(RecordMetadata metadata, Exception exception) {
        // 在消息发送后执行逻辑


    }

    @Override
    public void close() {
        // 在拦截器关闭时执行逻辑

    }

    @Override
    public void configure(Map<String, ?> configs) {
        // 在拦截器初始化时执行逻辑

    }
}
