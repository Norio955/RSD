package com.sumdu.travelerapi.sharding;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@Component
public class ShardMappingLoader {

    private final Map<String, String> mapping;

    public ShardMappingLoader(
            @Value("${sharding.registry.url}") String registryUrl,
            @Value("${sharding.username}") String username,
            @Value("${sharding.password}") String password
    ) throws SQLException {

        Map<String, String> loaded = new HashMap<>();

        String sql = """
                SELECT shard_key, jdbc_url
                FROM public.shard_mapping
                ORDER BY shard_key
                """;

        try (Connection connection =
                     DriverManager.getConnection(
                             registryUrl, username, password);
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                String shard = result.getString("shard_key");
                String url = result.getString("jdbc_url");

                if (loaded.putIfAbsent(shard, url) != null) {
                    throw new IllegalStateException(
                            "Duplicate shard: " + shard
                    );
                }
            }
        }

        if (loaded.size() != 16) {
            throw new IllegalStateException(
                    "Expected 16 shards, found " + loaded.size()
            );
        }

        for (int i = 0; i < 16; i++) {
            String shard = "db_" + Integer.toHexString(i);

            if (!loaded.containsKey(shard)
                    || loaded.get(shard).isBlank()) {
                throw new IllegalStateException(
                        "Missing mapping for " + shard
                );
            }
        }

        this.mapping = Map.copyOf(loaded);

        System.out.println(
                "Shard registry loaded successfully: 16 mappings"
        );
    }

    public Map<String, String> getMapping() {
        return mapping;
    }
}