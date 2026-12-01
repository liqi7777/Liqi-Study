package com.nav.calculate.iotdbSession;

import lombok.extern.slf4j.Slf4j;
import org.apache.iotdb.isession.pool.SessionDataSetWrapper;
import org.apache.iotdb.rpc.IoTDBConnectionException;
import org.apache.iotdb.rpc.StatementExecutionException;
import org.apache.iotdb.session.pool.SessionPool;
import org.apache.iotdb.tsfile.file.metadata.enums.CompressionType;
import org.apache.iotdb.tsfile.file.metadata.enums.TSDataType;
import org.apache.iotdb.tsfile.file.metadata.enums.TSEncoding;
import org.apache.iotdb.tsfile.read.common.Field;
import org.apache.iotdb.tsfile.read.common.RowRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.BiFunction;

@Component
@Slf4j
public class IotDbUtils {
    private static final String STORAGE_GROUP_ID = IotEnum.ROOT.getPathPrefix()
            + IotEnum.SPACE.getPathPrefix() + IotEnum.LN.getPathPrefix();
    private static final String SPACE = IotEnum.SPACE.getPathPrefix();
    private static final List<Class<? extends Recordable>> classRecords = new ArrayList<>();
    private static final Map<Class<?>, TSDataType> typeToTSDataTypeMap = new HashMap<>();
    private static final Map<Class<?>, TSEncoding> typeToTSEncodingMap = new HashMap<>();
    private static final Map<String, BiFunction<Class<? extends Recordable>, String, Method>> tSDataTypeFindMethodMap = new HashMap<>();

    @Autowired
    private SessionPool session;
    @Autowired
    private ApplicationArguments arguments;

    static {
        typeToTSDataTypeMap.put(String.class, TSDataType.TEXT);
        typeToTSDataTypeMap.put(Date.class, TSDataType.TEXT);
        typeToTSDataTypeMap.put(BigDecimal.class, TSDataType.DOUBLE);
        typeToTSDataTypeMap.put(Integer.class, TSDataType.INT64);
        typeToTSDataTypeMap.put(Long.class, TSDataType.INT64);

        typeToTSEncodingMap.put(String.class, TSEncoding.PLAIN);
        typeToTSEncodingMap.put(Date.class, TSEncoding.PLAIN);
        typeToTSEncodingMap.put(BigDecimal.class, TSEncoding.RLE);
        typeToTSEncodingMap.put(Integer.class, TSEncoding.RLE);
        typeToTSEncodingMap.put(Long.class, TSEncoding.RLE);

    }

