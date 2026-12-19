package com.sumdu.travelerapi.controller;

import com.sumdu.travelerapi.model.Location;
import com.sumdu.travelerapi.model.TravelPlan;
import com.sumdu.travelerapi.repository.LocationRepository;
import com.sumdu.travelerapi.repository.TravelPlanRepository;
import com.sumdu.travelerapi.service.TravelPlanService;
import com.sumdu.travelerapi.service.LocationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/travel-plans")
public class TravelPlanController {

    private final TravelPlanRepository travelPlanRepository;
    private final LocationRepository locationRepository;
    private final TravelPlanService travelPlanService;
    private final LocationService locationService;

    public TravelPlanController(
            TravelPlanRepository travelPlanRepository,
            LocationRepository locationRepository,
            TravelPlanService travelPlanService,
            LocationService locationService
    ) {
        this.travelPlanRepository = travelPlanRepository;
        this.locationRepository = locationRepository;
        this.travelPlanService = travelPlanService;
        this.locationService = locationService;
    }

    @GetMapping
    public ResponseEntity<List<TravelPlan>> getAllPlans() {

        List<TravelPlan> plans = travelPlanService.getAllPlans();

        return ResponseEntity.ok(plans);
    }

    @PostMapping
    public ResponseEntity<?> createPlan(
            @Valid @RequestBody TravelPlan plan
    ) {
        TravelPlan savedPlan =
                travelPlanService.createPlan(plan);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(savedPlan);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPlanById(
            @PathVariable UUID id
    ) {
        Optional<TravelPlan> optionalPlan =
                travelPlanService.getPlanById(id);

        if (optionalPlan.isEmpty()) {
            return errorResponse(
                    HttpStatus.NOT_FOUND,
                    "Travel plan not found"
            );
        }

        return ResponseEntity.ok(optionalPlan.get());
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updatePlan(
            @PathVariable UUID id,
            @Valid @RequestBody TravelPlan updatedPlan
    ) {

        if (updatedPlan.getVersion() == null ||
                updatedPlan.getVersion() < 0) {

            return errorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Validation error: Version is required and must be non-negative"
            );
        }

        try {
            Optional<TravelPlan> result =
                    travelPlanService.updatePlan(id, updatedPlan);

            if (result.isEmpty()) {
                return errorResponse(
                        HttpStatus.NOT_FOUND,
                        "Travel plan not found"
                );
            }

            return ResponseEntity.ok(result.get());

        } catch (ObjectOptimisticLockingFailureException ex) {

            return errorResponse(
                    HttpStatus.CONFLICT,
                    "Conflict: Travel plan was modified by another user"
            );

        } catch (IllegalArgumentException ex) {

            return errorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Validation error: " + ex.getMessage()
            );
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePlan(
            @PathVariable UUID id
    ) {
        boolean deleted = travelPlanService.deletePlan(id);

        if (!deleted) {
            return errorResponse(
                    HttpStatus.NOT_FOUND,
                    "Travel plan not found"
            );
        }

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/locations")
    public ResponseEntity<?> addLocationToPlan(
            @PathVariable UUID id,
            @Valid @RequestBody Location location
    ) {
        Optional<Location> result =
                travelPlanService.addLocationToPlan(id, location);

        if (result.isEmpty()) {
            return errorResponse(
                    HttpStatus.NOT_FOUND,
                    "Travel plan not found"
            );
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(result.get());
    }

    @PutMapping("/{planId}/locations/{locationId}")
    public ResponseEntity<?> updateLocation(
            @PathVariable UUID planId,
            @PathVariable UUID locationId,
            @Valid @RequestBody Location updatedLocation
    ) {
        if (updatedLocation.getVersion() == null ||
                updatedLocation.getVersion() < 0) {
            return errorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Validation error: Version is required and must be non-negative"
            );
        }

        try {
            Optional<Location> result =
                    locationService.updateLocation(
                            planId,
                            locationId,
                            updatedLocation
                    );

            if (result.isEmpty()) {
                return errorResponse(
                        HttpStatus.NOT_FOUND,
                        "Location not found in this travel plan"
                );
            }

            return ResponseEntity.ok(result.get());

        } catch (ObjectOptimisticLockingFailureException ex) {
            return errorResponse(
                    HttpStatus.CONFLICT,
                    "Conflict: Location was modified by another user"
            );

        } catch (IllegalArgumentException ex) {
            return errorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Validation error: " + ex.getMessage()
            );
        }
    }

    @DeleteMapping("/{planId}/locations/{locationId}")
    public ResponseEntity<?> deleteLocation(
            @PathVariable UUID planId,
            @PathVariable UUID locationId
    ) {
        boolean deleted =
                locationService.deleteLocation(planId, locationId);

        if (!deleted) {
            return errorResponse(
                    HttpStatus.NOT_FOUND,
                    "Location not found in this travel plan"
            );
        }

        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<Map<String, String>> errorResponse(
            HttpStatus status,
            String message
    ) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);

        return ResponseEntity
                .status(status)
                .body(error);
    }
}