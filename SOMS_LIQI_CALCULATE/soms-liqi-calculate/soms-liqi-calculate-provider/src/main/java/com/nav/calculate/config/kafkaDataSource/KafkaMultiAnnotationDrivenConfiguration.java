package com.nav.calculate.config.kafkaDataSource;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.kafka.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.KafkaListenerConfigUtils;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.AfterRollbackProcessor;
import org.springframework.kafka.listener.ErrorHandler;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.transaction.KafkaAwareTransactionManager;

/**
 * @author liqi
 * create  2024/6/27 2:17 下午
 */
@Configuration
@ConditionalOnClass(EnableKafka.class)
public class KafkaMultiAnnotationDrivenConfiguration {

    @Bean
    @Primary
    public ConcurrentKafkaMultiListenerContainerFactoryConfigurer kafkaListenerContainerFactoryConfigurer01(@Qualifier("kafkaProperties01") KafkaProperties properties,
                                                                                                            @Qualifier("recordMessageConverter01") ObjectProvider<RecordMessageConverter> messageConverter,
                                                                                                            @Qualifier("kafkaTemplate01") ObjectProvider<KafkaTemplate<Object, Object>> kafkaTemplate,
                                                                                                            @Qualifier("kafkaTransactionManager01") ObjectProvider<KafkaAwareTransactionManager<Object, Object>> kafkaTransactionManager,
                                                                                                            @Qualifier("afterRollbackProcessor01") ObjectProvider<AfterRollbackProcessor<Object, Object>> afterRollbackProcessor,
                                                                                                            @Qualifier("errorHandler01") ObjectProvider<ErrorHandler> errorHandler) {
        ConcurrentKafkaMultiListenerContainerFactoryConfigurer configurer = new ConcurrentKafkaMultiListenerContainerFactoryConfigurer();
        configurer.setKafkaProperties(properties);
        configurer.setMessageConverter(messageConverter.getIfUnique());
        configurer.setReplyTemplate(kafkaTemplate.getIfUnique());
        configurer.setTransactionManager(kafkaTransactionManager.getIfUnique());
        configurer.setErrorHandler(errorHandler.getIfUnique());
        configurer.setAfterRollbackProcessor(afterRollbackProcessor.getIfUnique());
        return configurer;
    }

    @Bean
    @Primary
    public ConcurrentKafkaListenerContainerFactory<?, ?> kafkaListenerContainerFactory01(
            @Qualifier("kafkaListenerContainerFactoryConfigurer01") ConcurrentKafkaMultiListenerContainerFactoryConfigurer configurer,
            @Qualifier("kafkaConsumerFactory01") ObjectProvider<ConsumerFactory<Object, Object>> kafkaConsumerFactory,
            @Qualifier("kafkaProperties01") KafkaProperties properties) {
        ConcurrentKafkaListenerContainerFactory<Object, Object> factory = new ConcurrentKafkaListenerContainerFactory<>();
        configurer.configure(factory, kafkaConsumerFactory
                .getIfAvailable(() -> new DefaultKafkaConsumerFactory<>(properties.buildConsumerProperties())));
        return factory;
    }

    // ===================================== 数据源2配置 =====================================


    @Bean
    public ConcurrentKafkaMultiListenerContainerFactoryConfigurer kafkaListenerContainerFactoryConfigurer02(@Qualifier("kafkaProperties02") KafkaProperties properties,
                                                                                                            @Qualifier("recordMessageConverter02") ObjectProvider<RecordMessageConverter> messageConverter,
                                                                                                            @Qualifier("kafkaTemplate02") ObjectProvider<KafkaTemplate<Object, Object>> kafkaTemplate,
                                                                                                            @Qualifier("kafkaTransactionManager02") ObjectProvider<KafkaAwareTransactionManager<Object, Object>> kafkaTransactionManager,
                                                                                                            @Qualifier("afterRollbackProcessor02") ObjectProvider<AfterRollbackProcessor<Object, Object>> afterRollbackProcessor,
                                                                                                            @Qualifier("errorHandler02") ObjectProvider<ErrorHandler> errorHandler) {
        ConcurrentKafkaMultiListenerContainerFactoryConfigurer configurer = new ConcurrentKafkaMultiListenerContainerFactoryConfigurer();
        configurer.setKafkaProperties(properties);
        configurer.setMessageConverter(messageConverter.getIfUnique());
        configurer.setReplyTemplate(kafkaTemplate.getIfUnique());
        configurer.setTransactionManager(kafkaTransactionManager.getIfUnique());
        configurer.setErrorHandler(errorHandler.getIfUnique());
        configurer.setAfterRollbackProcessor(afterRollbackProcessor.getIfUnique());
        return configurer;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<?, ?> kafkaListenerContainerFactory02(
            @Qualifier("kafkaListenerContainerFactoryConfigurer02") ConcurrentKafkaMultiListenerContainerFactoryConfigurer configurer,
            @Qualifier("kafkaConsumerFactory02") ObjectProvider<ConsumerFactory<Object, Object>> kafkaConsumerFactory,
            @Qualifier("kafkaProperties02") KafkaProperties properties) {
        ConcurrentKafkaListenerContainerFactory<Object, Object> factory = new ConcurrentKafkaListenerContainerFactory<>();
        configurer.configure(factory, kafkaConsumerFactory
                .getIfAvailable(() -> new DefaultKafkaConsumerFactory<>(properties.buildConsumerProperties())));
        return factory;
    }


    @Configuration
    @EnableKafka
    @ConditionalOnMissingBean(name = KafkaListenerConfigUtils.KAFKA_LISTENER_ANNOTATION_PROCESSOR_BEAN_NAME)
    protected static class EnableKafkaConfiguration {

    }


}
