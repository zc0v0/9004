package com.ruinseye;

import java.util.Random;

public class WeatherSystem {
    
    public enum WeatherState {
        CALM, WINDY, STORM, THUNDERSTORM
    }
    
    private WeatherState currentState;
    private WeatherState targetState;
    private float transitionProgress;
    private float transitionSpeed;
    
    private float windDirection;
    private float targetWindDirection;
    private float windSpeed;
    private float targetWindSpeed;
    private float windDirectionVariance;
    
    private float sandstormIntensity;
    private float targetSandstormIntensity;
    
    private float rainIntensity;
    private float targetRainIntensity;
    
    private float cloudCoverage;
    private float targetCloudCoverage;
    
    private float lightningTimer;
    private boolean lightningActive;
    private float lightningDuration;
    private float lightningIntensity;
    private int lightningX;
    private int lightningY;
    
    private float gustTimer;
    private float gustStrength;
    private float gustDirection;
    private float gustDuration;
    
    private Random random;
    private PerlinNoise windNoise;
    private PerlinNoise turbulenceNoise;
    
    private float time;
    
    public WeatherSystem() {
        random = new Random(System.currentTimeMillis());
        windNoise = new PerlinNoise(System.currentTimeMillis() + 100);
        turbulenceNoise = new PerlinNoise(System.currentTimeMillis() + 200);
        
        reset();
    }
    
    public void reset() {
        currentState = WeatherState.CALM;
        targetState = WeatherState.STORM;
        transitionProgress = 1.0f;
        transitionSpeed = 0.02f;
        
        windDirection = 0;
        targetWindDirection = random.nextFloat() * (float) Math.PI * 2;
        windSpeed = 2.0f;
        targetWindSpeed = 2.0f;
        windDirectionVariance = 0.1f;
        
        sandstormIntensity = 0;
        targetSandstormIntensity = 0;
        
        rainIntensity = 0;
        targetRainIntensity = 0;
        
        cloudCoverage = 0.3f;
        targetCloudCoverage = 0.3f;
        
        lightningTimer = 0;
        lightningActive = false;
        lightningDuration = 0;
        lightningIntensity = 0;
        
        gustTimer = 0;
        gustStrength = 0;
        gustDuration = 0;
        
        time = 0;
    }
    
    public void tick(float deltaTime) {
        time += deltaTime;
        
        updateStateTransition(deltaTime);
        
        float noiseX = (float) (time * 0.1);
        float noiseY = (float) (time * 0.07);
        float turbulence = (float) turbulenceNoise.noise(noiseX, noiseY, 0) * 2 - 1;
        
        windDirection += turbulence * windDirectionVariance * deltaTime;
        while (windDirection > Math.PI * 2) windDirection -= Math.PI * 2;
        while (windDirection < 0) windDirection += Math.PI * 2;
        
        float windNoiseVal = (float) windNoise.noise(noiseX, noiseY, 0);
        float actualWindSpeed = windSpeed * (0.7f + windNoiseVal * 0.6f);
        
        float directionDiff = targetWindDirection - windDirection;
        while (directionDiff > Math.PI) directionDiff -= Math.PI * 2;
        while (directionDiff < -Math.PI) directionDiff += Math.PI * 2;
        windDirection += directionDiff * deltaTime * 0.5f;
        
        windSpeed += (targetWindSpeed - windSpeed) * deltaTime * 0.3f;
        
        sandstormIntensity += (targetSandstormIntensity - sandstormIntensity) * deltaTime * 0.2f;
        rainIntensity += (targetRainIntensity - rainIntensity) * deltaTime * 0.2f;
        cloudCoverage += (targetCloudCoverage - cloudCoverage) * deltaTime * 0.15f;
        
        updateGusts(deltaTime);
        updateLightning(deltaTime);
        
        if (transitionProgress >= 1.0f) {
            if (random.nextFloat() < 0.001f) {
                changeWeatherState();
            }
        }
    }
    
    private void updateStateTransition(float deltaTime) {
        if (currentState != targetState) {
            transitionProgress += transitionSpeed * deltaTime;
            
            if (transitionProgress >= 1.0f) {
                currentState = targetState;
                transitionProgress = 1.0f;
            }
            
            float t = transitionProgress;
            
            switch (targetState) {
                case CALM:
                    targetWindSpeed = 1.0f + t;
                    targetSandstormIntensity = 0;
                    targetRainIntensity = 0;
                    targetCloudCoverage = 0.2f + t * 0.1f;
                    windDirectionVariance = 0.05f;
                    break;
                case WINDY:
                    targetWindSpeed = 3.0f + t * 2.0f;
                    targetSandstormIntensity = t * 0.2f;
                    targetRainIntensity = 0;
                    targetCloudCoverage = 0.5f + t * 0.2f;
                    windDirectionVariance = 0.15f;
                    break;
                case STORM:
                    targetWindSpeed = 5.0f + t * 3.0f;
                    targetSandstormIntensity = 0.3f + t * 0.3f;
                    targetRainIntensity = 0.3f + t * 0.4f;
                    targetCloudCoverage = 0.85f + t * 0.1f;
                    windDirectionVariance = 0.25f;
                    break;
                case THUNDERSTORM:
                    targetWindSpeed = 7.0f + t * 4.0f;
                    targetSandstormIntensity = 0.6f + t * 0.3f;
                    targetRainIntensity = 0.7f + t * 0.3f;
                    targetCloudCoverage = 0.95f;
                    windDirectionVariance = 0.35f;
                    break;
            }
        }
    }
    
