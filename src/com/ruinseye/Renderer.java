package com.ruinseye;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Renderer {
    
    private Game game;
    
    private int viewWidth;
    private int viewHeight;
    
    private Random random;
    private List<Raindrop> raindrops;
    private List<SandParticle> sandParticles;
    
    private float cameraZoom;
    private float targetCameraZoom;
    
    private static final int TILE_SIZE = 32;
    private static final float VIEW_SCALE = 2.0f;
    
    public Renderer(Game game) {
        this.game = game;
        this.viewWidth = Game.WIDTH;
        this.viewHeight = Game.HEIGHT;
        this.random = new Random();
        this.raindrops = new ArrayList<>();
        this.sandParticles = new ArrayList<>();
        
        initParticles();
        
        cameraZoom = VIEW_SCALE;
        targetCameraZoom = VIEW_SCALE;
    }
    
    private void initParticles() {
        for (int i = 0; i < 150; i++) {
            Raindrop drop = new Raindrop();
            drop.x = random.nextFloat() * viewWidth;
            drop.y = random.nextFloat() * viewHeight;
            drop.speed = 250 + random.nextFloat() * 150;
            drop.length = 8 + random.nextFloat() * 10;
            raindrops.add(drop);
        }
        
        for (int i = 0; i < 100; i++) {
            SandParticle particle = new SandParticle();
            particle.x = random.nextFloat() * viewWidth;
            particle.y = random.nextFloat() * viewHeight;
            particle.speed = 80 + random.nextFloat() * 100;
            particle.size = 1 + random.nextFloat() * 2;
            particle.alpha = random.nextFloat() * 0.4f;
            sandParticles.add(particle);
        }
    }
    
    public void render(Graphics2D g, Game.GameState state) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        
        if (state == Game.GameState.PLAYING || state == Game.GameState.PAUSED || state == Game.GameState.GAMEOVER) {
            renderGame(g);
        }
        
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }
    
    private void renderGame(Graphics2D g) {
        if (!game.isGameSystemsInitialized()) {
            return;
        }
        
        Drone drone = game.getDrone();
        Terrain terrain = game.getTerrain();
        WeatherSystem weather = game.getWeatherSystem();
        CameraSystem camera = game.getCameraSystem();
        TargetManager targets = game.getTargetManager();
        
        float ambientLight = weather.getAmbientLight();
        float visibility = weather.getVisibility();
        
        targetCameraZoom = VIEW_SCALE / camera.getZoom();
        cameraZoom += (targetCameraZoom - cameraZoom) * 8.0f * (1.0f / 60.0f);
        
        float shakeX = camera.getViewShakeX() * 2;
        float shakeY = camera.getViewShakeY() * 2;
        
        renderSimpleSky(g, weather);
        renderSimpleTerrain(g, drone, terrain, weather, cameraZoom, shakeX, shakeY);
        renderSimpleRuins(g, drone, terrain, weather, cameraZoom, shakeX, shakeY);
        renderSimpleTargets(g, targets, drone, weather, cameraZoom, shakeX, shakeY);
        renderSimpleWeather(g, weather);
        
        if (ambientLight < 0.7f) {
            int darkness = (int) ((1.0f - ambientLight) * 120);
            g.setColor(new Color(0, 0, 0, darkness));
            g.fillRect(0, 0, viewWidth, viewHeight);
        }
        
        if (weather.getSandstormIntensity() > 0.2f) {
            int fogAlpha = (int) (weather.getSandstormIntensity() * 60);
            g.setColor(new Color(150, 120, 80, fogAlpha));
            g.fillRect(0, 0, viewWidth, viewHeight);
        }
        
        if (camera.isFlashActive()) {
            g.setColor(new Color(255, 255, 255, 120));
            g.fillRect(0, 0, viewWidth, viewHeight);
        }
    }
    
    private void renderSimpleSky(Graphics2D g, WeatherSystem weather) {
        WeatherSystem.WeatherState state = weather.getCurrentState();
        
        Color skyTop;
        Color skyBottom;
        
        switch (state) {
            case CALM:
                skyTop = new Color(100, 150, 220);
                skyBottom = new Color(180, 210, 240);
                break;
            case WINDY:
                skyTop = new Color(80, 100, 140);
                skyBottom = new Color(120, 150, 180);
                break;
            case STORM:
                skyTop = new Color(50, 50, 70);
                skyBottom = new Color(70, 70, 90);
                break;
            case THUNDERSTORM:
                if (weather.isLightningActive()) {
                    float intensity = weather.getLightningIntensity();
                    skyTop = new Color(
                        (int) (50 + intensity * 180),
                        (int) (50 + intensity * 180),
                        (int) (70 + intensity * 180)
                    );
                    skyBottom = new Color(
                        (int) (70 + intensity * 180),
                        (int) (70 + intensity * 180),
                        (int) (90 + intensity * 180)
                    );
                } else {
                    skyTop = new Color(25, 25, 35);
                    skyBottom = new Color(35, 35, 45);
                }
                break;
            default:
                skyTop = new Color(100, 150, 220);
                skyBottom = new Color(180, 210, 240);
        }
        
        GradientPaint skyGradient = new GradientPaint(0, 0, skyTop, 0, viewHeight, skyBottom);
        g.setPaint(skyGradient);
        g.fillRect(0, 0, viewWidth, viewHeight);
        
        float cloudCoverage = weather.getCloudCoverage();
        if (cloudCoverage > 0.2f) {
            float time = System.currentTimeMillis() * 0.00005f;
            int cloudCount = (int) (8 * cloudCoverage);
            
            g.setColor(new Color(180, 180, 200, 100));
            for (int i = 0; i < cloudCount; i++) {
                float seed = i * 137.5f;
                float x = (float) (Math.sin(time + seed * 0.3) * viewWidth * 0.3 + viewWidth * 0.5) % viewWidth;
                float y = (float) (Math.cos(time * 0.5 + seed * 0.2) * viewHeight * 0.15 + viewHeight * 0.15);
                float size = 80 + (float) Math.sin(seed) * 40;
                
                g.fillOval((int) (x - size), (int) (y - size / 2), (int) (size * 2), (int) size);
                g.fillOval((int) (x - size * 0.7f), (int) (y - size * 0.3f), (int) (size * 1.4f), (int) (size * 0.7f));
            }
        }
    }
    
    private void renderSimpleTerrain(Graphics2D g, Drone drone, Terrain terrain, 
                                      WeatherSystem weather, float zoom, float shakeX, float shakeY) {
        float centerX = drone.getX();
        float centerY = drone.getY();
        
        float screenCenterX = viewWidth / 2.0f;
        float screenCenterY = viewHeight / 2.0f;
        
        float ambientLight = weather.getAmbientLight();
        
        int viewTilesX = (int) (viewWidth / TILE_SIZE / zoom) + 4;
        int viewTilesY = (int) (viewHeight / TILE_SIZE / zoom) + 4;
        
        int startTileX = (int) (centerX / TILE_SIZE) - viewTilesX / 2;
        int startTileY = (int) (centerY / TILE_SIZE) - viewTilesY / 2;
        
        for (int tx = startTileX; tx <= startTileX + viewTilesX; tx++) {
            for (int ty = startTileY; ty <= startTileY + viewTilesY; ty++) {
                int worldX = tx * TILE_SIZE;
                int worldY = ty * TILE_SIZE;
                
                if (worldX < 0 || worldX >= Terrain.WORLD_WIDTH || 
                    worldY < 0 || worldY >= Terrain.WORLD_HEIGHT) {
                    continue;
                }
                
                float screenX = screenCenterX + (worldX - centerX) * zoom + shakeX;
                float screenY = screenCenterY + (worldY - centerY) * zoom + shakeY;
                
                int screenTileSize = (int) (TILE_SIZE * zoom) + 1;
                
                if (screenX + screenTileSize < 0 || screenX > viewWidth ||
                    screenY + screenTileSize < 0 || screenY > viewHeight) {
                    continue;
                }
                
                float height = terrain.getHeight(worldX, worldY);
                float heightFactor = (height - Terrain.MIN_ELEVATION) / 
                                     (Terrain.MAX_ELEVATION - Terrain.MIN_ELEVATION);
                
                int r, gr, b;
                
                if (height < 0) {
                    r = (int) (40 * ambientLight);
                    gr = (int) (60 * ambientLight);
                    b = (int) (80 * ambientLight);
                } else if (heightFactor < 0.4f) {
                    if (terrain.isRuinAt(worldX, worldY)) {
                        r = (int) (130 * ambientLight);
                        gr = (int) (110 * ambientLight);
                        b = (int) (90 * ambientLight);
                    } else {
                        r = (int) (90 * ambientLight);
                        gr = (int) (130 * ambientLight);
                        b = (int) (70 * ambientLight);
                    }
                } else if (heightFactor < 0.7f) {
                    r = (int) (140 * ambientLight);
                    gr = (int) (130 * ambientLight);
                    b = (int) (110 * ambientLight);
                } else {
                    r = (int) (220 * ambientLight);
                    gr = (int) (220 * ambientLight);
                    b = (int) (230 * ambientLight);
                }
                
                g.setColor(new Color(r, gr, b));
                g.fillRect((int) screenX, (int) screenY, screenTileSize, screenTileSize);
            }
        }
    }
    
    private void renderSimpleRuins(Graphics2D g, Drone drone, Terrain terrain,
                                    WeatherSystem weather, float zoom, float shakeX, float shakeY) {
        float centerX = drone.getX();
        float centerY = drone.getY();
        
        float screenCenterX = viewWidth / 2.0f;
        float screenCenterY = viewHeight / 2.0f;
        
        float ambientLight = weather.getAmbientLight();
        
        for (Terrain.RuinStructure ruin : terrain.getRuins()) {
            float dx = ruin.centerX - centerX;
            float dy = ruin.centerY - centerY;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            
            if (dist > 300) continue;
            
            float screenX = screenCenterX + (ruin.centerX - centerX) * zoom + shakeX;
            float screenY = screenCenterY + (ruin.centerY - centerY) * zoom + shakeY;
            
            float distFactor = 1.0f - (dist / 300.0f);
            distFactor = Math.max(0.2f, distFactor);
            
            int screenWidth = (int) (ruin.width * zoom * distFactor);
            int screenHeight = (int) (ruin.height * zoom * 0.4f * distFactor);
            
            if (screenWidth < 2 || screenHeight < 2) continue;
            
            int alpha = (int) (distFactor * 255);
            int baseR = (int) (100 * ambientLight);
            int baseG = (int) (80 * ambientLight);
            int baseB = (int) (60 * ambientLight);
            
            if (ruin.type == Terrain.RuinType.TOWER) {
                int tw = Math.max(2, screenWidth / 3);
                g.setColor(new Color(baseR, baseG, baseB, alpha));
                g.fillRect((int) (screenX - tw / 2), (int) (screenY - screenHeight), tw, screenHeight);
            } else if (ruin.type == Terrain.RuinType.TEMPLE) {
                g.setColor(new Color(baseR, baseG, baseB, alpha));
                g.fillRect((int) (screenX - screenWidth / 2), (int) (screenY - screenHeight / 2), screenWidth, screenHeight / 2);
                
                if (ruin.damage < 0.6f) {
                    int[] xPoints = {
                        (int) (screenX - screenWidth / 2 - 5),
                        (int) screenX,
                        (int) (screenX + screenWidth / 2 + 5)
                    };
                    int[] yPoints = {
                        (int) (screenY - screenHeight / 2),
                        (int) (screenY - screenHeight),
                        (int) (screenY - screenHeight / 2)
                    };
                    g.setColor(new Color((int) (baseR * 0.8), (int) (baseG * 0.7), (int) (baseB * 0.6), alpha));
                    g.fillPolygon(xPoints, yPoints, 3);
                }
            } else if (ruin.type == Terrain.RuinType.BUILDING) {
                g.setColor(new Color(baseR, baseG, baseB, alpha));
                g.fillRect((int) (screenX - screenWidth / 2), (int) (screenY - screenHeight), screenWidth, screenHeight);
            } else if (ruin.type == Terrain.RuinType.PILLARS) {
                int pillarWidth = Math.max(3, (int) (8 * zoom * distFactor));
                int pillarCount = 4;
                
                g.setColor(new Color(baseR, baseG, baseB, alpha));
                for (int i = 0; i < pillarCount; i++) {
                    if (random.nextFloat() > ruin.damage * 0.6f) {
                        float angle = (float) (i * 2 * Math.PI / pillarCount);
                        float radius = screenWidth / 3.0f;
                        
                        int px = (int) (screenX + Math.cos(angle) * radius);
                        int py = (int) (screenY - screenHeight * 0.6f);
                        
                        g.fillRect(px - pillarWidth / 2, py, pillarWidth, (int) (screenHeight * 0.8f));
                    }
                }
            }
        }
    }
    
    private void renderSimpleTargets(Graphics2D g, TargetManager targets, Drone drone,
                                       WeatherSystem weather, float zoom, float shakeX, float shakeY) {
        float centerX = drone.getX();
        float centerY = drone.getY();
        
        float screenCenterX = viewWidth / 2.0f;
        float screenCenterY = viewHeight / 2.0f;
        
        for (TargetManager.Target target : targets.getTargets()) {
            if (!target.active) continue;
            
            float dx = target.x - centerX;
            float dy = target.y - centerY;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            
            if (dist > TargetManager.MAX_TARGET_DISTANCE * 0.8f) continue;
            
            float screenX = screenCenterX + (target.x - centerX) * zoom + shakeX;
            float screenY = screenCenterY + (target.y - centerY) * zoom + shakeY;
            
            float sizeFactor = 1.0f - (dist / TargetManager.MAX_TARGET_DISTANCE);
            sizeFactor = Math.max(0.3f, sizeFactor);
            float screenSize = target.size * zoom * sizeFactor * 4;
            
            float visibility = target.currentVisibility * (0.5f + sizeFactor * 0.5f);
            if (visibility < 0.15f) continue;
            
            int alpha = (int) (visibility * 255);
            
            Color targetColor;
            switch (target.type) {
                case RARE_ARTIFACT:
                    targetColor = new Color(255, 200, 100, alpha);
                    break;
                case ANCIENT_STATUE:
                    targetColor = new Color(180, 160, 140, alpha);
                    break;
                case HIDDEN_SYMBOL:
                    targetColor = new Color(100, 255, 150, alpha);
                    break;
                case MYSTERIOUS_LIGHT:
                    targetColor = new Color(200, 150, 255, alpha);
                    break;
                case FLOATING_DEBRIS:
                    targetColor = new Color(150, 150, 150, alpha);
                    break;
                case GHOST_FIGURE:
                    targetColor = new Color(200, 220, 255, (int) (alpha * 0.7));
                    break;
                default:
                    targetColor = new Color(255, 255, 255, alpha);
            }
            
            if (target.type == TargetManager.TargetType.MYSTERIOUS_LIGHT) {
                float glowSize = screenSize * 2;
                g.setColor(new Color(200, 150, 255, (int) (alpha * 0.3)));
                g.fillOval((int) (screenX - glowSize / 2), (int) (screenY - glowSize / 2), 
                           (int) glowSize, (int) glowSize);
                
                g.setColor(targetColor);
                g.fillOval((int) (screenX - screenSize / 2), (int) (screenY - screenSize / 2), 
                           (int) screenSize, (int) screenSize);
            } else if (target.type == TargetManager.TargetType.GHOST_FIGURE) {
                int ghostWidth = (int) screenSize;
                int ghostHeight = (int) (screenSize * 1.5);
                
                g.setColor(targetColor);
                g.fillOval((int) (screenX - ghostWidth / 2), (int) (screenY - ghostHeight / 2), 
                           ghostWidth, ghostHeight);
            } else {
                g.setColor(targetColor);
                
                AffineTransform old = g.getTransform();
                g.translate(screenX, screenY);
                g.rotate(target.rotation);
                
                int size = (int) screenSize;
                g.fillRect(-size / 2, -size / 2, size, size);
                
                g.setTransform(old);
            }
            
            if (target.rarity < 0.2f) {
                float starX = screenX - screenSize;
                float starY = screenY - screenSize;
                
                g.setColor(new Color(255, 255, 100, (int) (alpha * 0.8)));
                g.drawLine((int) (starX - 4), (int) starY, (int) (starX + 4), (int) starY);
                g.drawLine((int) starX, (int) (starY - 4), (int) starX, (int) (starY + 4));
            }
        }
    }
    
    private void renderSimpleWeather(Graphics2D g, WeatherSystem weather) {
        float rainIntensity = weather.getRainIntensity();
        float sandstormIntensity = weather.getSandstormIntensity();
        float windSpeed = weather.getWindSpeed();
        float windDir = weather.getWindDirection();
        
        if (rainIntensity > 0.05f) {
            float windX = (float) Math.cos(windDir) * windSpeed * 1.5f;
            float windY = (float) Math.sin(windDir) * windSpeed * 1.5f;
            
            int alpha = (int) (rainIntensity * 120);
            g.setColor(new Color(180, 200, 220, alpha));
            
            for (Raindrop drop : raindrops) {
                if (random.nextFloat() > rainIntensity) continue;
                
                drop.x += (windX + 30) * (1.0f / 60.0f);
                drop.y += drop.speed * (1.0f / 60.0f);
                
                if (drop.y > viewHeight) {
                    drop.y = -10;
                    drop.x = random.nextFloat() * viewWidth;
                }
                if (drop.x > viewWidth) drop.x = 0;
                if (drop.x < 0) drop.x = viewWidth;
                
                float dirX = windX;
                float dirY = drop.speed;
                float len = (float) Math.sqrt(dirX * dirX + dirY * dirY);
                float nx = dirX / len;
                float ny = dirY / len;
                
                g.draw(new Line2D.Float(
                    drop.x, drop.y,
                    drop.x + nx * drop.length, drop.y + ny * drop.length
                ));
            }
        }
        
        if (sandstormIntensity > 0.05f) {
            float windX = (float) Math.cos(windDir) * windSpeed * 2.5f;
            float windY = (float) Math.sin(windDir) * windSpeed * 2.5f;
            
            for (SandParticle particle : sandParticles) {
                if (random.nextFloat() > sandstormIntensity * 0.7f) continue;
                
                particle.x += windX * (1.0f / 60.0f);
                particle.y += windY * (1.0f / 60.0f);
                
                if (particle.y > viewHeight) {
                    particle.y = -5;
                    particle.x = random.nextFloat() * viewWidth;
                }
                if (particle.x > viewWidth) particle.x = 0;
                if (particle.x < 0) particle.x = viewWidth;
                
                int alpha = (int) (sandstormIntensity * particle.alpha * 150);
                g.setColor(new Color(180, 150, 100, alpha));
                g.fillRect((int) particle.x, (int) particle.y, (int) particle.size, (int) particle.size);
            }
        }
        
        if (weather.isLightningActive()) {
            float intensity = weather.getLightningIntensity();
            int flashAlpha = (int) (intensity * 60);
            
            g.setColor(new Color(200, 200, 255, flashAlpha));
            g.fillRect(0, 0, viewWidth, viewHeight);
            
            int lx = (int) ((weather.getLightningX() - game.getDrone().getX()) * cameraZoom + viewWidth / 2);
            int ly = 30 + random.nextInt(80);
            
            g.setColor(new Color(255, 255, 255, 200));
            g.setStroke(new BasicStroke(3));
            
            int currentX = lx;
            int currentY = ly;
            
            while (currentY < viewHeight) {
                int nextX = currentX + (random.nextInt(30) - 15);
                int nextY = currentY + random.nextInt(40) + 15;
                
                g.drawLine(currentX, currentY, nextX, nextY);
                
                currentX = nextX;
                currentY = nextY;
            }
            
            g.setStroke(new BasicStroke(1));
        }
    }
    
    private static class Raindrop {
        float x;
        float y;
        float speed;
        float length;
    }
    
    private static class SandParticle {
        float x;
        float y;
        float speed;
        float size;
        float alpha;
    }
}
