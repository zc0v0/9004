package com.ruinseye;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;

public class InputManager implements KeyListener, MouseListener, MouseMotionListener, MouseWheelListener {
    
    private Game game;
    
    private boolean[] keys;
    private boolean[] keysPressed;
    private boolean[] keysReleased;
    
    private int mouseX;
    private int mouseY;
    private boolean[] mouseButtons;
    private boolean[] mouseButtonsPressed;
    private boolean[] mouseButtonsReleased;
    private int mouseWheel;
    
    public InputManager(Game game) {
        this.game = game;
        this.keys = new boolean[256];
        this.keysPressed = new boolean[256];
        this.keysReleased = new boolean[256];
        this.mouseButtons = new boolean[5];
        this.mouseButtonsPressed = new boolean[5];
        this.mouseButtonsReleased = new boolean[5];
        
        game.addKeyListener(this);
        game.addMouseListener(this);
        game.addMouseMotionListener(this);
        game.addMouseWheelListener(this);
    }
    
    public void tick() {
        System.arraycopy(keys, 0, keysPressed, 0, keys.length);
        System.arraycopy(keys, 0, keysReleased, 0, keys.length);
        System.arraycopy(mouseButtons, 0, mouseButtonsPressed, 0, mouseButtons.length);
        System.arraycopy(mouseButtons, 0, mouseButtonsReleased, 0, mouseButtons.length);
        mouseWheel = 0;
    }
    
    public boolean isKeyDown(int keyCode) {
        return keys[keyCode];
    }
    
    public boolean isKeyPressed(int keyCode) {
        return keys[keyCode] && !keysPressed[keyCode];
    }
    
    public boolean isKeyReleased(int keyCode) {
        return !keys[keyCode] && keysReleased[keyCode];
    }
    
    public boolean isMouseButtonDown(int button) {
        return mouseButtons[button];
    }
    
    public boolean isMouseButtonPressed(int button) {
        return mouseButtons[button] && !mouseButtonsPressed[button];
    }
    
    public boolean isMouseButtonReleased(int button) {
        return !mouseButtons[button] && mouseButtonsReleased[button];
    }
    
    public int getMouseX() {
        return mouseX;
    }
    
    public int getMouseY() {
        return mouseY;
    }
    
    public int getMouseWheel() {
        return mouseWheel;
    }
    
    public float getThrottleInput() {
        float input = 0;
        if (isKeyDown(KeyEvent.VK_W)) input += 1;
        if (isKeyDown(KeyEvent.VK_S)) input -= 1;
        return input;
    }
    
    public float getRollInput() {
        float input = 0;
        if (isKeyDown(KeyEvent.VK_D)) input += 1;
        if (isKeyDown(KeyEvent.VK_A)) input -= 1;
        return input;
    }
    
    public float getPitchInput() {
        float input = 0;
        if (isKeyDown(KeyEvent.VK_UP)) input -= 1;
        if (isKeyDown(KeyEvent.VK_DOWN)) input += 1;
        return input;
    }
    
    public float getYawInput() {
        float input = 0;
        if (isKeyDown(KeyEvent.VK_E)) input += 1;
        if (isKeyDown(KeyEvent.VK_Q)) input -= 1;
        return input;
    }
    
    public boolean isCameraCapture() {
        return isKeyPressed(KeyEvent.VK_SPACE) || isMouseButtonPressed(0);
    }
    
    public boolean isZoomIn() {
        return isKeyPressed(KeyEvent.VK_R) || mouseWheel > 0;
    }
    
    public boolean isZoomOut() {
        return isKeyPressed(KeyEvent.VK_F) || mouseWheel < 0;
    }
    
    public boolean isExposureUp() {
        return isKeyPressed(KeyEvent.VK_PAGE_UP);
    }
    
    public boolean isExposureDown() {
        return isKeyPressed(KeyEvent.VK_PAGE_DOWN);
    }
    
    public boolean isFocusUp() {
        return isKeyPressed(KeyEvent.VK_RIGHT);
    }
    
    public boolean isFocusDown() {
        return isKeyPressed(KeyEvent.VK_LEFT);
    }
    
    public boolean isStabilize() {
        return isKeyDown(KeyEvent.VK_SHIFT);
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() < 256) {
            keys[e.getKeyCode()] = true;
        }
        
        if (isKeyPressed(KeyEvent.VK_ESCAPE)) {
            if (game.getGameState() == Game.GameState.PLAYING) {
                game.setGameState(Game.GameState.PAUSED);
            } else if (game.getGameState() == Game.GameState.PAUSED) {
                game.setGameState(Game.GameState.PLAYING);
            }
        }
        
        if (isKeyPressed(KeyEvent.VK_ENTER) && game.getGameState() == Game.GameState.MENU) {
            game.startGame();
        }
        
        if (isKeyPressed(KeyEvent.VK_R) && game.getGameState() == Game.GameState.GAMEOVER) {
            game.startGame();
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() < 256) {
            keys[e.getKeyCode()] = false;
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (e.getButton() < 5) {
            mouseButtons[e.getButton()] = true;
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (e.getButton() < 5) {
            mouseButtons[e.getButton()] = false;
        }
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
    }

    @Override
    public void mouseWheelMoved(MouseWheelEvent e) {
        mouseWheel = e.getWheelRotation();
    }
}
