package com.ruinseye;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TargetManager {
    
    public enum TargetType {
        RARE_ARTIFACT,
        ANCIENT_STATUE,
        HIDDEN_SYMBOL,
        MYSTERIOUS_LIGHT,
        FLOATING_DEBRIS,
        GHOST_FIGURE
    }
    
    private List<Target> targets;
    private List<Target> capturedTargets;
    private Terrain terrain;
    private Random random;
    private int score;
    private int combo;
    private float comboTimer;
    private float lightningAfterglow;
    private boolean wasLightningActive;
    
    public static final float MAX_TARGET_DISTANCE = 300.0f;
    public static final float LIGHTNING_AFTERGLOW_DURATION = 3.0f;
    public static final float COMBO_DURATION = 8.0f;
    
    public TargetManager(Terrain terrain) {
        this.terrain = terrain;
        this.random = new Random(System.currentTimeMillis());
        this.targets = new ArrayList<>();
        this.capturedTargets = new ArrayList<>();
        reset();
    }
    
    public void reset() {
        targets.clear();
        capturedTargets.clear();
        score = 0;
        combo = 0;
        comboTimer = 0;
        lightningAfterglow = 0;
        wasLightningActive = false;
        
        spawnInitialTargets();
    }
    
    private void spawnInitialTargets() {
        int targetCount = 15 + random.nextInt(10);
        
        for (int i = 0; i < targetCount; i++) {
            spawnTarget();
        }
    }
    
    private void spawnTarget() {
        int attempts = 0;
        while (attempts < 50) {
            int x = random.nextInt(Terrain.WORLD_WIDTH - 200) + 100;
            int y = random.nextInt(Terrain.WORLD_HEIGHT - 200) + 100;
            
            float ruinsValue = terrain.getRuinsValue(x, y);
            float groundHeight = terrain.getHeight(x, y);
            
            if (ruinsValue > 0.4f && groundHeight > 30) {
                Target target = new Target();
                target.x = x;
                target.y = y;
                target.z = groundHeight + 10 + random.nextFloat() * 40;
                
                TargetType[] types = TargetType.values();
                target.type = types[random.nextInt(types.length)];
                
                target.rarity = calculateRarity(target.type);
                target.pointValue = calculatePointValue(target.type, target.rarity);
                target.size = 5 + random.nextFloat() * 10;
                target.rotation = random.nextFloat() * (float) Math.PI * 2;
                target.rotationSpeed = (random.nextFloat() - 0.5f) * 0.5f;
                target.floatOffset = random.nextFloat() * 10;
                target.floatSpeed = 0.5f + random.nextFloat() * 1.0f;
                target.active = true;
                target.visibility = 0.3f + random.nextFloat() * 0.5f;
                target.requiresLightning = (target.type == TargetType.MYSTERIOUS_LIGHT || 
                                           target.type == TargetType.HIDDEN_SYMBOL);
                
                targets.add(target);
                break;
            }
            attempts++;
        }
    }
    
    private float calculateRarity(TargetType type) {
        float baseRarity;
        switch (type) {
            case RARE_ARTIFACT:
                baseRarity = 0.1f;
                break;
            case ANCIENT_STATUE:
                baseRarity = 0.3f;
                break;
            case HIDDEN_SYMBOL:
                baseRarity = 0.15f;
                break;
            case MYSTERIOUS_LIGHT:
                baseRarity = 0.05f;
                break;
            case FLOATING_DEBRIS:
                baseRarity = 0.5f;
                break;
            case GHOST_FIGURE:
                baseRarity = 0.2f;
                break;
            default:
                baseRarity = 0.3f;
        }
        return baseRarity + random.nextFloat() * 0.1f;
    }
    
    private int calculatePointValue(TargetType type, float rarity) {
        int baseValue;
        switch (type) {
            case RARE_ARTIFACT:
                baseValue = 500;
                break;
            case ANCIENT_STATUE:
                baseValue = 300;
                break;
            case HIDDEN_SYMBOL:
                baseValue = 800;
                break;
            case MYSTERIOUS_LIGHT:
                baseValue = 1000;
                break;
            case FLOATING_DEBRIS:
                baseValue = 100;
                break;
            case GHOST_FIGURE:
                baseValue = 400;
                break;
            default:
                baseValue = 200;
        }
        
        return (int) (baseValue * (1.0f + (1.0f - rarity) * 2.0f));
    }
    
    public void tick(float deltaTime, WeatherSystem weather) {
        if (comboTimer > 0) {
            comboTimer -= deltaTime;
            if (comboTimer <= 0) {
                combo = 0;
            }
        }
        
        boolean isLightningNow = weather.isLightningActive();
        if (isLightningNow && !wasLightningActive) {
            lightningAfterglow = LIGHTNING_AFTERGLOW_DURATION;
        }
        wasLightningActive = isLightningNow;
        
        if (lightningAfterglow > 0) {
            lightningAfterglow -= deltaTime;
        }
        
        for (Target target : targets) {
            if (!target.active) continue;
            
            target.rotation += target.rotationSpeed * deltaTime;
            target.floatOffset = (float) Math.sin(System.currentTimeMillis() * target.floatSpeed * 0.001) * 5.0f;
            
            if (target.requiresLightning) {
                float afterglowFactor = 0;
                if (lightningAfterglow > 0) {
                    afterglowFactor = lightningAfterglow / LIGHTNING_AFTERGLOW_DURATION;
                    afterglowFactor = afterglowFactor * afterglowFactor;
                }
                
                if (weather.isLightningActive()) {
                    target.currentVisibility = target.visibility * 1.5f;
                } else if (lightningAfterglow > 0) {
                    target.currentVisibility = target.visibility * (0.8f + afterglowFactor * 0.7f);
                } else {
                    target.currentVisibility = target.visibility * 0.15f;
                }
            } else {
                target.currentVisibility = target.visibility * weather.getVisibility();
            }
        }
        
        if (random.nextFloat() < 0.001f && targets.size() < 30) {
            spawnTarget();
        }
    }
    
    public int checkCapture(Drone drone, CameraSystem camera, WeatherSystem weather) {
        float totalScore = 0;
        int capturedCount = 0;
        
        float droneX = drone.getX();
        float droneY = drone.getY();
        float droneZ = drone.getZ();
        
        float cameraYaw = drone.getYaw();
        float cameraPitch = drone.getPitch();
        float fov = camera.getEffectiveFov(60.0f);
        float focus = camera.getFocus();
        float exposure = camera.getExposure();
        float zoom = camera.getZoom();
        
        for (Target target : targets) {
            if (!target.active) continue;
            if (target.currentVisibility < 0.2f) continue;
            
            float dx = target.x - droneX;
            float dy = target.y - droneY;
            float dz = target.z + target.floatOffset - droneZ;
            float distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            
            if (distance > MAX_TARGET_DISTANCE * zoom) continue;
            
            float targetYaw = (float) Math.atan2(dy, dx);
            float yawDiff = targetYaw - cameraYaw;
            while (yawDiff > Math.PI) yawDiff -= Math.PI * 2;
            while (yawDiff < -Math.PI) yawDiff += Math.PI * 2;
            
            float horizontalAngle = Math.abs(yawDiff);
            float fovRadians = (float) Math.toRadians(fov);
            if (horizontalAngle > fovRadians * 0.6f) continue;
            
            float focusScore = camera.calculateFocusScore(distance);
            if (focusScore < 0.3f) continue;
            
            float idealExposure;
            if (weather.isLightningActive()) {
                idealExposure = 1.0f;
            } else {
                idealExposure = (0.5f - weather.getAmbientLight()) * 4.0f;
            }
            
            float exposureScore = 1.0f - Math.abs(exposure - idealExposure) * 0.3f;
            exposureScore = Math.max(0.3f, exposureScore);
            
            float rarityMultiplier = 1.0f + (1.0f - target.rarity) * 3.0f;
            float focusMultiplier = 0.5f + focusScore * 1.5f;
            float exposureMultiplier = 0.5f + exposureScore * 1.5f;
            float comboMultiplier = 1.0f + combo * 0.25f;
            float lightningBonus = (target.requiresLightning && weather.isLightningActive()) ? 2.0f : 1.0f;
            
            int points = (int) (target.pointValue * 
                rarityMultiplier * 
                focusMultiplier * 
                exposureMultiplier * 
                comboMultiplier * 
                lightningBonus);
            
            target.captured = true;
            target.active = false;
            capturedTargets.add(target);
            
            totalScore += points;
            score += points;
            capturedCount++;
            combo++;
            comboTimer = COMBO_DURATION;
        }
        
        return capturedCount;
    }
    
    public List<Target> getTargets() {
        return targets;
    }
    
    public List<Target> getCapturedTargets() {
        return capturedTargets;
    }
    
    public int getScore() {
        return score;
    }
    
    public int getCombo() {
        return combo;
    }
    
    public float getComboTimer() {
        return comboTimer;
    }
    
    public static class Target {
        public float x;
        public float y;
        public float z;
        public TargetType type;
        public float rarity;
        public int pointValue;
        public float size;
        public float rotation;
        public float rotationSpeed;
        public float floatOffset;
        public float floatSpeed;
        public boolean active;
        public boolean captured;
        public float visibility;
        public float currentVisibility;
        public boolean requiresLightning;
    }
}
