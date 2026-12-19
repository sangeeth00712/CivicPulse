package com.civicpulse.issue;

final class NearbyDistance {
    private NearbyDistance() {}

    static boolean matches(double lat, double lon, double otherLat, double otherLon) {
        double x = Math.sin(Math.toRadians(otherLat - lat) / 2);
        double y = Math.sin(Math.toRadians(otherLon - lon) / 2);
        double a = x*x + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(otherLat)) * y*y;
        return 2 * 6371000 * Math.asin(Math.sqrt(Math.min(1, a))) <= 100;
    }
}