    private void changeWeatherState() {
        WeatherState[] states = WeatherState.values();
        int currentIndex = currentState.ordinal();
        int change = random.nextFloat() < 0.7f ? 1 : -1;
        int newIndex = (currentIndex + change + states.length) % states.length;
        
        targetState = states[newIndex];
        transitionProgress = 0;
        transitionSpeed = 0.01f + random.nextFloat() * 0.02f;
        
        targetWindDirection = random.nextFloat() * (float) Math.PI * 2;
    }
    
    private void updateGusts(float deltaTime) {
        if (currentState == WeatherState.CALM || currentState == WeatherState.WINDY) {
            return;
        }
        
        gustTimer -= deltaTime;
        
        if (gustTimer <= 0) {
            float baseInterval = currentState == WeatherState.THUNDERSTORM ? 3.0f : 8.0f;
            gustTimer = baseInterval + random.nextFloat() * baseInterval;
            gustStrength = (currentState == WeatherState.THUNDERSTORM ? 0.5f : 0.3f) + random.nextFloat() * 0.3f;
            gustDirection = windDirection + (float) (random.nextGaussian() * 0.5);
            gustDuration = 0.3f + random.nextFloat() * 0.5f;
        }
        
        if (gustDuration > 0) {
            gustDuration -= deltaTime;
            if (gustDuration <= 0) {
                gustStrength = 0;
            }
        }
    }
    
    private void updateLightning(float deltaTime) {
        if (currentState != WeatherState.THUNDERSTORM) {
            lightningActive = false;
            return;
        }
        
        lightningTimer -= deltaTime;
        lightningDuration -= deltaTime;
        
        if (lightningDuration <= 0) {
            lightningActive = false;
            lightningIntensity = 0;
        }
        
        if (lightningTimer <= 0) {
            lightningTimer = 1.0f + random.nextFloat() * 4.0f;
            
            if (random.nextFloat() < 0.7f) {
                lightningActive = true;
                lightningDuration = 0.05f + random.nextFloat() * 0.15f;
                lightningIntensity = 0.5f + random.nextFloat() * 0.5f;
                lightningX = random.nextInt(Terrain.WORLD_WIDTH);
                lightningY = random.nextInt(Terrain.WORLD_HEIGHT);
            }
        }
    }
    
    public float getWindForceX() {
        if (gustStrength > 0) {
            return (float) Math.cos(gustDirection) * gustStrength * windSpeed * 0.5f;
        }
        return (float) Math.cos(windDirection) * windSpeed;
    }
    
    public float getWindForceY() {
        if (gustStrength > 0) {
            return (float) Math.sin(gustDirection) * gustStrength * windSpeed * 0.5f;
        }
        return (float) Math.sin(windDirection) * windSpeed;
    }
    
    public float getWindDirection() {
        return windDirection;
    }
    
    public float getWindSpeed() {
        return windSpeed;
    }
    
    public float getSandstormIntensity() {
        return sandstormIntensity;
    }
    
    public float getRainIntensity() {
        return rainIntensity;
    }
    
    public float getCloudCoverage() {
        return cloudCoverage;
    }
    
    public boolean isLightningActive() {
        return lightningActive;
    }
    
    public float getLightningIntensity() {
        return lightningIntensity;
    }
    
    public int getLightningX() {
        return lightningX;
    }
    
    public int getLightningY() {
        return lightningY;
    }
    
    public float getGustStrength() {
        return gustStrength;
    }
    
    public float getGustDirection() {
        return gustDirection;
    }
    
    public WeatherState getCurrentState() {
        return currentState;
    }
    
    public float getTransitionProgress() {
        return transitionProgress;
    }
    
    public float getAmbientLight() {
        float baseLight = 0.6f;
        
        switch (currentState) {
            case CALM:
                baseLight = 0.9f;
                break;
            case WINDY:
                baseLight = 0.7f;
                break;
            case STORM:
                baseLight = 0.4f;
                break;
            case THUNDERSTORM:
                baseLight = 0.25f;
                if (lightningActive) {
                    baseLight += lightningIntensity * 0.8f;
                }
                break;
        }
        
        return baseLight;
    }
    
    public float getVisibility() {
        return 1.0f - sandstormIntensity * 0.7f - rainIntensity * 0.3f;
    }
}
