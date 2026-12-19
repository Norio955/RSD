package com.sumdu.travelerapi.sharding;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

@Component
public class ShardMappingLoader {

    private final Map<String, String> mapping;

    public ShardMappingLoader(
            ObjectMapper objectMapper,
            @Value("${sharding.mapping-file}") String mappingFile,
            @Value("${sharding.host-mode:local}") String hostMode
    ) throws IOException {

        Path path = Path.of(mappingFile);

        try (var input = Files.newInputStream(path)) {
            Map<String, String> loaded = objectMapper.readValue(
                    input,
                    new TypeReference<Map<String, String>>() {}
            );

            if (loaded == null || loaded.size() != 16) {
                throw new IllegalStateException(
                        "Expected exactly 16 shard mappings"
                );
            }

            Map<String, String> result = new HashMap<>();

            for (int i = 0; i < 16; i++) {
                String shard = "db_" + Integer.toHexString(i);
                String url = loaded.get(shard);

                if (url == null || url.isBlank()) {
                    throw new IllegalStateException(
                            "Missing JDBC URL for " + shard
                    );
                }

                if ("local".equals(hostMode)) {
                    String server = String.format(
                            "postgres_%02d",
                            i / 4
                    );

                    int port = 5540 + i / 4;

                    url = url.replace(
                            server + ":5432",
                            "127.0.0.1:" + port
                    );
                } else if (!"docker".equals(hostMode)) {
                    throw new IllegalArgumentException(
                            "Unsupported host mode: " + hostMode
                    );
                }

                result.put(shard, url);
            }

            this.mapping = Map.copyOf(result);
        }
    }

    public Map<String, String> getMapping() {
        return mapping;
    }
}