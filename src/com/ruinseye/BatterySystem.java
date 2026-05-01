package com.ruinseye;

public class BatterySystem {
    
    public static final float MAX_BATTERY = 100.0f;
    public static final float LOW_BATTERY_THRESHOLD = 20.0f;
    public static final float CRITICAL_BATTERY_THRESHOLD = 10.0f;
    
    public static final float BASE_DRAIN = 0.15f;
    public static final float THRUST_DRAIN_MULTIPLIER = 0.5f;
    public static final float TILT_DRAIN_MULTIPLIER = 0.3f;
    public static final float STABILIZE_DRAIN = 0.05f;
    public static final float CAMERA_DRAIN = 0.1f;
    
    private float batteryLevel;
    private float batteryDrainRate;
    private float lowBatteryTimer;
    private boolean lowBatteryWarning;
    private boolean criticalBatteryWarning;
    private boolean dead;
    
    private float totalDrain;
    private float lastDrain;
    
    public BatterySystem() {
        reset();
    }
    
    public void reset() {
        batteryLevel = MAX_BATTERY;
        batteryDrainRate = 0;
        lowBatteryTimer = 0;
        lowBatteryWarning = false;
        criticalBatteryWarning = false;
        dead = false;
        totalDrain = 0;
        lastDrain = 0;
    }
    
    public void tick(float deltaTime, Drone drone) {
        if (dead) {
            return;
        }
        
        float thrust = (drone.getMotorSpeeds()[0] + drone.getMotorSpeeds()[1] + 
                         drone.getMotorSpeeds()[2] + drone.getMotorSpeeds()[3]) / 4.0f;
        
        float tilt = drone.getTiltMagnitude();
        float normalizeTilt = tilt / Drone.MAX_TILT;
        
        float thrustDrain = thrust * THRUST_DRAIN_MULTIPLIER;
        float tiltDrain = normalizeTilt * TILT_DRAIN_MULTIPLIER;
        float stabilizeDrain = drone.isStabilizeEnabled() ? STABILIZE_DRAIN : 0;
        
        batteryDrainRate = BASE_DRAIN + thrustDrain + tiltDrain + stabilizeDrain;
        
        lastDrain = batteryDrainRate * deltaTime;
        batteryLevel -= lastDrain;
        totalDrain += lastDrain;
        
        if (batteryLevel <= LOW_BATTERY_THRESHOLD && !lowBatteryWarning) {
            lowBatteryWarning = true;
        }
        
        if (batteryLevel <= CRITICAL_BATTERY_THRESHOLD && !criticalBatteryWarning) {
            criticalBatteryWarning = true;
        }
        
        if (batteryLevel <= 0) {
            batteryLevel = 0;
            dead = true;
        }
        
        if (lowBatteryWarning) {
            lowBatteryTimer += deltaTime;
        }
    }
    
    public float getBatteryLevel() {
        return batteryLevel;
    }
    
    public float getBatteryPercentage() {
        return (batteryLevel / MAX_BATTERY) * 100.0f;
    }
    
    public float getBatteryDrainRate() {
        return batteryDrainRate;
    }
    
    public float getEstimatedRemainingTime() {
        if (batteryDrainRate <= 0) {
            return Float.MAX_VALUE;
        }
        return batteryLevel / batteryDrainRate;
    }
    
    public boolean isLowBattery() {
        return lowBatteryWarning;
    }
    
    public boolean isCriticalBattery() {
        return criticalBatteryWarning;
    }
    
    public boolean isDead() {
        return dead;
    }
    
    public float getLowBatteryTimer() {
        return lowBatteryTimer;
    }
    
    public float getTotalDrain() {
        return totalDrain;
    }
    
    public float getLastDrain() {
        return lastDrain;
    }
    
    public BatteryStatus getStatus() {
        if (dead) {
            return BatteryStatus.DEAD;
        }
        if (criticalBatteryWarning) {
            return BatteryStatus.CRITICAL;
        }
        if (lowBatteryWarning) {
            return BatteryStatus.LOW;
        }
        return BatteryStatus.NORMAL;
    }
    
    public enum BatteryStatus {
        NORMAL, LOW, CRITICAL, DEAD
    }
}
