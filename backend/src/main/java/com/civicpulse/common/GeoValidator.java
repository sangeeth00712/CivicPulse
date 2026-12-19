package com.civicpulse.common;

import java.math.BigDecimal;

public final class GeoValidator {

    private GeoValidator() {}

    public static void validateCoordinates(BigDecimal latitude, BigDecimal longitude) {
        if (latitude == null || longitude == null) {
            throw new BadRequestException("Latitude and longitude are required");
        }
        double lat = latitude.doubleValue();
        double lng = longitude.doubleValue();
        if (Double.isNaN(lat) || Double.isInfinite(lat) || Double.isNaN(lng) || Double.isInfinite(lng)) {
            throw new BadRequestException("Coordinates must be valid finite numbers");
        }
        if (lat < -90.0 || lat > 90.0) {
            throw new BadRequestException("Latitude must be between -90 and 90 degrees");
        }
        if (lng < -180.0 || lng > 180.0) {
            throw new BadRequestException("Longitude must be between -180 and 180 degrees");
        }
        if (Math.abs(lat) < 0.0001 && Math.abs(lng) < 0.0001) {
            throw new BadRequestException("Coordinates (0, 0) are not a valid infrastructure location");
        }
    }
}
