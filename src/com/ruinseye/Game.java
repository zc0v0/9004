package com.ruinseye;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferStrategy;

public class Game extends Canvas implements Runnable {
    public static final int WIDTH = 1280;
    public static final int HEIGHT = 720;
    public static final String TITLE = "遗迹之眼 - Eye of Ruins";
    
    private boolean running = false;
    private Thread thread;
    
    private GameState gameState;
    private InputManager inputManager;
    private Renderer renderer;
    private Drone drone;
    private Terrain terrain;
    private WeatherSystem weatherSystem;
    private CameraSystem cameraSystem;
    private BatterySystem batterySystem;
    private TargetManager targetManager;
    private UIManager uiManager;
    
    public enum GameState {
        MENU, PLAYING, PAUSED, GAMEOVER
    }
    
    public Game() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setMinimumSize(new Dimension(WIDTH, HEIGHT));
        setMaximumSize(new Dimension(WIDTH, HEIGHT));
        
        initSystems();
        
        JFrame frame = new JFrame(TITLE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(this, BorderLayout.CENTER);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setVisible(true);
        
        requestFocus();
    }
    
    private void initSystems() {
        gameState = GameState.MENU;
        inputManager = new InputManager(this);
        renderer = new Renderer(this);
        drone = new Drone();
        terrain = new Terrain();
        weatherSystem = new WeatherSystem();
        cameraSystem = new CameraSystem();
        batterySystem = new BatterySystem();
        targetManager = new TargetManager(terrain);
        uiManager = new UIManager(this);
    }
    
    public synchronized void start() {
        if (running) return;
        running = true;
        thread = new Thread(this, "GameThread");
        thread.start();
    }
    
    public synchronized void stop() {
        if (!running) return;
        running = false;
        try {
            thread.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public void run() {
        long lastTime = System.nanoTime();
        double nsPerTick = 1000000000.0 / 60.0;
        double delta = 0;
        long timer = System.currentTimeMillis();
        int frames = 0;
        int ticks = 0;
        
        while (running) {
            long now = System.nanoTime();
            delta += (now - lastTime) / nsPerTick;
            lastTime = now;
            
            while (delta >= 1) {
                tick();
                ticks++;
                delta--;
            }
            render();
            frames++;
            
            if (System.currentTimeMillis() - timer > 1000) {
                timer += 1000;
                System.out.println("FPS: " + frames + " | TICKS: " + ticks);
                frames = 0;
                ticks = 0;
            }
        }
        stop();
    }
    
    private void tick() {
        if (gameState == GameState.PLAYING) {
            float deltaTime = 1.0f / 60.0f;
            
            inputManager.tick();
            weatherSystem.tick(deltaTime);
            drone.tick(deltaTime, inputManager, weatherSystem);
            cameraSystem.tick(deltaTime, inputManager, drone);
            batterySystem.tick(deltaTime, drone);
            targetManager.tick(deltaTime, weatherSystem);
            
            checkGameConditions();
        }
    }
    
    private void render() {
        BufferStrategy bs = getBufferStrategy();
        if (bs == null) {
            createBufferStrategy(3);
            return;
        }
        
        Graphics2D g = (Graphics2D) bs.getDrawGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        renderer.render(g, gameState);
        
        g.dispose();
        bs.show();
    }
    
    private void checkGameConditions() {
        if (batterySystem.isDead()) {
            gameState = GameState.GAMEOVER;
        }
        if (drone.isCrashed()) {
            gameState = GameState.GAMEOVER;
        }
    }
    
    public void startGame() {
        gameState = GameState.PLAYING;
        resetGame();
    }
    
    private void resetGame() {
        drone.reset();
        batterySystem.reset();
        targetManager.reset();
        weatherSystem.reset();
        cameraSystem.reset();
    }
    
    public GameState getGameState() {
        return gameState;
    }
    
    public void setGameState(GameState gameState) {
        this.gameState = gameState;
    }
    
    public Drone getDrone() {
        return drone;
    }
    
    public Terrain getTerrain() {
        return terrain;
    }
    
    public WeatherSystem getWeatherSystem() {
        return weatherSystem;
    }
    
    public CameraSystem getCameraSystem() {
        return cameraSystem;
    }
    
    public BatterySystem getBatterySystem() {
        return batterySystem;
    }
    
    public TargetManager getTargetManager() {
        return targetManager;
    }
    
    public UIManager getUIManager() {
        return uiManager;
    }
    
    public static void main(String[] args) {
        System.setProperty("sun.java2d.opengl", "true");
        new Game().start();
    }
}
