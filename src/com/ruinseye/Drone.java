package com.ruinseye;

public class Drone {
    
    public static final float MASS = 1.2f;
    public static final float GRAVITY = 9.81f;
    public static final float MAX_THRUST = 2.0f * GRAVITY * MASS;
    public static final float MAX_TILT = 0.8f;
    public static final float YAW_SPEED = 2.0f;
    public static final float DRAG_COEFFICIENT = 0.15f;
    public static final float ANGULAR_DRAG = 0.8f;
    public static final float MOTOR_RESPONSE = 5.0f;
    public static final float COLLISION_RADIUS = 2.0f;
    
    private float x, y, z;
    private float vx, vy, vz;
    private float roll, pitch, yaw;
    private float rollRate, pitchRate, yawRate;
    
    private float targetRoll, targetPitch, targetYawRate;
    private float targetThrottle;
    
    private float[] motorSpeeds;
    private float[] targetMotorSpeeds;
    
    private boolean crashed;
    private float crashTime;
    private float health;
    
    private boolean stabilizeEnabled;
    private float stabilizeStrength;
    
    private PIDController rollPID;
    private PIDController pitchPID;
    private PIDController altitudePID;
    
    public Drone() {
        motorSpeeds = new float[4];
        targetMotorSpeeds = new float[4];
        
        rollPID = new PIDController(8.0f, 1.0f, 3.0f);
        pitchPID = new PIDController(8.0f, 1.0f, 3.0f);
        altitudePID = new PIDController(2.0f, 0.1f, 1.0f);
        
        reset();
    }
    
    public void reset() {
        x = Terrain.WORLD_WIDTH / 2.0f;
        y = Terrain.WORLD_HEIGHT / 2.0f;
        z = 100.0f;
        
        vx = vy = vz = 0;
        roll = pitch = yaw = 0;
        rollRate = pitchRate = yawRate = 0;
        
        targetRoll = targetPitch = targetYawRate = 0;
        targetThrottle = 0;
        
        for (int i = 0; i < 4; i++) {
            motorSpeeds[i] = 0;
            targetMotorSpeeds[i] = 0;
        }
        
        crashed = false;
        crashTime = 0;
        health = 1.0f;
        
        stabilizeEnabled = true;
        stabilizeStrength = 1.0f;
        
        rollPID.reset();
        pitchPID.reset();
        altitudePID.reset();
    }
    
