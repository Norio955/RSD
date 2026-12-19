package com.sumdu.travelerapi.sharding;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

public class ShardRoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        String shard = ShardContext.get();

        if (shard == null) {
            throw new IllegalStateException(
                    "Shard is not selected before database access"
            );
        }

        return shard;
    }
}