package com.ruinseye;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

public class Renderer {
    
    private Game game;
    private BufferedImage buffer;
    private Graphics2D bufferG;
    
    private int viewWidth;
    private int viewHeight;
    
    private Random random;
    private List<Raindrop> raindrops;
    private List<SandParticle> sandParticles;
    
    private float cameraOffsetX;
    private float cameraOffsetY;
    private float cameraZoom;
    
    private float targetCameraOffsetX;
    private float targetCameraOffsetY;
    private float targetCameraZoom;
    
    private float lightningFlashAlpha;
    private float stormDarkness;
    
    private static final int TILE_SIZE = 64;
    private static final float VIEW_SCALE = 0.5f;
    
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
        for (int i = 0; i < 500; i++) {
            Raindrop drop = new Raindrop();
            drop.x = random.nextFloat() * viewWidth;
            drop.y = random.nextFloat() * viewHeight;
            drop.speed = 300 + random.nextFloat() * 200;
            drop.length = 10 + random.nextFloat() * 15;
            raindrops.add(drop);
        }
        
        for (int i = 0; i < 300; i++) {
            SandParticle particle = new SandParticle();
            particle.x = random.nextFloat() * viewWidth;
            particle.y = random.nextFloat() * viewHeight;
            particle.speed = 100 + random.nextFloat() * 150;
            particle.size = 1 + random.nextFloat() * 3;
            particle.alpha = random.nextFloat() * 0.5f;
            sandParticles.add(particle);
        }
    }
    
    public void render(Graphics2D g, Game.GameState state) {
        if (buffer == null || buffer.getWidth() != viewWidth || buffer.getHeight() != viewHeight) {
            buffer = new BufferedImage(viewWidth, viewHeight, BufferedImage.TYPE_INT_ARGB);
            bufferG = buffer.createGraphics();
            bufferG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        }
        
        switch (state) {
            case MENU:
                game.getUIManager().renderMenu(bufferG);
                break;
            case PLAYING:
                renderGame(bufferG);
                break;
            case PAUSED:
                renderGame(bufferG);
                game.getUIManager().renderPaused(bufferG);
                break;
            case GAMEOVER:
                renderGame(bufferG);
                game.getUIManager().renderGameOver(bufferG);
                break;
        }
        
        g.drawImage(buffer, 0, 0, null);
    }
    
    private void renderGame(Graphics2D g) {
        Drone drone = game.getDrone();
        Terrain terrain = game.getTerrain();
        WeatherSystem weather = game.getWeatherSystem();
        CameraSystem camera = game.getCameraSystem();
        
        float ambientLight = weather.getAmbientLight();
        float visibility = weather.getVisibility();
        
        float centerX = drone.getX();
        float centerY = drone.getY();
        
        float screenCenterX = viewWidth / 2.0f;
        float screenCenterY = viewHeight / 2.0f;
        
        targetCameraZoom = VIEW_SCALE / camera.getZoom();
        cameraZoom += (targetCameraZoom - cameraZoom) * 5.0f * (1.0f / 60.0f);
        
        float shakeX = camera.getViewShakeX() * 2;
        float shakeY = camera.getViewShakeY() * 2;
        
        final float fCenterX = centerX;
        final float fCenterY = centerY;
        final float fCameraZoom = cameraZoom;
        final float fShakeX = shakeX;
        final float fShakeY = shakeY;
        
        Function<Float, Float> worldToScreenX = (Float x) -> screenCenterX + (x - fCenterX) * fCameraZoom + fShakeX;
        Function<Float, Float> worldToScreenY = (Float y) -> screenCenterY + (y - fCenterY) * fCameraZoom + fShakeY;
        
        renderSky(g, weather);
        
        renderTerrain(g, terrain, weather, drone, worldToScreenX, worldToScreenY);
        
        renderRuins(g, terrain, drone, weather, worldToScreenX, worldToScreenY);
        
        renderTargets(g, game.getTargetManager(), drone, weather, worldToScreenX, worldToScreenY);
        
        renderWeatherEffects(g, weather);
        
        adjustGlobalLighting(g, ambientLight);
        
        renderCameraOverlay(g, camera, weather);
        
        game.getUIManager().renderHUD(g);
    }
    
    private void renderSky(Graphics2D g, WeatherSystem weather) {
        WeatherSystem.WeatherState state = weather.getCurrentState();
        float cloudCoverage = weather.getCloudCoverage();
        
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
                skyTop = new Color(40, 40, 60);
                skyBottom = new Color(60, 60, 80);
                break;
            case THUNDERSTORM:
                if (weather.isLightningActive()) {
                    float intensity = weather.getLightningIntensity();
                    skyTop = new Color(
                        (int) (40 + intensity * 200),
                        (int) (40 + intensity * 200),
                        (int) (60 + intensity * 200)
                    );
                    skyBottom = new Color(
                        (int) (60 + intensity * 200),
                        (int) (60 + intensity * 200),
                        (int) (80 + intensity * 200)
                    );
                } else {
                    skyTop = new Color(20, 20, 30);
                    skyBottom = new Color(30, 30, 40);
                }
                break;
            default:
                skyTop = new Color(100, 150, 220);
                skyBottom = new Color(180, 210, 240);
        }
        
        GradientPaint skyGradient = new GradientPaint(
            0, 0, skyTop,
            0, viewHeight, skyBottom
        );
        g.setPaint(skyGradient);
        g.fillRect(0, 0, viewWidth, viewHeight);
        
        renderClouds(g, cloudCoverage, weather);
    }
    
    private void renderClouds(Graphics2D g, float coverage, WeatherSystem weather) {
        if (coverage < 0.1f) return;
        
        float time = System.currentTimeMillis() * 0.0001f;
        float windDir = weather.getWindDirection();
        
        int cloudCount = (int) (20 * coverage);
        
        for (int i = 0; i < cloudCount; i++) {
            float seed = i * 137.5f;
            float x = (float) (Math.sin(time + seed) * viewWidth + viewWidth * 0.5f + 
                               Math.cos(windDir) * time * 500) % viewWidth;
            float y = (float) (Math.cos(time * 0.7f + seed * 0.5f) * viewHeight * 0.3f + viewHeight * 0.1f);
            
            float size = 50 + (float) Math.sin(seed) * 30;
            float alpha = 0.1f + (float) Math.sin(time + seed) * 0.1f;
            alpha *= coverage;
            
            Color cloudColor = new Color(200, 200, 210, (int) (alpha * 255));
            g.setColor(cloudColor);
            
            g.fillOval((int) (x - size), (int) (y - size / 2), (int) (size * 2), (int) size);
            g.fillOval((int) (x - size * 0.7f), (int) (y - size * 0.3f), (int) (size * 1.4f), (int) (size * 0.7f));
        }
    }
    
    private void renderTerrain(Graphics2D g, Terrain terrain, WeatherSystem weather, 
                                Drone drone, java.util.function.Function<Float, Float> worldToScreenX,
                                java.util.function.Function<Float, Float> worldToScreenY) {
        float visibility = weather.getVisibility();
        float ambientLight = weather.getAmbientLight();
        
        float viewRadius = 400 * cameraZoom;
        int viewTiles = (int) (viewRadius / TILE_SIZE) + 2;
        
        int centerTileX = (int) (drone.getX() / TILE_SIZE);
        int centerTileY = (int) (drone.getY() / TILE_SIZE);
        
        for (int tx = centerTileX - viewTiles; tx <= centerTileX + viewTiles; tx++) {
            for (int ty = centerTileY - viewTiles; ty <= centerTileY + viewTiles; ty++) {
                int worldX = tx * TILE_SIZE;
                int worldY = ty * TILE_SIZE;
                
                if (worldX < 0 || worldX >= Terrain.WORLD_WIDTH || 
                    worldY < 0 || worldY >= Terrain.WORLD_HEIGHT) {
                    continue;
                }
                
                float screenX = worldToScreenX.apply((float) worldX);
                float screenY = worldToScreenY.apply((float) worldY);
                
                if (screenX < -TILE_SIZE * cameraZoom || screenX > viewWidth + TILE_SIZE * cameraZoom ||
                    screenY < -TILE_SIZE * cameraZoom || screenY > viewHeight + TILE_SIZE * cameraZoom) {
                    continue;
                }
                
                float height = terrain.getHeight(worldX, worldY);
                float ruinsValue = terrain.getRuinsValue(worldX, worldY);
                float moisture = terrain.getMoisture(worldX, worldY);
                
                float distFromCenter = (float) Math.sqrt(
                    Math.pow(worldX - drone.getX(), 2) + 
                    Math.pow(worldY - drone.getY(), 2)
                );
                
                float heightFactor = (height - Terrain.MIN_ELEVATION) / 
                                     (Terrain.MAX_ELEVATION - Terrain.MIN_ELEVATION);
                
                int r, gr, b;
                
                if (height < 0) {
                    r = (int) (30 + moisture * 30);
                    gr = (int) (40 + moisture * 40);
                    b = (int) (60 + moisture * 60);
                } else if (heightFactor < 0.4f) {
                    if (ruinsValue > 0.5f) {
                        r = (int) (100 + ruinsValue * 60);
                        gr = (int) (90 + ruinsValue * 50);
                        b = (int) (70 + ruinsValue * 40);
                    } else {
                        r = (int) (80 + heightFactor * 40);
                        gr = (int) (120 + heightFactor * 30);
                        b = (int) (60 + heightFactor * 20);
                    }
                } else if (heightFactor < 0.7f) {
                    r = (int) (120 + heightFactor * 50);
                    gr = (int) (110 + heightFactor * 40);
                    b = (int) (90 + heightFactor * 30);
                } else {
                    r = (int) (200 + heightFactor * 50);
                    gr = (int) (200 + heightFactor * 50);
                    b = (int) (210 + heightFactor * 40);
                }
                
                r = (int) (r * ambientLight);
                gr = (int) (gr * ambientLight);
                b = (int) (b * ambientLight);
                
                r = Math.max(0, Math.min(255, r));
                gr = Math.max(0, Math.min(255, gr));
                b = Math.max(0, Math.min(255, b));
                
                float distAlpha = 1.0f - (distFromCenter / (viewRadius * 1.5f));
                distAlpha = Math.max(0.1f, Math.min(1.0f, distAlpha)) * visibility;
                
                int alpha = (int) (distAlpha * 255);
                
                Color tileColor = new Color(r, gr, b, alpha);
                g.setColor(tileColor);
                
                int screenTileSize = (int) (TILE_SIZE * cameraZoom);
                g.fillRect((int) screenX, (int) screenY, screenTileSize + 1, screenTileSize + 1);
            }
        }
    }
    
    private void renderRuins(Graphics2D g, Terrain terrain, Drone drone, WeatherSystem weather,
                             java.util.function.Function<Float, Float> worldToScreenX,
                             java.util.function.Function<Float, Float> worldToScreenY) {
        float ambientLight = weather.getAmbientLight();
        float visibility = weather.getVisibility();
        
        for (Terrain.RuinStructure ruin : terrain.getRuins()) {
            float dx = ruin.centerX - drone.getX();
            float dy = ruin.centerY - drone.getY();
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            
            if (dist > 600) continue;
            
            float screenX = worldToScreenX.apply((float) ruin.centerX);
            float screenY = worldToScreenY.apply((float) ruin.centerY);
            
            float distAlpha = 1.0f - (dist / 600.0f);
            distAlpha = Math.max(0.1f, Math.min(1.0f, distAlpha)) * visibility;
            
            if (distAlpha < 0.1f) continue;
            
            int screenWidth = (int) (ruin.width * cameraZoom);
            int screenHeight = (int) (ruin.height * cameraZoom * 0.6f);
            int screenDepth = (int) (ruin.depth * cameraZoom * 0.3f);
            
            int baseR = (int) (120 * ambientLight);
            int baseG = (int) (100 * ambientLight);
            int baseB = (int) (80 * ambientLight);
            
            float damage = ruin.damage;
            
            if (ruin.type == Terrain.RuinType.TOWER) {
                int towerWidth = screenWidth / 3;
                Color towerColor = new Color(baseR, baseG, baseB, (int) (distAlpha * 255));
                g.setColor(towerColor);
                
                g.fillRect((int) (screenX - towerWidth / 2), 
                           (int) (screenY - screenHeight), 
                           towerWidth, 
                           screenHeight);
                
                if (damage < 0.7f) {
                    Color topColor = new Color((int) (baseR * 0.8), (int) (baseG * 0.8), (int) (baseB * 0.8), 
                                               (int) (distAlpha * 255));
                    g.setColor(topColor);
                    g.fillRect((int) (screenX - towerWidth / 2 - 5), 
                               (int) (screenY - screenHeight - 10), 
                               towerWidth + 10, 
                               15);
                }
            } else if (ruin.type == Terrain.RuinType.TEMPLE) {
                Color wallColor = new Color(baseR, baseG, baseB, (int) (distAlpha * 255));
                g.setColor(wallColor);
                
                g.fillRect((int) (screenX - screenWidth / 2), 
                           (int) (screenY - screenHeight / 2), 
                           screenWidth, 
                           screenHeight / 2);
                
                if (damage < 0.5f) {
                    Color roofColor = new Color((int) (baseR * 0.7), (int) (baseG * 0.6), (int) (baseB * 0.5), 
                                                 (int) (distAlpha * 255));
                    g.setColor(roofColor);
                    
                    int[] xPoints = {
                        (int) (screenX - screenWidth / 2 - 10),
                        (int) screenX,
                        (int) (screenX + screenWidth / 2 + 10)
                    };
                    int[] yPoints = {
                        (int) (screenY - screenHeight / 2),
                        (int) (screenY - screenHeight),
                        (int) (screenY - screenHeight / 2)
                    };
                    g.fillPolygon(xPoints, yPoints, 3);
                }
            } else if (ruin.type == Terrain.RuinType.BUILDING) {
                Color wallColor = new Color(baseR, baseG, baseB, (int) (distAlpha * 255));
                g.setColor(wallColor);
                
                g.fillRect((int) (screenX - screenWidth / 2), 
                           (int) (screenY - screenHeight), 
                           screenWidth, 
                           screenHeight);
                
                int windowSize = (int) (8 * cameraZoom);
                Color windowColor = new Color(30, 30, 50, (int) (distAlpha * 200));
                g.setColor(windowColor);
                
                for (int floor = 0; floor < 4; floor++) {
                    for (int col = 0; col < 3; col++) {
                        if (random.nextFloat() > damage) {
                            int wx = (int) (screenX - screenWidth / 2 + 10 + col * (screenWidth / 3));
                            int wy = (int) (screenY - screenHeight + 20 + floor * (screenHeight / 4));
                            g.fillRect(wx, wy, windowSize, windowSize);
                        }
                    }
                }
            } else if (ruin.type == Terrain.RuinType.PILLARS) {
                int pillarCount = 4;
                Color pillarColor = new Color(baseR, baseG, baseB, (int) (distAlpha * 255));
                g.setColor(pillarColor);
                
                for (int i = 0; i < pillarCount; i++) {
                    if (random.nextFloat() > damage * 0.5f) {
                        float angle = (float) (i * 2 * Math.PI / pillarCount);
                        float radius = screenWidth / 3;
                        
                        int px = (int) (screenX + Math.cos(angle) * radius);
                        int py = (int) (screenY - screenHeight + Math.sin(angle) * screenDepth);
                        
                        int pillarWidth = (int) (15 * cameraZoom);
                        
                        g.fillRect(px - pillarWidth / 2, py, pillarWidth, screenHeight);
                        
                        if (random.nextFloat() > damage) {
                            g.fillRect(px - pillarWidth, py - 10, pillarWidth * 2, 15);
                        }
                    }
                }
            }
        }
    }
    
    private void renderTargets(Graphics2D g, TargetManager targetManager, Drone drone, 
                                WeatherSystem weather,
                                java.util.function.Function<Float, Float> worldToScreenX,
                                java.util.function.Function<Float, Float> worldToScreenY) {
        float ambientLight = weather.getAmbientLight();
        
        for (TargetManager.Target target : targetManager.getTargets()) {
            if (!target.active) continue;
            
            float dx = target.x - drone.getX();
            float dy = target.y - drone.getY();
            float dz = target.z + target.floatOffset - drone.getZ();
            float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            
            if (dist > TargetManager.MAX_TARGET_DISTANCE) continue;
            
            float screenX = worldToScreenX.apply(target.x);
            float screenY = worldToScreenY.apply(target.y);
            
            float sizeFactor = 1.0f - (dist / TargetManager.MAX_TARGET_DISTANCE);
            float screenSize = target.size * cameraZoom * sizeFactor * 3;
            
            float visibility = target.currentVisibility * (0.5f + sizeFactor * 0.5f);
            if (visibility < 0.1f) continue;
            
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
                float pulse = (float) Math.sin(System.currentTimeMillis() * 0.005) * 0.3f + 0.7f;
                g.setColor(new Color(
                    targetColor.getRed(),
                    targetColor.getGreen(),
                    targetColor.getBlue(),
                    (int) (targetColor.getAlpha() * pulse)
                ));
                
                float glowSize = screenSize * 2;
                g.setColor(new Color(200, 150, 255, (int) (alpha * 0.3)));
                g.fillOval((int) (screenX - glowSize / 2), (int) (screenY - glowSize / 2), 
                           (int) glowSize, (int) glowSize);
                
                g.setColor(targetColor);
                g.fillOval((int) (screenX - screenSize / 2), (int) (screenY - screenSize / 2), 
                           (int) screenSize, (int) screenSize);
            } else if (target.type == TargetManager.TargetType.GHOST_FIGURE) {
                float flicker = (float) Math.random() * 0.3f + 0.7f;
                g.setColor(new Color(
                    targetColor.getRed(),
                    targetColor.getGreen(),
                    targetColor.getBlue(),
                    (int) (targetColor.getAlpha() * flicker)
                ));
                
                int ghostWidth = (int) screenSize;
                int ghostHeight = (int) (screenSize * 1.5);
                
                g.fillOval((int) (screenX - ghostWidth / 2), (int) (screenY - ghostHeight / 2), 
                           ghostWidth, ghostHeight);
                
                g.fillRect((int) (screenX - ghostWidth / 3), (int) screenY, 
                           (int) (ghostWidth * 0.66), (int) (ghostHeight * 0.6));
            } else {
                g.setColor(targetColor);
                
                AffineTransform transform = new AffineTransform();
                transform.translate(screenX, screenY);
                transform.rotate(target.rotation);
                
                int size = (int) screenSize;
                g.fillRect(-size / 2, -size / 2, size, size);
            }
            
            if (target.rarity < 0.2f) {
                float starAlpha = (float) Math.sin(System.currentTimeMillis() * 0.01) * 0.5f + 0.5f;
                g.setColor(new Color(255, 255, 100, (int) (starAlpha * 150)));
                
                int starX = (int) (screenX - screenSize);
                int starY = (int) (screenY - screenSize);
                
                g.drawLine(starX - 3, starY, starX + 3, starY);
                g.drawLine(starX, starY - 3, starX, starY + 3);
            }
        }
    }
    
    private void renderWeatherEffects(Graphics2D g, WeatherSystem weather) {
        float rainIntensity = weather.getRainIntensity();
        float sandstormIntensity = weather.getSandstormIntensity();
        float windSpeed = weather.getWindSpeed();
        float windDir = weather.getWindDirection();
        
        if (rainIntensity > 0.05f) {
            float windX = (float) Math.cos(windDir) * windSpeed * 2;
            float windY = (float) Math.sin(windDir) * windSpeed * 2;
            
            for (Raindrop drop : raindrops) {
                if (random.nextFloat() > rainIntensity) continue;
                
                drop.x += (windX + 50) * (1.0f / 60.0f);
                drop.y += drop.speed * (1.0f / 60.0f);
                
                if (drop.y > viewHeight) {
                    drop.y = -20;
                    drop.x = random.nextFloat() * viewWidth;
                }
                if (drop.x > viewWidth) {
                    drop.x = 0;
                }
                if (drop.x < 0) {
                    drop.x = viewWidth;
                }
                
                int alpha = (int) (rainIntensity * 150);
                g.setColor(new Color(180, 200, 220, alpha));
                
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
            float windX = (float) Math.cos(windDir) * windSpeed * 3;
            float windY = (float) Math.sin(windDir) * windSpeed * 3;
            
            for (SandParticle particle : sandParticles) {
                if (random.nextFloat() > sandstormIntensity * 0.8f) continue;
                
                particle.x += windX * (1.0f / 60.0f);
                particle.y += windY * (1.0f / 60.0f);
                
                if (particle.y > viewHeight) {
                    particle.y = -10;
                    particle.x = random.nextFloat() * viewWidth;
                }
                if (particle.x > viewWidth) {
                    particle.x = 0;
                }
                if (particle.x < 0) {
                    particle.x = viewWidth;
                }
                
                int alpha = (int) (sandstormIntensity * particle.alpha * 200);
                g.setColor(new Color(180, 150, 100, alpha));
                
                g.fill(new Ellipse2D.Float(
                    particle.x, particle.y,
                    particle.size, particle.size
                ));
            }
        }
        
        if (weather.isLightningActive()) {
            float intensity = weather.getLightningIntensity();
            int flashAlpha = (int) (intensity * 80);
            
            g.setColor(new Color(200, 200, 255, flashAlpha));
            g.fillRect(0, 0, viewWidth, viewHeight);
            
            int lx = (int) ((weather.getLightningX() - game.getDrone().getX()) * cameraZoom + viewWidth / 2);
            int ly = 50 + random.nextInt(100);
            
            g.setColor(new Color(255, 255, 255, 200));
            g.setStroke(new BasicStroke(3));
            
            int currentX = lx;
            int currentY = ly;
            
            while (currentY < viewHeight) {
                int nextX = currentX + (random.nextInt(40) - 20);
                int nextY = currentY + random.nextInt(50) + 20;
                
                g.drawLine(currentX, currentY, nextX, nextY);
                
                currentX = nextX;
                currentY = nextY;
            }
            
            g.setStroke(new BasicStroke(1));
        }
        
        if (sandstormIntensity > 0.2f) {
            int fogAlpha = (int) (sandstormIntensity * 100);
            g.setColor(new Color(150, 120, 80, fogAlpha));
            g.fillRect(0, 0, viewWidth, viewHeight);
        }
    }
    
    private void adjustGlobalLighting(Graphics2D g, float ambientLight) {
        if (ambientLight < 0.8f) {
            int darkness = (int) ((1.0f - ambientLight) * 150);
            g.setColor(new Color(0, 0, 0, darkness));
            g.fillRect(0, 0, viewWidth, viewHeight);
        }
    }
    
    private void renderCameraOverlay(Graphics2D g, CameraSystem camera, WeatherSystem weather) {
        float vignetting = 0.3f;
        
        GradientPaint vignetteX = new GradientPaint(
            0, 0, new Color(0, 0, 0, (int) (vignetting * 255)),
            viewWidth / 4, 0, new Color(0, 0, 0, 0),
            true
        );
        
        g.setPaint(vignetteX);
        g.fillRect(0, 0, viewWidth, viewHeight);
        
        float exposure = camera.getExposure();
        if (exposure != 0) {
            if (exposure > 0) {
                int brightAlpha = (int) (Math.min(Math.abs(exposure) * 30, 100));
                g.setColor(new Color(255, 255, 255, brightAlpha));
            } else {
                int darkAlpha = (int) (Math.min(Math.abs(exposure) * 30, 150));
                g.setColor(new Color(0, 0, 0, darkAlpha));
            }
            g.fillRect(0, 0, viewWidth, viewHeight);
        }
        
        if (weather.getSandstormIntensity() > 0.1f) {
            g.setColor(new Color(180, 150, 100, 20));
            g.fillRect(0, 0, viewWidth, viewHeight);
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