    public void initIotDb() {
        try {
            session.setStorageGroup(STORAGE_GROUP_ID);
            classRecords.forEach(recordable -> {
                IotTableName iotTableName = recordable.getAnnotation(IotTableName.class);
                String tableName = iotTableName.value();
                java.lang.reflect.Field[] fields = recordable.getDeclaredFields();
                for (java.lang.reflect.Field field : fields) {
                    field.setAccessible(true);
                    try {
                        session.createTimeseries(
                                STORAGE_GROUP_ID + SPACE + tableName + SPACE + tableName + SPACE + field.getName(),
                                convertTypeByEntity(field.getType()),
                                convertEncodingByEntity(field.getType()), CompressionType.LZ4);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private List<String> getDeviceIds(List<Record> records) {
        List<String> deviceIds = new ArrayList<String>();
        for (Record record : records) {
            String deviceId = record.getDeviceId();
            deviceIds.add(deviceId);
        }
        return deviceIds;
    }

    private List<Long> getTimes(List<Record> records) {
        List<Long> times = new ArrayList<Long>();
        for (Record record : records) {
            times.add(record.getTime());
        }
        return times;
    }


    private List<List<String>> getMeasurementsList(List<Record> records) {
        List<List<String>> measurementsList = new ArrayList<List<String>>();
        for (Record record : records) {
            measurementsList.add(record.getMeasurements());
        }
        return measurementsList;
    }

    private List<List<String>> getValuesList(List<Record> records) {
        List<List<String>> valuesList = new ArrayList<List<String>>();
        for (Record record : records) {
            valuesList.add(record.getValues());
        }
        return valuesList;
    }

    private TSDataType convertTypeByEntity(Class<?> type) {
        return typeToTSDataTypeMap.getOrDefault(type, TSDataType.TEXT);
    }

    private TSEncoding convertEncodingByEntity(Class<?> type) {
        return typeToTSEncodingMap.getOrDefault(type, TSEncoding.PLAIN);
    }

    public void insertDataToIot(List<? extends Recordable> records) {
        try {
            List<Record> recordsList = recordableToRecord(records);
            session.insertRecords(getDeviceIds(recordsList), getTimes(recordsList), getMeasurementsList(recordsList), getValuesList(recordsList));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<Record> recordableToRecord(List<? extends Recordable> records) {
        List<Record> list = new ArrayList<>();
        for (Recordable recordable : records) {
            list.add(recordable.toRecord());
        }
        return list;
    }

    public List<Recordable> queryDataToIot(Class<? extends Recordable> t, IotWrapper wrapper) {
        SessionDataSetWrapper sessionDataSet = null;
        List<Recordable> records = new ArrayList<>();
        try {
            IotTableName annotation = t.getAnnotation(IotTableName.class);
            String tableName = annotation.value();
            String sql = IotWrapperAnalysis.analysisQueryToSql(wrapper, STORAGE_GROUP_ID + SPACE + tableName);
            log.info("sql:{}", sql);
            sessionDataSet = session.executeQueryStatement(sql);
            handleSessionDataSet(t, sessionDataSet, records);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            sessionDataSet.close();
        }
        return records;
    }

    public List<Recordable> queryDataToIot(Class<? extends Recordable> t, IotDbQueryWrapper iotDbQueryWrapper) {
        SessionDataSetWrapper sessionDataSet = null;
        List<Recordable> records = new ArrayList<>();
        try {
            IotTableName annotation = t.getAnnotation(IotTableName.class);
            String tableName = annotation.value();
            String sql = IotWrapperAnalysis.analysisLambdaQueryToSql(iotDbQueryWrapper, STORAGE_GROUP_ID + SPACE + tableName);
            log.info("sql:{}", sql);
            sessionDataSet = session.executeQueryStatement(sql);
            handleSessionDataSet(t, sessionDataSet, records);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            sessionDataSet.close();
        }
        return records;
    }

    private void handleSessionDataSet(Class<? extends Recordable> t, SessionDataSetWrapper sessionDataSet, List<Recordable> records) throws IoTDBConnectionException, StatementExecutionException, InstantiationException, IllegalAccessException {
        int fetchSize = sessionDataSet.getBatchSize();
        List<String> columnNames = sessionDataSet.getColumnNames();
        List<String> columnTypes = sessionDataSet.getColumnTypes();
        if (fetchSize > 0) {
            Map<String, Method> methodCache = new HashMap<>();
            while (sessionDataSet.hasNext()) {
                Recordable recordable = t.newInstance();
                RowRecord next = sessionDataSet.next();
                long timestamp = next.getTimestamp();
                queryDataToIotFillTime(recordable, timestamp);
                List<Field> fields = next.getFields();
                for (int i = 0; i < fields.size(); i++) {
                    String columName = columnNames.get(i + 1);
                    String colum = columName.substring(columName.lastIndexOf(".") + 1);
                    String fileName = colum.substring(0, 1).toUpperCase() + colum.substring(1);
                    String columnType = columnTypes.get(i + 1);
                    Field field = fields.get(i);
                    String methodName = "set" + fileName;
                    Method method = methodCache.computeIfAbsent(methodName + "_" + columnType, key -> {
                        try {
                            if (TSDataType.TEXT.toString().equals(columnType)) {
                                return t.getMethod(methodName, String.class);
                            } else if (TSDataType.FLOAT.toString().equals(columnType)) {
                                return t.getMethod(methodName, Float.class);
                            } else if (TSDataType.DOUBLE.toString().equals(columnType)) {
                                return t.getMethod(methodName, Double.class);
                            } else if (TSDataType.INT64.toString().equals(columnType) || TSDataType.INT32.toString().equals(columnType)) {
                                return t.getMethod(methodName, Long.class);
                            } else {
                                return null;
                            }
                        } catch (Exception e) {
                            throw new RuntimeException("No such method: " + methodName, e);
                        }
                    });
                    if (method != null) {
                        try {
                            if (TSDataType.TEXT.toString().equals(columnType)) {
                                method.invoke(recordable, field.getStringValue());
                            } else if (TSDataType.FLOAT.toString().equals(columnType)) {
                                method.invoke(recordable, Float.valueOf(field.getFloatV()));
                            } else if (TSDataType.DOUBLE.toString().equals(columnType)) {
                                method.invoke(recordable, Double.valueOf(field.getDoubleV()));
                            } else if (TSDataType.INT64.toString().equals(columnType) || TSDataType.INT32.toString().equals(columnType)) {
                                method.invoke(recordable, Long.valueOf(field.getLongV()));
                            }
                        } catch (IllegalAccessException | InvocationTargetException e) {
                            throw new RuntimeException("Failed to invoke method: " + methodName, e);
                        }
                    }
                }
                records.add(recordable);
            }
        }
    }

    private void queryDataToIotFillTime(Recordable recordable, long timestamp) throws IllegalAccessException {
        java.lang.reflect.Field[] fields = recordable.getClass().getDeclaredFields();
        for (java.lang.reflect.Field field : fields) {
            if (field.isAnnotationPresent(IotTableField.class)) {
                IotTableField iotTableField = field.getAnnotation(IotTableField.class);
                if (iotTableField.timeFlag()) {
                    field.setAccessible(true);
                    field.set(recordable, timestamp);
                }
            }
        }
    }

}
