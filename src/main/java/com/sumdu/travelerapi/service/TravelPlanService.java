package com.sumdu.travelerapi.service;

import com.sumdu.travelerapi.model.TravelPlan;
import com.sumdu.travelerapi.repository.TravelPlanRepository;
import com.sumdu.travelerapi.sharding.ShardExecutor;
import com.sumdu.travelerapi.sharding.ShardResolver;
import com.sumdu.travelerapi.model.Location;
import com.sumdu.travelerapi.repository.LocationRepository;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

@Service
public class TravelPlanService {

    private final TravelPlanRepository travelPlanRepository;
    private final ShardExecutor shardExecutor;
    private final LocationRepository locationRepository;

    public TravelPlanService(
            TravelPlanRepository travelPlanRepository,
            ShardExecutor shardExecutor,
            LocationRepository locationRepository
    ) {
        this.travelPlanRepository = travelPlanRepository;
        this.shardExecutor = shardExecutor;
        this.locationRepository = locationRepository;
    }

    public TravelPlan createPlan(TravelPlan plan) {

        UUID id = UUID.randomUUID();
        plan.setId(id);

        // Версию назначает Hibernate
        plan.setVersion(null);

        String shard = ShardResolver.resolve(id);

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

                    result.ifPresent(plan ->
                            plan.getLocations().size()
                    );

                    return result;
                }
        );
    }

    public Optional<TravelPlan> updatePlan(
            UUID id,
            TravelPlan updatedPlan
    ) {

        String shard = ShardResolver.resolve(id);

        return shardExecutor.execute(
                shard,
                () -> {

                    Optional<TravelPlan> optionalPlan =
                            travelPlanRepository.findById(id);

                    if (optionalPlan.isEmpty()) {
                        return Optional.empty();
                    }

                    TravelPlan existingPlan = optionalPlan.get();

                    // Проверяем optimistic locking
                    if (!updatedPlan.getVersion()
                            .equals(existingPlan.getVersion())) {

                        throw new ObjectOptimisticLockingFailureException(
                                TravelPlan.class,
                                id
                        );
                    }

                    existingPlan.setTitle(updatedPlan.getTitle());

                    if (updatedPlan.getDescription() != null) {
                        existingPlan.setDescription(
                                updatedPlan.getDescription()
                        );
                    }

                    if (updatedPlan.getStartDate() != null) {
                        existingPlan.setStartDate(
                                updatedPlan.getStartDate()
                        );
                    }

                    if (updatedPlan.getEndDate() != null) {
                        existingPlan.setEndDate(
                                updatedPlan.getEndDate()
                        );
                    }

                    if (updatedPlan.getBudget() != null) {
                        existingPlan.setBudget(
                                updatedPlan.getBudget()
                        );
                    }

                    if (updatedPlan.getCurrency() != null) {
                        existingPlan.setCurrency(
                                updatedPlan.getCurrency()
                        );
                    }

                    if (updatedPlan.getIsPublic() != null) {
                        existingPlan.setIsPublic(
                                updatedPlan.getIsPublic()
                        );
                    }

                    if (!existingPlan.isDateRangeValid()) {
                        throw new IllegalArgumentException(
                                "End date cannot be before start date"
                        );
                    }

                    TravelPlan savedPlan =
                            travelPlanRepository.saveAndFlush(
                                    existingPlan
                            );

                    // Загружаем locations до закрытия транзакции
                    savedPlan.getLocations().size();

                    return Optional.of(savedPlan);
                }
        );
    }

    public boolean deletePlan(UUID id) {

        String shard = ShardResolver.resolve(id);

        return shardExecutor.execute(
                shard,
                () -> {
                    Optional<TravelPlan> optionalPlan =
                            travelPlanRepository.findById(id);

                    if (optionalPlan.isEmpty()) {
                        return false;
                    }

                    travelPlanRepository.delete(optionalPlan.get());
                    travelPlanRepository.flush();

                    return true;
                }
        );
    }

    public Optional<Location> addLocationToPlan(
            UUID planId,
            Location location
    ) {
        String shard = ShardResolver.resolve(planId);

        return shardExecutor.execute(
                shard,
                () -> {
                    Optional<TravelPlan> optionalPlan =
                            travelPlanRepository.findById(planId);

                    if (optionalPlan.isEmpty()) {
                        return Optional.empty();
                    }

                    TravelPlan plan = optionalPlan.get();

                    location.setTravelPlan(plan);

                    int nextOrder = (int)
                            locationRepository.countByTravelPlan_Id(planId) + 1;

                    location.setVisitOrder(nextOrder);

                    Location saved =
                            locationRepository.saveAndFlush(location);

                    return Optional.of(saved);
                }
        );
    }

    public List<TravelPlan> getAllPlans() {

        List<TravelPlan> allPlans = new ArrayList<>();

        for (int i = 0; i < 16; i++) {

            String shard = "db_" + Integer.toHexString(i);

            List<TravelPlan> shardPlans = shardExecutor.execute(
                    shard,
                    () -> {
                        List<TravelPlan> plans =
                                travelPlanRepository.findAll();

                        // Загружаем locations внутри транзакции
                        for (TravelPlan plan : plans) {
                            plan.getLocations().size();
                        }

                        return plans;
                    }
            );

            allPlans.addAll(shardPlans);
        }

        return allPlans;
    }
}