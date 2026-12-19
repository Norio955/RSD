package com.sumdu.travelerapi.config;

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
    public DataSource dataSource() {

        Map<Object, Object> dataSources = new HashMap<>();

        for (int i = 0; i < 16; i++) {
            String hex = Integer.toHexString(i);
            String shard = "db_" + hex;

            int port = 5432 + (i / 4);

            String url = "jdbc:postgresql://localhost:"
                    + port + "/" + shard;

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

        // Запрещаем переключение на случайную базу.
        routingDataSource.setLenientFallback(false);

        routingDataSource.afterPropertiesSet();

        return routingDataSource;
    }
}