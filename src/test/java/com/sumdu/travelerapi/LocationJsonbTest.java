package com.sumdu.travelerapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LocationJsonbTest {

    @Test
    void jsonRoundTripShouldPreserveMapEquality() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        mapper.enable(
                DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS
        );

        Map<String, Object> coordinates = new HashMap<>();
        coordinates.put("latitude", new BigDecimal("50.45"));
        coordinates.put("longitude", new BigDecimal("30.52"));

        Map<String, Object> original = new HashMap<>();
        original.put("address", "Diagnostic Address");
        original.put("coordinates", coordinates);
        original.put("budget", new BigDecimal("100.00"));
        original.put("notes", "Diagnostic");

        String json = mapper.writeValueAsString(original);

        @SuppressWarnings("unchecked")
        Map<String, Object> restored =
                mapper.readValue(json, Map.class);

        System.out.println("Original: " + original);
        System.out.println("Restored: " + restored);
        System.out.println("Original budget type: "
                + original.get("budget").getClass().getName());
        System.out.println("Restored budget type: "
                + restored.get("budget").getClass().getName());
        System.out.println("Maps equal: " + original.equals(restored));

        assertEquals(original, restored);
    }

    @Test
    void defaultJacksonCanChangeNumericTypes() throws Exception {
        ObjectMapper mapper = new ObjectMapper();

        Map<String, Object> coordinates = new HashMap<>();
        coordinates.put("latitude", new BigDecimal("50.45"));
        coordinates.put("longitude", new BigDecimal("30.52"));

        Map<String, Object> original = new HashMap<>();
        original.put("address", "Diagnostic Address");
        original.put("coordinates", coordinates);
        original.put("budget", new BigDecimal("100.00"));
        original.put("notes", "Diagnostic");

        String json = mapper.writeValueAsString(original);

        @SuppressWarnings("unchecked")
        Map<String, Object> restored =
                mapper.readValue(json, Map.class);

        System.out.println("Default Jackson original: " + original);
        System.out.println("Default Jackson restored: " + restored);
        System.out.println("Original budget type: "
                + original.get("budget").getClass().getName());
        System.out.println("Restored budget type: "
                + restored.get("budget").getClass().getName());
        System.out.println("Default maps equal: "
                + original.equals(restored));

        assertNotEquals(original, restored);
    }
}