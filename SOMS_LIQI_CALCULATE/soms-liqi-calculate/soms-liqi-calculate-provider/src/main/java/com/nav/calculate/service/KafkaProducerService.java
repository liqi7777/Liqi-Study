package com.nav.calculate.service;


public interface KafkaProducerService {

    void sendMessage01(String topic, Object o);

    void sendMessage02(String topic, Object o);

}
