package com.nav.calculate.config;

import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import lombok.Data;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJsonMessageConverter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
@Data
public class KafkaTopicConfig {

    @Value("${kafka.topic.truckNoArr}")
    String truckTopicArr;

    @Value("${kafka.topic.truckNumPartitions:10}")
    Integer truckTopicPartitionsNum;

    // /**
    //  * JSON消息转换器
    //  */
    // @Bean
    // public RecordMessageConverter jsonConverter() {
    //     return new StringJsonMessageConverter();
    // }

    /**
     * 通过注入一个 NewTopic 类型的 Bean 来创建 topic，如果 topic 已存在，则会忽略。
     */
    @Bean(name = "truckTopic")
    public List<NewTopic> truckTopic() {
        List<NewTopic> newTopics = new ArrayList<>();
        if (StrUtil.isNotBlank(truckTopicArr)) {
            String[] truckTopicArray = truckTopicArr.split(",");
            for (String truckNoTopic : truckTopicArray) {
                newTopics.add(new NewTopic(truckNoTopic, truckTopicPartitionsNum, (short) 0));
            }
        }
        return newTopics;
    }

    @Bean(name = "truckStringTopic")
    public List<String> truckStringTopic() {
        return Lists.newArrayList(Arrays.asList(truckTopicArr.split(",")));
    }

    @Bean(name = "truckConcurrency")
    public String truckConcurrency() {
        return String.valueOf(truckTopicPartitionsNum);
    }


}
