package com.sumdu.travelerapi.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
        name = "locations",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"travel_plan_id", "visit_order"}
                )
        }
)
@Getter
@Setter
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "travel_plan_id", nullable = false)
    @JsonIgnore
    private TravelPlan travelPlan;

    @JsonProperty("travel_plan_id")
    public UUID getTravelPlanId() {
        return travelPlan != null ? travelPlan.getId() : null;
    }

    @NotBlank(message = "Name cannot be blank")
    @Size(max = 200, message = "Name must not exceed 200 characters")
    @Column(nullable = false, length = 200)
    private String name;

    private OffsetDateTime arrivalDate;
    private OffsetDateTime departureDate;

    private Integer visitOrder;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details", columnDefinition = "jsonb")
    @JsonIgnore
    private Map<String, Object> details = new HashMap<>();

    // Read-only access to JSONB data
    private Map<String, Object> detailsMap() {
        return details == null ? Map.of() : details;
    }

    // Copy-on-write to ensure Hibernate detects changes
    private Map<String, Object> mutableDetails() {
        return details == null
                ? new HashMap<>()
                : new HashMap<>(details);
    }

    private BigDecimal toDecimal(Object value) {
        return value == null
                ? null
                : new BigDecimal(value.toString());
    }

    private void setCoordinate(String key, BigDecimal value) {
        Map<String, Object> updated = mutableDetails();
        Map<String, Object> coords = new HashMap<>();

        Object existing = updated.get("coordinates");

        if (existing instanceof Map<?, ?> map) {
            map.forEach((k, v) ->
                    coords.put(k.toString(), v)
            );
        }

        coords.put(key, value);
        updated.put("coordinates", coords);
        details = updated;
    }

    @JsonProperty("address")
    public String getAddress() {
        Object value = detailsMap().get("address");
        return value == null ? null : value.toString();
    }

    @JsonProperty("address")
    public void setAddress(String address) {
        Map<String, Object> updated = mutableDetails();
        updated.put("address", address);
        details = updated;
    }

    @JsonProperty("latitude")
    @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
    public BigDecimal getLatitude() {
        Object value = detailsMap().get("coordinates");

        if (!(value instanceof Map<?, ?> map)) {
            return null;
        }

        return toDecimal(map.get("latitude"));
    }

    @JsonProperty("latitude")
    public void setLatitude(BigDecimal latitude) {
        setCoordinate("latitude", latitude);
    }

    @JsonProperty("longitude")
    @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
    public BigDecimal getLongitude() {
        Object value = detailsMap().get("coordinates");

        if (!(value instanceof Map<?, ?> map)) {
            return null;
        }

        return toDecimal(map.get("longitude"));
    }

    @JsonProperty("longitude")
    public void setLongitude(BigDecimal longitude) {
        setCoordinate("longitude", longitude);
    }

    @JsonProperty("budget")
    @DecimalMin(value = "0.0", message = "Budget cannot be negative")
    public BigDecimal getBudget() {
        return toDecimal(detailsMap().get("budget"));
    }

    @JsonProperty("budget")
    public void setBudget(BigDecimal budget) {
        Map<String, Object> updated = mutableDetails();

        if (budget != null) {
            budget = budget.setScale(
                    Math.max(2, budget.scale())
            );
        }

        updated.put("budget", budget);
        details = updated;
    }

    @JsonProperty("notes")
    public String getNotes() {
        Object value = detailsMap().get("notes");
        return value == null ? null : value.toString();
    }

    @JsonProperty("notes")
    public void setNotes(String notes) {
        Map<String, Object> updated = mutableDetails();
        updated.put("notes", notes);
        details = updated;
    }

    @AssertTrue(message = "Departure date cannot be before arrival date")
    @JsonIgnore
    public boolean isTimeRangeValid() {
        if (arrivalDate == null || departureDate == null) {
            return true;
        }

        return !departureDate.isBefore(arrivalDate);
    }
}