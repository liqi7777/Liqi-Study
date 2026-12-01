package com.nav.calculate.service;


import com.nav.calculate.entity.DTO.VehiclePositionDTO;
import org.apache.kafka.clients.consumer.ConsumerRecord;

public interface KafkaConsumerService {

    void consumeMessage01(ConsumerRecord<String, VehiclePositionDTO> consumerRecord);

    void consumeMessage02(VehiclePositionDTO vehiclePositionDTO);

    void consumeMessage03(ConsumerRecord<String, VehiclePositionDTO> consumerRecord);


}
