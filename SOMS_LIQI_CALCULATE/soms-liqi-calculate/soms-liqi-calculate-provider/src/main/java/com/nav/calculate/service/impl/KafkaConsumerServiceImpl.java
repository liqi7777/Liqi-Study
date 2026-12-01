package com.nav.calculate.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nav.calculate.entity.DTO.VehiclePositionDTO;
import com.nav.calculate.service.KafkaConsumerService;
import com.nav.calculate.service.SessionPoolService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;


/**
 * @author liqi
 * create  2024/5/28 4:16 下午
 */
@Service
@Retryable
@Slf4j
public class KafkaConsumerServiceImpl implements KafkaConsumerService {

    private final List<String> topics;
    private final String concurrency;
    private final SessionPoolService sessionPoolService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    public KafkaConsumerServiceImpl(@Qualifier("truckStringTopic") List<String> topics,
                                    @Qualifier("truckConcurrency") String concurrency,
                                    SessionPoolService sessionPoolService) {
        this.topics = topics;
        this.concurrency = concurrency;
        this.sessionPoolService = sessionPoolService;

    }

    // @KafkaListener(topics = "#{'${kafka.topic.truckNoArr}'.split(',')}", groupId = "KafkaConsumer", concurrency = "2")
    @KafkaListener(topics = "#{kafkaConsumerServiceImpl.getTopics()}",
            groupId = "KafkaConsumer",
            concurrency = "#{kafkaConsumerServiceImpl.getConcurrency()}",
            containerFactory = "kafkaListenerContainerFactory01"
            // properties = {"partition.assignment.strategy=org.apache.kafka.clients.consumer.RoundRobinAssignor"}
    )
    public void consumeMessage01(ConsumerRecord<String, VehiclePositionDTO> consumerRecord) {
        try {
            // VehiclePositionDTO vehiclePositionDTO = objectMapper.readValue(consumerRecord.value(), VehiclePositionDTO.class);
            log.info("[consumeMessage01,线程编号:{}],消费者消费topic:{},partition:{}的消息 -> {}", Thread.currentThread().getId(), consumerRecord.topic(), consumerRecord.partition(), objectMapper.writeValueAsString(consumerRecord.value()));
            //todo 业务处理

            //todo 存入Redis

            //todo 存入iotDb
            sessionPoolService.insertVehiclePositionRecord(consumerRecord.value());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // @KafkaListener(topics = "#{kafkaConsumerServiceImpl.getTopics()}",
    //         groupId = "KafkaConsumer02",
    //         concurrency = "#{kafkaConsumerServiceImpl.getConcurrency()}"
    // )
    @Override
    public void consumeMessage02(VehiclePositionDTO vehiclePositionDTO) {
        try {
            log.info("[线程编号:{}],消费者消费topic:{},partition:{}的消息 -> {}", Thread.currentThread().getId(), vehiclePositionDTO.getTopic(), null, objectMapper.writeValueAsString(vehiclePositionDTO));
            //todo 业务处理

            //todo 存入Redis

            //todo 存入iotDb
            sessionPoolService.insertVehiclePositionRecord(vehiclePositionDTO);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    @KafkaListener(topics = "#{kafkaConsumerServiceImpl.getTopics()}",
            groupId = "KafkaConsumer03",
            concurrency = "#{kafkaConsumerServiceImpl.getConcurrency()}",
            containerFactory = "kafkaListenerContainerFactory02"
    )
    @Override
    public void consumeMessage03(ConsumerRecord<String, VehiclePositionDTO> consumerRecord) {
        try {
            // VehiclePositionDTO vehiclePositionDTO = objectMapper.readValue(consumerRecord.value(), VehiclePositionDTO.class);
            log.info("[consumeMessage03,线程编号:{}],消费者消费topic:{},partition:{}的消息 -> {}", Thread.currentThread().getId(), consumerRecord.topic(), consumerRecord.partition(), objectMapper.writeValueAsString(consumerRecord.value()));
            //todo 业务处理

            //todo 存入Redis

            //todo 存入iotDb
            sessionPoolService.insertVehiclePositionRecord(consumerRecord.value());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public List<String> getTopics() {
        return topics;
    }

    public String getConcurrency() {
        return concurrency;
    }
}
