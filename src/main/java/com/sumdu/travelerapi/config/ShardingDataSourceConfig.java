package com.sumdu.travelerapi.config;

import com.sumdu.travelerapi.sharding.ShardMappingLoader;
import com.sumdu.travelerapi.sharding.ShardRoutingDataSource;
import com.zaxxer.hikari.HikariDataSource;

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
            ShardMappingLoader mappingLoader
    ) {
        Map<Object, Object> dataSources = new HashMap<>();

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