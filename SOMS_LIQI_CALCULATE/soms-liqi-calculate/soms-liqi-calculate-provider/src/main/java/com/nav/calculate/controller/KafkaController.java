package com.nav.calculate.controller;

import com.nav.calculate.entity.DTO.VehiclePositionDTO;
import com.nav.calculate.service.KafkaProducerService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/kafka")
public class KafkaController {
    private final KafkaProducerService kafkaProducerService;

    KafkaController(KafkaProducerService kafkaProducerService) {
        this.kafkaProducerService = kafkaProducerService;
    }

    @PostMapping("/send01")
    public void sendMessageToKafkaTopic01(@RequestBody VehiclePositionDTO vehiclePositionDTO) {
        this.kafkaProducerService.sendMessage01(vehiclePositionDTO.getTopic(), vehiclePositionDTO);
    }

    @PostMapping("/send02")
    public void sendMessageToKafkaTopic02(@RequestBody VehiclePositionDTO vehiclePositionDTO) {
        this.kafkaProducerService.sendMessage02(vehiclePositionDTO.getTopic(), vehiclePositionDTO);
    }
}
