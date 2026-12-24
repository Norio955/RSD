package com.sumdu.travelerapi.config;

import com.sumdu.travelerapi.sharding.ShardMappingLoader;
import com.sumdu.travelerapi.sharding.ShardRoutingDataSource;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.metrics.micrometer.MicrometerMetricsTrackerFactory;

import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class ShardingDataSourceConfig {

    @Value("${sharding.username}")
    private String username;

    @Value("${sharding.password}")
    private String password;

    @Bean
    @Primary
    public DataSource dataSource(
            ShardMappingLoader mappingLoader,
            MeterRegistry meterRegistry
    ) {
        Map<Object, Object> dataSources = new HashMap<>();

        MicrometerMetricsTrackerFactory metricsFactory =
                new MicrometerMetricsTrackerFactory(meterRegistry);

        for (Map.Entry<String, String> entry :
                mappingLoader.getMapping().entrySet()) {

            String shard = entry.getKey();
            String url = entry.getValue();

            HikariDataSource hikari = new HikariDataSource();

            hikari.setPoolName("pool-" + shard);
            hikari.setJdbcUrl(url);
            hikari.setUsername(username);
            hikari.setPassword(password);
            hikari.setDriverClassName("org.postgresql.Driver");

            hikari.setMaximumPoolSize(5);
            hikari.setMinimumIdle(0);
            hikari.setConnectionTimeout(5000);

            // Register this shard's pool with Micrometer
            hikari.setMetricsTrackerFactory(metricsFactory);

            dataSources.put(shard, hikari);
        }

        ShardRoutingDataSource routingDataSource =
                new ShardRoutingDataSource();

        routingDataSource.setTargetDataSources(dataSources);
        routingDataSource.setLenientFallback(false);
        routingDataSource.afterPropertiesSet();

        return routingDataSource;
    }
}