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
    
    private boolean gameSystemsInitialized;
    
    private Rectangle startButton;
    private Rectangle exitButton;
    
    public enum GameState {
        MENU, PLAYING, PAUSED, GAMEOVER
    }
    
    public Game() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setMinimumSize(new Dimension(WIDTH, HEIGHT));
        setMaximumSize(new Dimension(WIDTH, HEIGHT));
        
        startButton = new Rectangle(WIDTH / 2 - 100, HEIGHT / 2 - 30, 200, 50);
        exitButton = new Rectangle(WIDTH / 2 - 100, HEIGHT / 2 + 50, 200, 50);
        
        gameState = GameState.MENU;
        gameSystemsInitialized = false;
        
        initMenuOnly();
        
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
    
    private void initMenuOnly() {
        inputManager = new InputManager(this);
        renderer = new Renderer(this);
        uiManager = new UIManager(this);
    }
    
    private void initGameSystems() {
        if (gameSystemsInitialized) return;
        
        System.out.println("正在初始化游戏系统...");
        
        drone = new Drone();
        terrain = new Terrain();
        weatherSystem = new WeatherSystem();
        cameraSystem = new CameraSystem();
        batterySystem = new BatterySystem();
        targetManager = new TargetManager(terrain);
        
        gameSystemsInitialized = true;
        
        System.out.println("游戏系统初始化完成！");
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
        inputManager.tick();
        
        checkMenuButtons();
        
        if (gameState == GameState.PLAYING && gameSystemsInitialized) {
            float deltaTime = 1.0f / 60.0f;
            
            weatherSystem.tick(deltaTime);
            drone.tick(deltaTime, inputManager, weatherSystem);
            cameraSystem.tick(deltaTime, inputManager, drone);
            batterySystem.tick(deltaTime, drone);
            targetManager.tick(deltaTime, weatherSystem);
            
            checkGameConditions();
            
            if (inputManager.isCameraCapture() && cameraSystem.canCapture()) {
                cameraSystem.capture();
                int captured = targetManager.checkCapture(drone, cameraSystem, weatherSystem);
                if (captured > 0) {
                    System.out.println("抓拍成功！捕获 " + captured + " 个目标");
                }
            }
        }
    }
    
    private void checkMenuButtons() {
        if (gameState == GameState.MENU) {
            if (inputManager.isMouseButtonPressed(0)) {
                int mx = inputManager.getMouseX();
                int my = inputManager.getMouseY();
                
                if (startButton.contains(mx, my)) {
                    System.out.println("开始游戏按钮被点击");
                    startGame();
                }
                if (exitButton.contains(mx, my)) {
                    System.exit(0);
                }
            }
            
            if (inputManager.isKeyPressed(java.awt.event.KeyEvent.VK_ENTER)) {
                startGame();
            }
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
        
        if (gameState == GameState.MENU) {
            renderMenuWithButtons(g);
        } else {
            renderer.render(g, gameState);
        }
        
        g.dispose();
        bs.show();
    }
    
    private void renderMenuWithButtons(Graphics2D g) {
        int width = WIDTH;
        int height = HEIGHT;
        
        g.setColor(new Color(20, 20, 40));
        g.fillRect(0, 0, width, height);
        
        float time = System.currentTimeMillis() * 0.001f;
        g.setColor(new Color(40, 40, 60, 50));
        for (int i = 0; i < 15; i++) {
            int x = (int) (Math.sin(time * 0.5 + i * 0.7) * width / 3 + width / 2);
            int y = (int) (Math.cos(time * 0.3 + i * 0.5) * height / 4 + height / 2);
            int size = 30 + (int) (Math.sin(time * 0.8 + i) * 15);
            g.fillOval(x - size / 2, y - size / 2, size, size);
        }
        
        g.setColor(new Color(255, 200, 100));
        g.setFont(new Font("Arial", Font.BOLD, 64));
        String title = "遗迹之眼";
        FontMetrics fm = g.getFontMetrics();
        int titleX = (width - fm.stringWidth(title)) / 2;
        g.drawString(title, titleX, height / 4 + 30);
        
        g.setColor(new Color(180, 180, 200));
        g.setFont(new Font("Arial", Font.ITALIC, 28));
        String subtitle = "Eye of Ruins";
        FontMetrics fmSub = g.getFontMetrics();
        int subX = (width - fmSub.stringWidth(subtitle)) / 2;
        g.drawString(subtitle, subX, height / 4 + 80);
        
        g.setFont(new Font("Arial", Font.BOLD, 24));
        
        int mx = inputManager.getMouseX();
        int my = inputManager.getMouseY();
        
        drawButton(g, startButton, "开始游戏", mx, my);
        
        drawButton(g, exitButton, "退出游戏", mx, my);
        
        g.setColor(new Color(150, 150, 180));
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        String helpText = "点击按钮或按 ENTER 开始游戏";
        FontMetrics fmHelp = g.getFontMetrics();
        g.drawString(helpText, (width - fmHelp.stringWidth(helpText)) / 2, height - 100);
    }
    
    private void drawButton(Graphics2D g, Rectangle rect, String text, int mx, int my) {
        boolean hover = rect.contains(mx, my);
        
        if (hover) {
            g.setColor(new Color(80, 100, 150, 200));
        } else {
            g.setColor(new Color(60, 70, 100, 180));
        }
        g.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
        
        g.setColor(new Color(100, 120, 180));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 10, 10);
        g.setStroke(new BasicStroke(1));
        
        g.setColor(hover ? new Color(255, 220, 150) : Color.WHITE);
        FontMetrics fm = g.getFontMetrics();
        int textX = rect.x + (rect.width - fm.stringWidth(text)) / 2;
        int textY = rect.y + (rect.height - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, textX, textY);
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
        if (!gameSystemsInitialized) {
            initGameSystems();
        }
        gameState = GameState.PLAYING;
        resetGame();
        requestFocus();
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
    
    public Rectangle getStartButton() {
        return startButton;
    }
    
    public Rectangle getExitButton() {
        return exitButton;
    }
    
    public boolean isGameSystemsInitialized() {
        return gameSystemsInitialized;
    }
    
    public static void main(String[] args) {
        System.setProperty("sun.java2d.opengl", "true");
        SwingUtilities.invokeLater(() -> {
            new Game().start();
        });
    }
}
