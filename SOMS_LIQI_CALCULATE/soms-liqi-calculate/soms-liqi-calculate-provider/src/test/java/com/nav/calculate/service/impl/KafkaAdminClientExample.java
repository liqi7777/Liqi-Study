package com.nav.calculate.service.impl;

import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.KafkaFuture;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutionException;

public class KafkaAdminClientExample {

    public static void main(String[] args) {
        Properties config = new Properties();
        config.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        try (AdminClient adminClient = AdminClient.create(config)) {
            ListConsumerGroupsResult groupsResult = adminClient.listConsumerGroups();
            KafkaFuture<Collection<ConsumerGroupListing>> groupsFuture = groupsResult.all();
            Collection<ConsumerGroupListing> consumerGroups = groupsFuture.get();

            for (ConsumerGroupListing groupListing : consumerGroups) {
                String groupId = groupListing.groupId();
                DescribeConsumerGroupsResult describeResult = adminClient.describeConsumerGroups(Collections.singletonList(groupId));
                Map<String, ConsumerGroupDescription> descriptionMap = describeResult.all().get();
                ConsumerGroupDescription description = descriptionMap.get(groupId);

                System.out.println("Consumer Group: " + groupId);
                description.members().forEach(member -> {
                    System.out.println(" - Member: " + member.consumerId());
                    System.out.println("   Client ID: " + member.clientId());
                    System.out.println("   Host: " + member.host());
                });
            }
        } catch (InterruptedException | ExecutionException e) {
            e.printStackTrace();
        }
    }
}

