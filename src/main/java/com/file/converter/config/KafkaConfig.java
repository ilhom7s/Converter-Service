package com.file.converter.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;


@Configuration
public class KafkaConfig {
    @Value("${app.kafka.topics.convert-requests}")
    private String convertFileTopicName;

    @Value("${app.kafka.convert-success-result}")
    private String convertSuccessTopicName;
    @Value("${app.kafka.topic-config.topic-partitions}")
    private int partitions;
    @Value("${app.kafka.topic-config.partitions-replicas}")
    private int replicas;

    @Bean
    public NewTopic convertFiles(){
        return TopicBuilder.name(convertFileTopicName)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
    @Bean
    public NewTopic convertSuccessTopic(){
        return TopicBuilder.name(convertSuccessTopicName)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }

}
