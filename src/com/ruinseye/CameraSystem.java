package com.ruinseye;

import java.util.ArrayList;
import java.util.List;

public class CameraSystem {
    
    public static final float MIN_FOCUS = 10.0f;
    public static final float MAX_FOCUS = 500.0f;
    public static final float FOCUS_SPEED = 50.0f;
    public static final float MIN_EXPOSURE = -3.0f;
    public static final float MAX_EXPOSURE = 3.0f;
    public static final float EXPOSURE_SPEED = 0.5f;
    public static final float MIN_ZOOM = 1.0f;
    public static final float MAX_ZOOM = 5.0f;
    public static final float ZOOM_SPEED = 0.3f;
    public static final float CAPTURE_COOLDOWN = 0.5f;
    public static final float FLASH_DURATION = 0.15f;
    
    private float focus;
    private float targetFocus;
    private float exposure;
    private float targetExposure;
    private float zoom;
    private float targetZoom;
    
    private boolean capturing;
    private float captureCooldown;
    private boolean flashActive;
    private float flashTimer;
    
    private boolean autoFocus;
    private boolean autoExposure;
    
    private List<Photo> photoHistory;
    private int maxPhotos;
    
    private float viewShake;
    private float viewShakeAmount;
    private float viewShakeDecay;
    
    public CameraSystem() {
        photoHistory = new ArrayList<>();
        maxPhotos = 100;
        reset();
    }
    
    public void reset() {
        focus = 100.0f;
        targetFocus = 100.0f;
        exposure = 0.0f;
        targetExposure = 0.0f;
        zoom = 1.0f;
        targetZoom = 1.0f;
        
        capturing = false;
        captureCooldown = 0;
        flashActive = false;
        flashTimer = 0;
        
        autoFocus = true;
        autoExposure = true;
        
        photoHistory.clear();
        
        viewShake = 0;
        viewShakeAmount = 0;
        viewShakeDecay = 0.9f;
    }
    
    public void tick(float deltaTime, InputManager input, Drone drone) {
        if (captureCooldown > 0) {
            captureCooldown -= deltaTime;
        }
        
        if (flashTimer > 0) {
            flashTimer -= deltaTime;
            if (flashTimer <= 0) {
                flashActive = false;
            }
        }
        
        if (input.isZoomIn()) {
            targetZoom = Math.min(MAX_ZOOM, targetZoom + ZOOM_SPEED);
        }
        if (input.isZoomOut()) {
            targetZoom = Math.max(MIN_ZOOM, targetZoom - ZOOM_SPEED);
        }
        
        if (input.isFocusUp()) {
            targetFocus = Math.min(MAX_FOCUS, targetFocus + FOCUS_SPEED * deltaTime * 2);
            autoFocus = false;
        }
        if (input.isFocusDown()) {
            targetFocus = Math.max(MIN_FOCUS, targetFocus - FOCUS_SPEED * deltaTime * 2);
            autoFocus = false;
        }
        
        if (input.isExposureUp()) {
            targetExposure = Math.min(MAX_EXPOSURE, targetExposure + EXPOSURE_SPEED);
            autoExposure = false;
        }
        if (input.isExposureDown()) {
            targetExposure = Math.max(MIN_EXPOSURE, targetExposure - EXPOSURE_SPEED);
            autoExposure = false;
        }
        
        zoom += (targetZoom - zoom) * 8.0f * deltaTime;
        focus += (targetFocus - focus) * 10.0f * deltaTime;
        exposure += (targetExposure - exposure) * 5.0f * deltaTime;
        
        if (viewShake > 0) {
            viewShake *= viewShakeDecay;
            if (viewShake < 0.01f) {
                viewShake = 0;
            }
        }
        
        if (input.isCameraCapture() && canCapture()) {
            capture();
        }
    }
    
    public boolean canCapture() {
        return captureCooldown <= 0;
    }
    
    public Photo capture() {
        if (!canCapture()) {
            return null;
        }
        
        capturing = true;
        captureCooldown = CAPTURE_COOLDOWN;
        flashActive = true;
        flashTimer = FLASH_DURATION;
        
        addViewShake(2.0f);
        
        Photo photo = new Photo();
        photo.focus = focus;
        photo.exposure = exposure;
        photo.zoom = zoom;
        photo.timestamp = System.currentTimeMillis();
        
        photoHistory.add(photo);
        if (photoHistory.size() > maxPhotos) {
            photoHistory.remove(0);
        }
        
        return photo;
    }
    
    public void addViewShake(float amount) {
        viewShakeAmount = amount;
        viewShake = Math.max(viewShake, amount);
    }
    
    public void setAutoFocus(boolean autoFocus) {
        this.autoFocus = autoFocus;
    }
    
    public void setAutoExposure(boolean autoExposure) {
        this.autoExposure = autoExposure;
    }
    
    public float getFocus() {
        return focus;
    }
    
    public float getTargetFocus() {
        return targetFocus;
    }
    
    public float getExposure() {
        return exposure;
    }
    
    public float getTargetExposure() {
        return targetExposure;
    }
    
    public float getZoom() {
        return zoom;
    }
    
    public float getTargetZoom() {
        return targetZoom;
    }
    
    public boolean isAutoFocus() {
        return autoFocus;
    }
    
    public boolean isAutoExposure() {
        return autoExposure;
    }
    
    public boolean isCapturing() {
        return capturing;
    }
    
    public boolean isFlashActive() {
        return flashActive;
    }
    
    public float getCaptureCooldown() {
        return captureCooldown;
    }
    
    public float getViewShakeX() {
        if (viewShake <= 0) return 0;
        return (float) (Math.random() - 0.5) * viewShake * 2;
    }
    
    public float getViewShakeY() {
        if (viewShake <= 0) return 0;
        return (float) (Math.random() - 0.5) * viewShake * 2;
    }
    
    public List<Photo> getPhotoHistory() {
        return photoHistory;
    }
    
    public int getPhotoCount() {
        return photoHistory.size();
    }
    
    public float calculateFocusScore(float targetDistance) {
        float diff = Math.abs(focus - targetDistance);
        float maxDiff = MAX_FOCUS - MIN_FOCUS;
        return Math.max(0, 1.0f - (diff / maxDiff) * 2.0f);
    }
    
    public float calculateExposureScore(float ambientLight) {
        float idealExposure = (0.5f - ambientLight) * 4.0f;
        float diff = Math.abs(exposure - idealExposure);
        return Math.max(0, 1.0f - diff * 0.3f);
    }
    
    public float getEffectiveFov(float baseFov) {
        return baseFov / zoom;
    }
    
    public static class Photo {
        public float focus;
        public float exposure;
        public float zoom;
        public long timestamp;
        public int score;
        public String comment;
        
        public Photo() {
            score = 0;
            comment = "";
        }
    }
}
