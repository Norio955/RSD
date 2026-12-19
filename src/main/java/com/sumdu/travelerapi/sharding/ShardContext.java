package com.sumdu.travelerapi.sharding;

public final class ShardContext {

    private static final ThreadLocal<String> CURRENT_SHARD =
            new ThreadLocal<>();

    private ShardContext() {
    }

    public static void set(String shard) {
        if (shard == null || !shard.matches("db_[0-9a-f]")) {
            throw new IllegalArgumentException(
                    "Invalid shard: " + shard
            );
        }

        CURRENT_SHARD.set(shard);
    }

    public static String get() {
        return CURRENT_SHARD.get();
    }

    public static void clear() {
        CURRENT_SHARD.remove();
    }
}