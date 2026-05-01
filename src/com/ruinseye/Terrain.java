package com.ruinseye;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Terrain {
    
    public static final int WORLD_WIDTH = 4096;
    public static final int WORLD_HEIGHT = 4096;
    public static final int MAX_ELEVATION = 300;
    public static final int MIN_ELEVATION = -100;
    
    private PerlinNoise terrainNoise;
    private PerlinNoise ruinsNoise;
    private PerlinNoise detailNoise;
    
    private float[][] heightMap;
    private float[][] ruinsMap;
    private float[][] moistureMap;
    private boolean[][] ruinsMask;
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
        detailNoise = new PerlinNoise(seed + 2000);
        
        heightMap = new float[WORLD_WIDTH][WORLD_HEIGHT];
        ruinsMap = new float[WORLD_WIDTH][WORLD_HEIGHT];
        moistureMap = new float[WORLD_WIDTH][WORLD_HEIGHT];
        ruinsMask = new boolean[WORLD_WIDTH][WORLD_HEIGHT];
        ruins = new ArrayList<>();
        colliders = new ArrayList<>();
        
        generateTerrain();
        generateRuins();
        generateColliders();
    }
    
    private void generateTerrain() {
        for (int x = 0; x < WORLD_WIDTH; x++) {
            for (int y = 0; y < WORLD_HEIGHT; y++) {
                double nx = (double) x / WORLD_WIDTH * 8.0;
                double ny = (double) y / WORLD_HEIGHT * 8.0;
                
                double elevation = terrainNoise.octaveNoise(nx, ny, 6, 0.5);
                elevation = elevation * 0.6 + terrainNoise.octaveNoise(nx * 2.0, ny * 2.0, 4, 0.5) * 0.3;
                
                double ridge = 1.0 - Math.abs(2.0 * elevation - 1.0);
                ridge = ridge * ridge;
                elevation = 0.3 * elevation + 0.7 * ridge;
                
                heightMap[x][y] = (float) (MIN_ELEVATION + elevation * (MAX_ELEVATION - MIN_ELEVATION));
                
                double ruinsValue = ruinsNoise.octaveNoise(nx * 1.5, ny * 1.5, 4, 0.6);
                ruinsMap[x][y] = (float) ruinsValue;
                
                double moisture = detailNoise.octaveNoise(nx + 100, ny + 100, 3, 0.5);
                moistureMap[x][y] = (float) moisture;
            }
        }
    }
    
    private void generateRuins() {
        int ruinCount = 40 + random.nextInt(30);
        
        for (int i = 0; i < ruinCount; i++) {
            int x = random.nextInt(WORLD_WIDTH - 200) + 100;
            int y = random.nextInt(WORLD_HEIGHT - 200) + 100;
            
            float ruinsValue = getRuinsValue(x, y);
            float elevation = getHeight(x, y);
            
            if (ruinsValue > 0.55 && elevation > 50) {
                RuinStructure ruin = createRuin(x, y, ruinsValue);
                ruins.add(ruin);
                
                for (int dx = -ruin.width / 2; dx <= ruin.width / 2; dx++) {
                    for (int dy = -ruin.depth / 2; dy <= ruin.depth / 2; dy++) {
                        int px = x + dx;
                        int py = y + dy;
                        if (px >= 0 && px < WORLD_WIDTH && py >= 0 && py < WORLD_HEIGHT) {
                            ruinsMask[px][py] = true;
                        }
                    }
                }
            }
        }
    }
    
    private RuinStructure createRuin(int x, int y, float ruinsValue) {
        RuinStructure ruin = new RuinStructure();
        ruin.centerX = x;
        ruin.centerY = y;
        
        int sizeType = random.nextInt(4);
        switch (sizeType) {
            case 0:
                ruin.type = RuinType.TOWER;
                ruin.width = 30 + random.nextInt(20);
                ruin.depth = 30 + random.nextInt(20);
                ruin.height = 100 + random.nextInt(150);
                break;
            case 1:
                ruin.type = RuinType.TEMPLE;
                ruin.width = 80 + random.nextInt(60);
                ruin.depth = 80 + random.nextInt(60);
                ruin.height = 60 + random.nextInt(80);
                break;
            case 2:
                ruin.type = RuinType.BUILDING;
                ruin.width = 50 + random.nextInt(40);
                ruin.depth = 50 + random.nextInt(40);
                ruin.height = 80 + random.nextInt(120);
                break;
            case 3:
                ruin.type = RuinType.PILLARS;
                ruin.width = 60 + random.nextInt(40);
                ruin.depth = 60 + random.nextInt(40);
                ruin.height = 70 + random.nextInt(100);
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
        return heightMap[x][y];
    }
    
    public float getHeight(float x, float y) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        
        if (ix < 0 || ix >= WORLD_WIDTH - 1 || iy < 0 || iy >= WORLD_HEIGHT - 1) {
            return MIN_ELEVATION;
        }
        
        float fx = x - ix;
        float fy = y - iy;
        
        float h00 = heightMap[ix][iy];
        float h10 = heightMap[ix + 1][iy];
        float h01 = heightMap[ix][iy + 1];
        float h11 = heightMap[ix + 1][iy + 1];
        
        return lerp(lerp(h00, h10, fx), lerp(h01, h11, fx), fy);
    }
    
    public float getRuinsValue(int x, int y) {
        if (x < 0 || x >= WORLD_WIDTH || y < 0 || y >= WORLD_HEIGHT) {
            return 0;
        }
        return ruinsMap[x][y];
    }
    
    public float getMoisture(int x, int y) {
        if (x < 0 || x >= WORLD_WIDTH || y < 0 || y >= WORLD_HEIGHT) {
            return 0.5f;
        }
        return moistureMap[x][y];
    }
    
    public boolean isRuinAt(int x, int y) {
        if (x < 0 || x >= WORLD_WIDTH || y < 0 || y >= WORLD_HEIGHT) {
            return false;
        }
        return ruinsMask[x][y];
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
