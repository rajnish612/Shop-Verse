package com.server.server.service;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.server.dto.ProductSearchState;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class ProductSearchStateService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String KEY_PREFIX = "ai:product-search:";

    private static final Duration TTL = Duration.ofMinutes(30);

    public void saveSearchState(
            String conversationId,
            ProductSearchState state) {

        try {
            String key = KEY_PREFIX + conversationId;

            String value = objectMapper.writeValueAsString(state);

            redisTemplate.opsForValue()
                    .set(key, value, TTL);

        } catch (JsonProcessingException e) {
            throw new RuntimeException(
                    "Failed to serialize product search state", e);
        }
    }

    public ProductSearchState getSearchState(String conversationId) {

        String key = KEY_PREFIX + conversationId;

        String value = redisTemplate.opsForValue()
                .get(key);

        if (value == null) {
            return null;
        }

        try {
            return objectMapper.readValue(
                    value,
                    ProductSearchState.class
            );
        } catch (JsonProcessingException e) {
            throw new RuntimeException(
                    "Failed to deserialize product search state", e);
        }
    }

    public void deleteSearchState(String conversationId) {
        redisTemplate.delete(KEY_PREFIX + conversationId);
    }
}