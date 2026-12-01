/*
 * Copyright 2012-2019 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.nav.calculate.config.kafkaDataSource;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties.Jaas;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.*;
import org.springframework.kafka.security.jaas.KafkaJaasLoginModuleInitializer;
import org.springframework.kafka.support.LoggingProducerListener;
import org.springframework.kafka.support.ProducerListener;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.transaction.KafkaTransactionManager;

import java.io.IOException;


@Configuration
@ConditionalOnClass(KafkaTemplate.class)
@EnableConfigurationProperties(KafkaProperties.class)
@Import({KafkaMultiAnnotationDrivenConfiguration.class})
public class KafkaMultiAutoConfiguration {

    private final RecordMessageConverter messageConverter;

    @ConfigurationProperties(prefix = "spring.kafka")
    @Primary
    @Bean
    public KafkaProperties kafkaProperties01() {
        return new KafkaProperties();
    }

    @ConfigurationProperties(prefix = "spring.kafka.second")
    @Bean
    public KafkaProperties kafkaProperties02() {
        return new KafkaProperties();
    }

    public KafkaMultiAutoConfiguration(ObjectProvider<RecordMessageConverter> messageConverter) {
        this.messageConverter = messageConverter.getIfUnique();
    }

    @Bean
    @Primary
    public ProducerFactory<?, ?> kafkaProducerFactory01(@Qualifier("kafkaProperties01") KafkaProperties kafkaProperties) {
        DefaultKafkaProducerFactory<?, ?> factory = new DefaultKafkaProducerFactory<>(
                kafkaProperties.buildProducerProperties());
        String transactionIdPrefix = kafkaProperties.getProducer().getTransactionIdPrefix();
        if (transactionIdPrefix != null) {
            factory.setTransactionIdPrefix(transactionIdPrefix);
        }
        return factory;
    }

    @Bean
    @Primary
    public ConsumerFactory<?, ?> kafkaConsumerFactory01(@Qualifier("kafkaProperties01") KafkaProperties kafkaProperties) {
        return new DefaultKafkaConsumerFactory<>(kafkaProperties.buildConsumerProperties());
    }

    @Bean
    @Primary
    public ProducerListener<Object, Object> kafkaProducerListener01() {
        return new LoggingProducerListener<>();
    }

    @Bean
    @Primary
    public KafkaTemplate<?, ?> kafkaTemplate01(
            @Qualifier("kafkaProperties01") KafkaProperties kafkaProperties,
            @Qualifier("kafkaProducerFactory01") ProducerFactory<Object, Object> kafkaProducerFactory,
            @Qualifier("kafkaProducerListener01") ProducerListener<Object, Object> kafkaProducerListener) {
        KafkaTemplate<Object, Object> kafkaTemplate = new KafkaTemplate<>(kafkaProducerFactory);
        if (this.messageConverter != null) {
            kafkaTemplate.setMessageConverter(this.messageConverter);
        }
        kafkaTemplate.setProducerListener(kafkaProducerListener);
        kafkaTemplate.setDefaultTopic(kafkaProperties.getTemplate().getDefaultTopic());
        return kafkaTemplate;
    }

    @Bean
    @Primary
    @ConditionalOnProperty(name = "spring.kafka.producer.transaction-id-prefix")
    public KafkaTransactionManager<?, ?> kafkaTransactionManager01(@Qualifier("kafkaProducerFactory01") ProducerFactory<?, ?> producerFactory) {
        return new KafkaTransactionManager<>(producerFactory);
    }

    @Bean
    @Primary
    @ConditionalOnProperty(name = "spring.kafka.jaas.enabled")
    public KafkaJaasLoginModuleInitializer kafkaJaasInitializer01(@Qualifier("kafkaProperties01") KafkaProperties kafkaProperties) throws IOException {
        KafkaJaasLoginModuleInitializer jaas = new KafkaJaasLoginModuleInitializer();
        Jaas jaasProperties = kafkaProperties.getJaas();
        if (jaasProperties.getControlFlag() != null) {
            jaas.setControlFlag(jaasProperties.getControlFlag());
        }
        if (jaasProperties.getLoginModule() != null) {
            jaas.setLoginModule(jaasProperties.getLoginModule());
        }
        jaas.setOptions(jaasProperties.getOptions());
        return jaas;
    }

    @Bean
    @Primary
    public KafkaAdmin kafkaAdmin(@Qualifier("kafkaProperties01") KafkaProperties kafkaProperties) {
        KafkaAdmin kafkaAdmin = new KafkaAdmin(kafkaProperties.buildAdminProperties());
        kafkaAdmin.setFatalIfBrokerNotAvailable(kafkaProperties.getAdmin().isFailFast());
        return kafkaAdmin;
    }


    // ===================================== 数据源2配置 =====================================


    @Bean
    public ProducerFactory<?, ?> kafkaProducerFactory02(@Qualifier("kafkaProperties02") KafkaProperties kafkaProperties) {
        DefaultKafkaProducerFactory<?, ?> factory = new DefaultKafkaProducerFactory<>(
                kafkaProperties.buildProducerProperties());
        String transactionIdPrefix = kafkaProperties.getProducer().getTransactionIdPrefix();
        if (transactionIdPrefix != null) {
            factory.setTransactionIdPrefix(transactionIdPrefix);
        }
        return factory;
    }

    @Bean
    public ConsumerFactory<?, ?> kafkaConsumerFactory02(@Qualifier("kafkaProperties02") KafkaProperties kafkaProperties) {
        return new DefaultKafkaConsumerFactory<>(kafkaProperties.buildConsumerProperties());
    }

    @Bean
    public ProducerListener<Object, Object> kafkaProducerListener02() {
        return new LoggingProducerListener<>();
    }

    @Bean
    public KafkaTemplate<?, ?> kafkaTemplate02(
            @Qualifier("kafkaProperties02") KafkaProperties kafkaProperties,
            @Qualifier("kafkaProducerFactory02") ProducerFactory<Object, Object> kafkaProducerFactory,
            @Qualifier("kafkaProducerListener02") ProducerListener<Object, Object> kafkaProducerListener) {
        KafkaTemplate<Object, Object> kafkaTemplate = new KafkaTemplate<>(kafkaProducerFactory);
        if (this.messageConverter != null) {
            kafkaTemplate.setMessageConverter(this.messageConverter);
        }
        kafkaTemplate.setProducerListener(kafkaProducerListener);
        kafkaTemplate.setDefaultTopic(kafkaProperties.getTemplate().getDefaultTopic());
        return kafkaTemplate;
    }

    @Bean
    @ConditionalOnProperty(name = "spring.kafka.second.producer.transaction-id-prefix")
    public KafkaTransactionManager<?, ?> kafkaTransactionManager02(@Qualifier("kafkaProducerFactory02") ProducerFactory<?, ?> producerFactory) {
        return new KafkaTransactionManager<>(producerFactory);
    }

    @Bean
    @ConditionalOnProperty(name = "spring.kafka.second.jaas.enabled")
    public KafkaJaasLoginModuleInitializer kafkaJaasInitializer02(@Qualifier("kafkaProperties02") KafkaProperties kafkaProperties) throws IOException {
        KafkaJaasLoginModuleInitializer jaas = new KafkaJaasLoginModuleInitializer();
        Jaas jaasProperties = kafkaProperties.getJaas();
        if (jaasProperties.getControlFlag() != null) {
            jaas.setControlFlag(jaasProperties.getControlFlag());
        }
        if (jaasProperties.getLoginModule() != null) {
            jaas.setLoginModule(jaasProperties.getLoginModule());
        }
        jaas.setOptions(jaasProperties.getOptions());
        return jaas;
    }

    @Bean
    public KafkaAdmin kafkaAdmin02(@Qualifier("kafkaProperties02") KafkaProperties kafkaProperties) {
        KafkaAdmin kafkaAdmin = new KafkaAdmin(kafkaProperties.buildAdminProperties());
        kafkaAdmin.setFatalIfBrokerNotAvailable(kafkaProperties.getAdmin().isFailFast());
        return kafkaAdmin;
    }


}
