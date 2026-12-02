package com.kafka.redis.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kafka.redis.entity.Employee;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.*;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.Duration;

@Configuration
@EnableCaching
public class RedisConfig {

  @Value("${app.cache.employee-ttl:10m}")
  private Duration employeeCacheTtl;

  @Bean
  public CacheManager cacheManager(
      RedisConnectionFactory connectionFactory,
      Jackson2ObjectMapperBuilder builder) {

    ObjectMapper objectMapper = builder.build();

    Jackson2JsonRedisSerializer<Employee> serializer =
        new Jackson2JsonRedisSerializer<>(
            objectMapper,
            Employee.class
        );

    RedisCacheConfiguration config =
        RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(employeeCacheTtl)
            .disableCachingNullValues()
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair
                    .fromSerializer(
                        new StringRedisSerializer()
                    )
            )
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair
                    .fromSerializer(serializer)
            );

    return RedisCacheManager.builder(connectionFactory)
        .cacheDefaults(config)
        .transactionAware()
        .build();
  }
}

