package com.sumdu.travelerapi.service;

import com.sumdu.travelerapi.model.Location;
import com.sumdu.travelerapi.repository.LocationRepository;
import com.sumdu.travelerapi.sharding.ShardExecutor;
import com.sumdu.travelerapi.sharding.ShardResolver;

import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class LocationService {

    private final LocationRepository locationRepository;
    private final ShardExecutor shardExecutor;

    public LocationService(
            LocationRepository locationRepository,
            ShardExecutor shardExecutor
    ) {
        this.locationRepository = locationRepository;
        this.shardExecutor = shardExecutor;
    }

    public Optional<Location> updateLocation(
            UUID planId,
            UUID locationId,
            Location updatedLocation
    ) {
        String shard = ShardResolver.resolve(planId);

        return shardExecutor.execute(shard, () -> {

            Optional<Location> result =
                    locationRepository.findById(locationId);

            if (result.isEmpty()) {
                return Optional.empty();
            }

            Location existing = result.get();

            // Проверяем принадлежность указанному плану
            if (!existing.getTravelPlan().getId().equals(planId)) {
                return Optional.empty();
            }

            // Проверяем optimistic locking
            if (!updatedLocation.getVersion()
                    .equals(existing.getVersion())) {

                throw new ObjectOptimisticLockingFailureException(
                        Location.class,
                        locationId
                );
            }

            if (updatedLocation.getName() != null) {
                existing.setName(updatedLocation.getName());
            }

            if (updatedLocation.getAddress() != null) {
                existing.setAddress(updatedLocation.getAddress());
            }

            if (updatedLocation.getLatitude() != null) {
                existing.setLatitude(updatedLocation.getLatitude());
            }

            if (updatedLocation.getLongitude() != null) {
                existing.setLongitude(updatedLocation.getLongitude());
            }

            if (updatedLocation.getArrivalDate() != null) {
                existing.setArrivalDate(updatedLocation.getArrivalDate());
            }

            if (updatedLocation.getDepartureDate() != null) {
                existing.setDepartureDate(updatedLocation.getDepartureDate());
            }

            if (updatedLocation.getBudget() != null) {
                existing.setBudget(updatedLocation.getBudget());
            }

            if (updatedLocation.getNotes() != null) {
                existing.setNotes(updatedLocation.getNotes());
            }

            if (!existing.isTimeRangeValid()) {
                throw new IllegalArgumentException(
                        "Departure before arrival"
                );
            }

            Location saved =
                    locationRepository.saveAndFlush(existing);

            return Optional.of(saved);
        });
    }

    public boolean deleteLocation(
            UUID planId,
            UUID locationId
    ) {
        String shard = ShardResolver.resolve(planId);

        return shardExecutor.execute(shard, () -> {

            Optional<Location> result =
                    locationRepository.findById(locationId);

            if (result.isEmpty()) {
                return false;
            }

            Location location = result.get();

            if (!location.getTravelPlan().getId().equals(planId)) {
                return false;
            }

            locationRepository.delete(location);
            locationRepository.flush();

            return true;
        });
    }
}