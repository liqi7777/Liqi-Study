package com.nav.calculate.service.impl;

import cn.hutool.core.exceptions.ExceptionUtil;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nav.calculate.entity.DTO.VehiclePositionDTO;
import com.nav.calculate.service.SessionPoolService;
import lombok.extern.slf4j.Slf4j;
import org.apache.iotdb.rpc.IoTDBConnectionException;
import org.apache.iotdb.rpc.StatementExecutionException;
import org.apache.iotdb.session.pool.SessionPool;
import org.apache.iotdb.tsfile.file.metadata.enums.TSDataType;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * @author liqi
 * create  2024/5/29 9:45 上午
 */
@Service
@Slf4j
public class SessionPoolServiceImpl implements SessionPoolService {

    private final SessionPool sessionPool;


    public SessionPoolServiceImpl(SessionPool sessionPool) {
        this.sessionPool = sessionPool;
    }


    @Override
    public void insertRecord(String tableName, long time, List<String> measurements, List<String> values) {
        log.info("iotdb数据入库：tableName:[{}], measurements:[{}], values:[{}]", tableName, measurements, values);
        try {
            sessionPool.insertRecord(tableName, time, measurements, values);
        } catch (IoTDBConnectionException e) {
            log.error("IotDBSession,insertRecord失败(IoTDBConnectionException): deviceId={}, time={}, measurements={}, values={}, error={}", tableName, time, measurements, values, ExceptionUtil.stacktraceToString(e));
        } catch (StatementExecutionException e) {
            log.error("IotDBSession,insertRecord失败(StatementExecutionException): deviceId={}, time={}, measurements={}, values={}, error={}", tableName, time, measurements, values, ExceptionUtil.stacktraceToString(e));
        }
    }

    @Override
    public void insertVehiclePositionRecord(VehiclePositionDTO vehiclePositionDTO) {
        String tableName = "root.ln.vehilcePosition";
        List<String> iotMeasurements = new ArrayList<>();
        iotMeasurements.add("vehicleId");
        iotMeasurements.add("business_data");
        List<String> iotValues = new ArrayList<>();
        iotValues.add(vehiclePositionDTO.getVehicleId());
        // iotValues.add(String.format("'%s'", JSONObject.toJSONString(vehiclePositionDTO)));
        iotValues.add(JSONObject.toJSONString(vehiclePositionDTO));
        insertRecord(tableName, System.currentTimeMillis(), iotMeasurements, iotValues);
    }
}
