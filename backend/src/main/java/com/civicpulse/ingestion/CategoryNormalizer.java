package com.civicpulse.ingestion;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Normalizes raw incident category labels or phrases into canonical CivicPulse category codes.
 */
@Component
public class CategoryNormalizer {

    private static final Map<String, String> EXACT_SYNONYMS = Map.ofEntries(
            Map.entry("POTHOLE", "POTHOLE"),
            Map.entry("POTHOLES", "POTHOLE"),
            Map.entry("HOLE IN ROAD", "POTHOLE"),
            Map.entry("ROAD POTHOLE", "POTHOLE"),
            Map.entry("ROAD CAVITY", "POTHOLE"),
            Map.entry("ROAD_DAMAGE", "ROAD_DAMAGE"),
            Map.entry("DAMAGED ROAD", "ROAD_DAMAGE"),
            Map.entry("ROAD DAMAGE", "ROAD_DAMAGE"),
            Map.entry("CRACKED ROAD", "ROAD_DAMAGE"),
            Map.entry("BROKEN ROAD", "ROAD_DAMAGE"),
            Map.entry("STREETLIGHT", "STREETLIGHT"),
            Map.entry("STREET LIGHT", "STREETLIGHT"),
            Map.entry("BROKEN STREET LAMP", "STREETLIGHT"),
            Map.entry("NONFUNCTIONAL STREETLIGHT", "STREETLIGHT"),
            Map.entry("STREET LAMP OUT", "STREETLIGHT"),
            Map.entry("TRAFFIC_SIGNAL", "TRAFFIC_SIGNAL"),
            Map.entry("TRAFFIC SIGNAL", "TRAFFIC_SIGNAL"),
            Map.entry("TRAFFIC SIGNAL FAILURE", "TRAFFIC_SIGNAL"),
            Map.entry("BROKEN SIGNAL", "TRAFFIC_SIGNAL"),
            Map.entry("DRAINAGE", "DRAINAGE"),
            Map.entry("DRAINAGE BLOCKAGE", "DRAINAGE"),
            Map.entry("BLOCKED DRAIN", "DRAINAGE"),
            Map.entry("BLOCKED WATER DRAIN", "DRAINAGE"),
            Map.entry("CLOGGED DRAIN", "DRAINAGE"),
            Map.entry("GARBAGE", "GARBAGE"),
            Map.entry("GARBAGE ACCUMULATION", "GARBAGE"),
            Map.entry("TRASH", "GARBAGE"),
            Map.entry("WASTE PILE", "GARBAGE"),
            Map.entry("WATER_LEAKAGE", "WATER_LEAKAGE"),
            Map.entry("WATER LEAKAGE", "WATER_LEAKAGE"),
            Map.entry("WATER LEAK", "WATER_LEAKAGE"),
            Map.entry("PIPE LEAK", "WATER_LEAKAGE"),
            Map.entry("BURST PIPE", "WATER_LEAKAGE"),
            Map.entry("PUBLIC_PROPERTY", "PUBLIC_PROPERTY"),
            Map.entry("DAMAGED PUBLIC PROPERTY", "PUBLIC_PROPERTY"),
            Map.entry("PUBLIC PROPERTY", "PUBLIC_PROPERTY"),
            Map.entry("BROKEN BENCH", "PUBLIC_PROPERTY"),
            Map.entry("FOOTPATH_DAMAGE", "FOOTPATH_DAMAGE"),
            Map.entry("BROKEN FOOTPATH", "FOOTPATH_DAMAGE"),
            Map.entry("FOOTPATH DAMAGE", "FOOTPATH_DAMAGE"),
            Map.entry("DAMAGED SIDEWALK", "FOOTPATH_DAMAGE")
    );

    public Optional<String> normalize(String rawCategory) {
        if (rawCategory == null || rawCategory.isBlank()) {
            return Optional.empty();
        }
        String cleaned = rawCategory.trim()
                .replace('-', ' ')
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);

        String direct = EXACT_SYNONYMS.get(cleaned);
        if (direct != null) {
            return Optional.of(direct);
        }
        String underscored = cleaned.replace(' ', '_');
        if (EXACT_SYNONYMS.containsKey(underscored)) {
            return Optional.of(EXACT_SYNONYMS.get(underscored));
        }

        if (cleaned.contains("POTHOLE") || cleaned.contains("HOLE IN ROAD")) return Optional.of("POTHOLE");
        if (cleaned.contains("STREETLIGHT") || cleaned.contains("STREET LAMP") || cleaned.contains("STREET LIGHT")) return Optional.of("STREETLIGHT");
        if (cleaned.contains("TRAFFIC") && cleaned.contains("SIGNAL")) return Optional.of("TRAFFIC_SIGNAL");
        if (cleaned.contains("DRAIN") || cleaned.contains("WATERLOGGING") || cleaned.contains("SEWER")) return Optional.of("DRAINAGE");
        if (cleaned.contains("WATER") && (cleaned.contains("LEAK") || cleaned.contains("PIPE"))) return Optional.of("WATER_LEAKAGE");
        if (cleaned.contains("GARBAGE") || cleaned.contains("WASTE") || cleaned.contains("TRASH")) return Optional.of("GARBAGE");
        if (cleaned.contains("FOOTPATH") || cleaned.contains("SIDEWALK")) return Optional.of("FOOTPATH_DAMAGE");
        if (cleaned.contains("ROAD") && (cleaned.contains("DAMAGE") || cleaned.contains("CRACK") || cleaned.contains("BROKEN"))) return Optional.of("ROAD_DAMAGE");
        if (cleaned.contains("PUBLIC PROPERTY") || cleaned.contains("RAILING") || cleaned.contains("BENCH")) return Optional.of("PUBLIC_PROPERTY");

        return Optional.empty();
    }
}
