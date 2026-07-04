package com.akbyk;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisClientConfig;
import redis.clients.jedis.UnifiedJedis;

public class Main {

    private static final int RECORD_COUNT = 10000;
    private static final String REDIS_HOST = "rice-illustrious-ship-55446.db.redis.io";
    private static final int REDIS_PORT = 16336;
    private static final String REDIS_USER = "default";

    public static void main(String[] args) {
        ObjectMapper objectMapper = new ObjectMapper();

        String redisPassword = System.getenv("REDIS_PASSWORD");
        if (redisPassword == null || redisPassword.isBlank()) {
            System.err.println("Critical Error: REDIS_PASSWORD environment variable is not set.");
            System.exit(1);
        }

        // Configure the client credentials and connection settings
        JedisClientConfig config = DefaultJedisClientConfig.builder()
                .user(REDIS_USER)
                .password(redisPassword)
                .build();

        // UnifiedJedis manages its own connection pool internally
        try (UnifiedJedis jedis = new UnifiedJedis(new HostAndPort(REDIS_HOST, REDIS_PORT), config)) {

            // Verify connection state
            long pingStart = System.currentTimeMillis();
            String pingResponse = jedis.ping();
            long pingLatency = System.currentTimeMillis() - pingStart;
            System.out.println("Connection status: " + pingResponse + " (Latency: " + pingLatency + "ms)");

            System.out.println("Beginning insertion of " + RECORD_COUNT + " records...");
            long startTime = System.currentTimeMillis();

            // 1. Creation and Insertion Loop
            for (int i = 1; i <= RECORD_COUNT; i++) {
                Person person = new Person(i, "User_" + i, 20 + (i % 40));
                try {
                    String jsonValue = objectMapper.writeValueAsString(person);
                    jedis.set("person:" + i, jsonValue);
                } catch (JsonProcessingException e) {
                    System.err.println("Serialization error at index " + i + ": " + e.getMessage());
                }
            }

            long insertDuration = System.currentTimeMillis() - startTime;
            System.out.println("Insertion phase completed in " + insertDuration + " ms.");

            System.out.println("Beginning retrieval phase...");
            startTime = System.currentTimeMillis();

            // 2. Retrieval Loop
            for (int i = 1; i <= RECORD_COUNT; i++) {
                String retrievedJson = jedis.get("person:" + i);

                if (retrievedJson != null) {
                    try {
                        Person retrievedPerson = objectMapper.readValue(retrievedJson, Person.class);

                        // Output a subset of records to verify structural integrity
                        if (i <= 5 || i == RECORD_COUNT) {
                            System.out.println("Retrieved (ID " + i + "): " + retrievedPerson);
                        }
                    } catch (JsonProcessingException e) {
                        System.err.println("Deserialization error at index " + i + ": " + e.getMessage());
                    }
                }
            }

            long retrievalDuration = System.currentTimeMillis() - startTime;
            System.out.println("Retrieval phase completed in " + retrievalDuration + " ms.");

        } catch (Exception e) {
            System.err.println("Redis connection or execution error: " + e.getMessage());
        }
    }
}