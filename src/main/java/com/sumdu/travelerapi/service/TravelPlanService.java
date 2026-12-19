package com.sumdu.travelerapi.service;

import com.sumdu.travelerapi.model.TravelPlan;
import com.sumdu.travelerapi.repository.TravelPlanRepository;
import com.sumdu.travelerapi.sharding.ShardExecutor;
import com.sumdu.travelerapi.sharding.ShardResolver;

import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class TravelPlanService {

    private final TravelPlanRepository travelPlanRepository;
    private final ShardExecutor shardExecutor;

    public TravelPlanService(
            TravelPlanRepository travelPlanRepository,
            ShardExecutor shardExecutor
    ) {
        this.travelPlanRepository = travelPlanRepository;
        this.shardExecutor = shardExecutor;
    }

    public TravelPlan createPlan(TravelPlan plan) {

        // Новый UUID создаётся до выбора базы
        UUID id = UUID.randomUUID();
        plan.setId(id);

        // Версией управляет Hibernate
        plan.setVersion(null);

        // Определяем shard по последнему символу UUID
        String shard = ShardResolver.resolve(id);

        // Открываем транзакцию в выбранном shard
        return shardExecutor.execute(
                shard,
                () -> travelPlanRepository.saveAndFlush(plan)
        );
    }

    public Optional<TravelPlan> getPlanById(UUID id) {

        String shard = ShardResolver.resolve(id);

        return shardExecutor.execute(
                shard,
                () -> {
                    Optional<TravelPlan> result =
                            travelPlanRepository.findById(id);

                    result.ifPresent(plan -> {
                        plan.getLocations().size();
                    });

                    return result;
                }
        );
    }
}