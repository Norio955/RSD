package com.sumdu.travelerapi.tools;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShardSqlCli {

    public static void main(String[] args) throws Exception {

        if (args.length != 1) {
            System.err.println(
                    "Usage: ShardSqlCli <sql-file>"
            );
            System.exit(1);
        }

        String sql = Files.readString(Path.of(args[0]));

        if (sql.isBlank()) {
            throw new IllegalArgumentException(
                    "SQL file is empty"
            );
        }

        ObjectMapper mapper = new ObjectMapper();

        Map<String, String> mapping = mapper.readValue(
                Path.of("db/sharding/mapping.json").toFile(),
                new TypeReference<Map<String, String>>() {}
        );

        String user = System.getenv("SHARD_DB_USER");
        String password = System.getenv("SHARD_DB_PASSWORD");

        if (user == null || password == null) {
            throw new IllegalStateException(
                    "Database credentials are missing"
            );
        }

        List<Connection> connections = new ArrayList<>();

        try {
            for (int i = 0; i < 16; i++) {

                String shard = "db_" + Integer.toHexString(i);
                String url = mapping.get(shard);

                if (url == null) {
                    throw new IllegalStateException(
                            "Missing mapping for " + shard
                    );
                }

                String server = String.format(
                        "postgres_%02d", i / 4
                );

                int port = 5540 + i / 4;

                url = url.replace(
                        server + ":5432",
                        "127.0.0.1:" + port
                );

                Connection connection =
                        DriverManager.getConnection(
                                url, user, password
                        );

                connection.setAutoCommit(false);
                connections.add(connection);

                System.out.println(
                        "Connected to " + shard
                );
            }

            for (Connection connection : connections) {
                try (Statement statement =
                             connection.createStatement()) {
                    statement.execute(sql);
                }
            }

            System.out.println(
                    "SQL executed successfully on all 16 shards"
            );

            for (Connection connection : connections) {
                connection.commit();
            }

            System.out.println(
                    "All 16 transactions committed"
            );

        } catch (Exception e) {

            for (Connection connection : connections) {
                try {
                    connection.rollback();
                } catch (Exception ignored) {
                }
            }

            throw e;

        } finally {

            for (Connection connection : connections) {
                try {
                    connection.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}