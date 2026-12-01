package com.nav.calculate.service;

import com.nav.calculate.entity.DTO.VehiclePositionDTO;
import org.apache.kafka.clients.consumer.ConsumerRecord;

import java.util.List;

/**
 * @author liqi
 * create  2024/5/29 9:44 上午
 */
public interface SessionPoolService {

    void insertRecord(String tableName, long time, List<String> measurements, List<String> values);

    void insertVehiclePositionRecord(VehiclePositionDTO vehiclePositionDTO);
}
