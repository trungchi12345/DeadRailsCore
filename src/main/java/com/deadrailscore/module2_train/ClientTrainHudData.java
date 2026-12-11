package com.deadrailscore.module2_train;

public class ClientTrainHudData {
    private static boolean nearTrain = false;
    private static double fuelPercent = 0.0;
    private static double speedKmh = 0.0;
    private static double distanceKm = 0.0;
    private static boolean throttleOn = false;

    public static void update(boolean near, double fuel, double speed, double distance, boolean throttle) {
        nearTrain = near;
        fuelPercent = fuel;
        speedKmh = speed;
        distanceKm = distance;
        throttleOn = throttle;
    }

    public static boolean isNearTrain() {
        return nearTrain;
    }

    public static double getFuelPercent() {
        return fuelPercent;
    }

    public static double getSpeedKmh() {
        return speedKmh;
    }

    public static double getDistanceKm() {
        return distanceKm;
    }

    public static boolean isThrottleOn() {
        return throttleOn;
    }
}
