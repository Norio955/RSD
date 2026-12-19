package com.sumdu.travelerapi.sharding;

import java.util.UUID;

public final class ShardResolver {

    private ShardResolver() {
    }

    public static String resolve(UUID id) {
        String value = id.toString();
        char last = value.charAt(value.length() - 1);
        return "db_" + last;
    }
}