    public void tick(float deltaTime, InputManager input, WeatherSystem weather) {
        if (crashed) {
            crashTime += deltaTime;
            return;
        }
        
        stabilizeEnabled = input.isStabilize();
        
        float throttleInput = input.getThrottleInput();
        float rollInput = input.getRollInput();
        float pitchInput = input.getPitchInput();
        float yawInput = input.getYawInput();
        
        if (stabilizeEnabled) {
            targetRoll = rollInput * MAX_TILT * 0.8f;
            targetPitch = pitchInput * MAX_TILT * 0.8f;
            targetYawRate = yawInput * YAW_SPEED;
            targetThrottle = throttleInput;
        } else {
            targetThrottle = throttleInput;
            targetRoll = rollInput * MAX_TILT;
            targetPitch = pitchInput * MAX_TILT;
            targetYawRate = yawInput * YAW_SPEED * 1.5f;
        }
        
        float hoverThrottle = GRAVITY * MASS / MAX_THRUST;
        float baseThrottle = hoverThrottle + targetThrottle * 0.3f;
        
        float rollCorrection = 0;
        float pitchCorrection = 0;
        
        if (stabilizeEnabled) {
            float angleLimit = 15.0f;
            rollCorrection = -roll * angleLimit * stabilizeStrength;
            pitchCorrection = -pitch * angleLimit * stabilizeStrength;
        }
        
        targetMotorSpeeds[0] = clamp(baseThrottle - targetRoll * 0.5f - targetPitch * 0.5f - targetYawRate * 0.1f, 0, 1);
        targetMotorSpeeds[1] = clamp(baseThrottle + targetRoll * 0.5f - targetPitch * 0.5f + targetYawRate * 0.1f, 0, 1);
        targetMotorSpeeds[2] = clamp(baseThrottle + targetRoll * 0.5f + targetPitch * 0.5f - targetYawRate * 0.1f, 0, 1);
        targetMotorSpeeds[3] = clamp(baseThrottle - targetRoll * 0.5f + targetPitch * 0.5f + targetYawRate * 0.1f, 0, 1);
        
        for (int i = 0; i < 4; i++) {
            motorSpeeds[i] += (targetMotorSpeeds[i] - motorSpeeds[i]) * MOTOR_RESPONSE * deltaTime;
        }
        
        float totalThrust = (motorSpeeds[0] + motorSpeeds[1] + motorSpeeds[2] + motorSpeeds[3]) * MAX_THRUST / 4.0f;
        
        float cosRoll = (float) Math.cos(roll);
        float sinRoll = (float) Math.sin(roll);
        float cosPitch = (float) Math.cos(pitch);
        float sinPitch = (float) Math.sin(pitch);
        
        float thrustX = totalThrust * sinRoll * cosPitch;
        float thrustY = totalThrust * cosRoll * sinPitch;
        float thrustZ = totalThrust * cosRoll * cosPitch;
        
        float dragFactor = 1.0f + weather.getSandstormIntensity() * 0.5f;
        
        float windForceX = weather.getWindForceX() * MASS * 2.0f;
        float windForceY = weather.getWindForceY() * MASS * 2.0f;
        
        float accX = (thrustX - vx * DRAG_COEFFICIENT * dragFactor + windForceX) / MASS;
        float accY = (thrustY - vy * DRAG_COEFFICIENT * dragFactor + windForceY) / MASS;
        float accZ = (thrustZ - MASS * GRAVITY - vz * DRAG_COEFFICIENT * dragFactor) / MASS;
        
        float gustForce = weather.getGustStrength();
        if (gustForce > 0) {
            float gustAngle = weather.getGustDirection();
            accX += (float) Math.cos(gustAngle) * gustForce * 10.0f;
            accY += (float) Math.sin(gustAngle) * gustForce * 10.0f;
        }
        
        if (weather.isLightningActive()) {
            float lightningDisturb = (float) (Math.random() - 0.5) * 5.0f;
            accX += lightningDisturb;
            accY += lightningDisturb;
            pitchRate += (float) (Math.random() - 0.5) * 2.0f;
            rollRate += (float) (Math.random() - 0.5) * 2.0f;
        }
        
        vx += accX * deltaTime;
        vy += accY * deltaTime;
        vz += accZ * deltaTime;
        
        float torqueRoll = (motorSpeeds[1] + motorSpeeds[2] - motorSpeeds[0] - motorSpeeds[3]) * 2.0f;
        float torquePitch = (motorSpeeds[2] + motorSpeeds[3] - motorSpeeds[0] - motorSpeeds[1]) * 2.0f;
        float torqueYaw = (motorSpeeds[0] + motorSpeeds[2] - motorSpeeds[1] - motorSpeeds[3]) * 1.0f;
        
        rollRate += torqueRoll * deltaTime * 10.0f;
        pitchRate += torquePitch * deltaTime * 10.0f;
        yawRate += torqueYaw * deltaTime * 10.0f;
        
        if (stabilizeEnabled) {
            float rollError = targetRoll - roll;
            float pitchError = targetPitch - pitch;
            
            float rollCorrectionPID = rollPID.update(rollError, deltaTime);
            float pitchCorrectionPID = pitchPID.update(pitchError, deltaTime);
            
            rollRate += rollCorrectionPID * deltaTime;
            pitchRate += pitchCorrectionPID * deltaTime;
            
            yawRate += (targetYawRate - yawRate) * 5.0f * deltaTime;
        }
        
        rollRate *= Math.pow(ANGULAR_DRAG, deltaTime);
        pitchRate *= Math.pow(ANGULAR_DRAG, deltaTime);
        yawRate *= Math.pow(ANGULAR_DRAG * 0.9f, deltaTime);
        
        roll += rollRate * deltaTime;
        pitch += pitchRate * deltaTime;
        yaw += yawRate * deltaTime;
        
        roll = clampAngle(roll);
        pitch = clampAngle(pitch);
        yaw = clampAngle(yaw);
        
        x += vx * deltaTime;
        y += vy * deltaTime;
        z += vz * deltaTime;
        
        x = clamp(x, 10, Terrain.WORLD_WIDTH - 10);
        y = clamp(y, 10, Terrain.WORLD_HEIGHT - 10);
        z = Math.max(z, 0);
        
        float tiltMagnitude = (float) Math.sqrt(roll * roll + pitch * pitch);
        if (tiltMagnitude > MAX_TILT * 1.5f) {
            health -= deltaTime * 0.1f;
        }
    }
    
    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
    
    private float clampAngle(float angle) {
        while (angle > (float) Math.PI) angle -= 2 * Math.PI;
        while (angle < -(float) Math.PI) angle += 2 * Math.PI;
        return angle;
    }
    
    public void setCrashed(boolean crashed) {
        this.crashed = crashed;
        this.health = 0;
    }
    
    public float getX() {
        return x;
    }
    
    public float getY() {
        return y;
    }
    
    public float getZ() {
        return z;
    }
    
    public float getVx() {
        return vx;
    }
    
    public float getVy() {
        return vy;
    }
    
    public float getVz() {
        return vz;
    }
    
    public float getRoll() {
        return roll;
    }
    
    public float getPitch() {
        return pitch;
    }
    
    public float getYaw() {
        return yaw;
    }
    
    public float getRollRate() {
        return rollRate;
    }
    
    public float getPitchRate() {
        return pitchRate;
    }
    
    public float getYawRate() {
        return yawRate;
    }
    
    public boolean isCrashed() {
        return crashed;
    }
    
    public float getHealth() {
        return health;
    }
    
    public float getSpeed() {
        return (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
    }
    
    public float getTiltMagnitude() {
        return (float) Math.sqrt(roll * roll + pitch * pitch);
    }
    
    public boolean isStabilizeEnabled() {
        return stabilizeEnabled;
    }
    
    public float[] getMotorSpeeds() {
        return motorSpeeds;
    }
    
    private static class PIDController {
        private float kp, ki, kd;
        private float integral;
        private float lastError;
        
        public PIDController(float kp, float ki, float kd) {
            this.kp = kp;
            this.ki = ki;
            this.kd = kd;
        }
        
        public float update(float error, float deltaTime) {
            integral += error * deltaTime;
            float derivative = (error - lastError) / deltaTime;
            lastError = error;
            
            return kp * error + ki * integral + kd * derivative;
        }
        
        public void reset() {
            integral = 0;
            lastError = 0;
        }
    }
}
