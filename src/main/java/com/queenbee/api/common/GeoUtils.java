package com.queenbee.api.common;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/**
 * PostGIS / JTS WGS84 (SRID 4326) geometry helpers.
 */
public final class GeoUtils {

    public static final int SRID_WGS84 = 4326;
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final GeometryFactory GEOMETRY_FACTORY =
            new GeometryFactory(new PrecisionModel(), SRID_WGS84);

    private GeoUtils() {
    }

    public static Point createPoint(double lon, double lat) {
        Point point = GEOMETRY_FACTORY.createPoint(new Coordinate(lon, lat));
        point.setSRID(SRID_WGS84);
        return point;
    }

    public static Double getLongitude(Point point) {
        return point == null ? null : point.getX();
    }

    public static Double getLatitude(Point point) {
        return point == null ? null : point.getY();
    }

    /**
     * Computes great-circle distance in meters between two WGS84 points using Haversine.
     */
    public static double distanceMeters(Point p1, Point p2) {
        if (p1 == null || p2 == null) {
            throw new IllegalArgumentException("Points must not be null");
        }
        double lat1 = Math.toRadians(p1.getY());
        double lat2 = Math.toRadians(p2.getY());
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(p2.getX() - p1.getX());

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }
}
