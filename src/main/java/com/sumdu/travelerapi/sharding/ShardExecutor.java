package com.sumdu.travelerapi.sharding;

import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

@Component
public class ShardExecutor {

    private final TransactionTemplate transactionTemplate;

    public ShardExecutor(PlatformTransactionManager transactionManager) {
        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    public <T> T execute(String shard, Supplier<T> operation) {

        if (ShardContext.get() != null) {
            throw new IllegalStateException(
                    "Nested shard execution is not supported"
            );
        }

        ShardContext.set(shard);

        try {
            return transactionTemplate.execute(status -> operation.get());
        } finally {
            ShardContext.clear();
        }
    }
}