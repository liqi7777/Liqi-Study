package com.nav.calculate.service.impl;

import com.nav.calculate.service.KafkaProducerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;
import org.springframework.util.concurrent.ListenableFuture;

/**
 * @author liqi
 * create  2024/5/28 3:58 下午
 */
@Service
@Slf4j
public class KafkaProducerServiceImpl implements KafkaProducerService {
    private final KafkaTemplate<String, Object> kafkaTemplate01;
    private final KafkaTemplate<String, Object> kafkaTemplate02;


    public KafkaProducerServiceImpl(@Qualifier("kafkaTemplate01") KafkaTemplate<String, Object> kafkaTemplate01,
                                    @Qualifier("kafkaTemplate02") KafkaTemplate<String, Object> kafkaTemplate02) {
        this.kafkaTemplate01 = kafkaTemplate01;
        this.kafkaTemplate02 = kafkaTemplate02;
    }

    public void sendMessage01(String topic, Object o) {
        ListenableFuture<SendResult<String, Object>> future = kafkaTemplate01.send(topic, o);
        future.addCallback(result -> log.info("生产者成功发送消息到topic:{} partition:{}的消息", result.getRecordMetadata().topic(), result.getRecordMetadata().partition()),
                ex -> log.error("生产者发送消失败，原因：{}", ex.getMessage()));
    }

    @Override
    public void sendMessage02(String topic, Object o) {
        ListenableFuture<SendResult<String, Object>> future = kafkaTemplate02.send(topic, o);
        future.addCallback(result -> log.info("生产者成功发送消息到topic:{} partition:{}的消息", result.getRecordMetadata().topic(), result.getRecordMetadata().partition()),
                ex -> log.error("生产者发送消失败，原因：{}", ex.getMessage()));
    }
}
