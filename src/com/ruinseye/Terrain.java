package com.ruinseye;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Terrain {
    
    public static final int WORLD_WIDTH = 256;
    public static final int WORLD_HEIGHT = 256;
    public static final int MAX_ELEVATION = 200;
    public static final int MIN_ELEVATION = -50;
    
    private PerlinNoise terrainNoise;
    private PerlinNoise ruinsNoise;
    private List<RuinStructure> ruins;
    private List<Collider> colliders;
    
    private long seed;
    private Random random;
    
    public Terrain() {
        this(System.currentTimeMillis());
    }
    
    public Terrain(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
        
        terrainNoise = new PerlinNoise(seed);
        ruinsNoise = new PerlinNoise(seed + 1000);
        
        ruins = new ArrayList<>();
        colliders = new ArrayList<>();
        
        generateRuins();
        generateColliders();
    }
    
    private void generateRuins() {
        int ruinCount = 8 + random.nextInt(7);
        
        for (int i = 0; i < ruinCount; i++) {
            int x = random.nextInt(WORLD_WIDTH - 60) + 30;
            int y = random.nextInt(WORLD_HEIGHT - 60) + 30;
            
            float elevation = getHeight(x, y);
            
            if (elevation > 20) {
                RuinStructure ruin = createRuin(x, y);
                ruins.add(ruin);
            }
        }
    }
    
    private RuinStructure createRuin(int x, int y) {
        RuinStructure ruin = new RuinStructure();
        ruin.centerX = x;
        ruin.centerY = y;
        
        int sizeType = random.nextInt(4);
        switch (sizeType) {
            case 0:
                ruin.type = RuinType.TOWER;
                ruin.width = 15 + random.nextInt(10);
                ruin.depth = 15 + random.nextInt(10);
                ruin.height = 40 + random.nextInt(60);
                break;
            case 1:
                ruin.type = RuinType.TEMPLE;
                ruin.width = 30 + random.nextInt(25);
                ruin.depth = 30 + random.nextInt(25);
                ruin.height = 25 + random.nextInt(40);
                break;
            case 2:
                ruin.type = RuinType.BUILDING;
                ruin.width = 20 + random.nextInt(15);
                ruin.depth = 20 + random.nextInt(15);
                ruin.height = 30 + random.nextInt(50);
                break;
            case 3:
                ruin.type = RuinType.PILLARS;
                ruin.width = 25 + random.nextInt(20);
                ruin.depth = 25 + random.nextInt(20);
                ruin.height = 30 + random.nextInt(40);
                break;
        }
        
        ruin.damage = 0.2f + random.nextFloat() * 0.6f;
        ruin.age = random.nextFloat();
        
        return ruin;
    }
    
    private void generateColliders() {
        for (RuinStructure ruin : ruins) {
            Collider collider = new Collider();
            collider.minX = ruin.centerX - ruin.width / 2;
            collider.maxX = ruin.centerX + ruin.width / 2;
            collider.minY = ruin.centerY - ruin.depth / 2;
            collider.maxY = ruin.centerY + ruin.depth / 2;
            collider.minZ = getHeight(ruin.centerX, ruin.centerY);
            collider.maxZ = collider.minZ + ruin.height;
            colliders.add(collider);
        }
    }
    
    public float getHeight(int x, int y) {
        if (x < 0 || x >= WORLD_WIDTH || y < 0 || y >= WORLD_HEIGHT) {
            return MIN_ELEVATION;
        }
        
        double nx = (double) x / WORLD_WIDTH * 6.0;
        double ny = (double) y / WORLD_WIDTH * 6.0;
        
        double elevation = terrainNoise.noise(nx, ny);
        elevation = elevation * 0.7 + terrainNoise.noise(nx * 1.5, ny * 1.5) * 0.3;
        
        double ridge = 1.0 - Math.abs(2.0 * elevation - 1.0);
        ridge = ridge * ridge;
        elevation = 0.5 * elevation + 0.5 * ridge;
        
        return (float) (MIN_ELEVATION + elevation * (MAX_ELEVATION - MIN_ELEVATION));
    }
    
    public float getHeight(float x, float y) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        
        if (ix < 0 || ix >= WORLD_WIDTH - 1 || iy < 0 || iy >= WORLD_HEIGHT - 1) {
            return getHeight(Math.max(0, Math.min(WORLD_WIDTH - 1, ix)), 
                            Math.max(0, Math.min(WORLD_HEIGHT - 1, iy)));
        }
        
        float fx = x - ix;
        float fy = y - iy;
        
        float h00 = getHeight(ix, iy);
        float h10 = getHeight(ix + 1, iy);
        float h01 = getHeight(ix, iy + 1);
        float h11 = getHeight(ix + 1, iy + 1);
        
        return lerp(lerp(h00, h10, fx), lerp(h01, h11, fx), fy);
    }
    
    public float getRuinsValue(int x, int y) {
        if (x < 0 || x >= WORLD_WIDTH || y < 0 || y >= WORLD_HEIGHT) {
            return 0;
        }
        double nx = (double) x / WORLD_WIDTH * 4.0;
        double ny = (double) y / WORLD_WIDTH * 4.0;
        return (float) ruinsNoise.noise(nx, ny);
    }
    
    public float getMoisture(int x, int y) {
        return 0.5f;
    }
    
    public boolean isRuinAt(int x, int y) {
        for (RuinStructure ruin : ruins) {
            float dx = x - ruin.centerX;
            float dy = y - ruin.centerY;
            if (Math.abs(dx) <= ruin.width / 2.0f && Math.abs(dy) <= ruin.depth / 2.0f) {
                return true;
            }
        }
        return false;
    }
    
    public float getRuinHeightAt(float x, float y, float groundHeight) {
        for (RuinStructure ruin : ruins) {
            float dx = x - ruin.centerX;
            float dy = y - ruin.centerY;
            
            if (Math.abs(dx) <= ruin.width / 2.0f && Math.abs(dy) <= ruin.depth / 2.0f) {
                float widthRatio = 1.0f - Math.abs(dx) / (ruin.width / 2.0f);
                float depthRatio = 1.0f - Math.abs(dy) / (ruin.depth / 2.0f);
                float damageFactor = 1.0f - ruin.damage * 0.5f;
                
                return groundHeight + ruin.height * Math.min(widthRatio, depthRatio) * damageFactor;
            }
        }
        return groundHeight;
    }
    
    public boolean checkCollision(float x, float y, float z, float radius) {
        float groundHeight = getHeight(x, y);
        if (z < groundHeight + radius) {
            return true;
        }
        
        for (Collider collider : colliders) {
            if (x + radius > collider.minX && x - radius < collider.maxX &&
                y + radius > collider.minY && y - radius < collider.maxY &&
                z + radius > collider.minZ && z - radius < collider.maxZ) {
                return true;
            }
        }
        
        return false;
    }
    
    public List<RuinStructure> getRuins() {
        return ruins;
    }
    
    public List<Collider> getColliders() {
        return colliders;
    }
    
    public long getSeed() {
        return seed;
    }
    
    private float lerp(float a, float b, float t) {
        return a + t * (b - a);
    }
    
    public enum RuinType {
        TOWER, TEMPLE, BUILDING, PILLARS
    }
    
    public static class RuinStructure {
        public int centerX;
        public int centerY;
        public RuinType type;
        public int width;
        public int depth;
        public int height;
        public float damage;
        public float age;
    }
    
    public static class Collider {
        public float minX, maxX;
        public float minY, maxY;
        public float minZ, maxZ;
    }
}
