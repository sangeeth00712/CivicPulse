package com.civicpulse.department;

import java.math.BigDecimal;

public record AreaResponse(
        Long id,
        String name,
        String city,
        BigDecimal centerLat,
        BigDecimal centerLng
) {
    public static AreaResponse from(Area a) {
        return new AreaResponse(a.getId(), a.getName(), a.getCity(), a.getCenterLat(), a.getCenterLng());
    }
}
