package com.ruinseye;

import java.awt.*;
import java.awt.geom.Rectangle2D;

public class UIManager {
    
    private Game game;
    private Font titleFont;
    private Font subtitleFont;
    private Font hudFont;
    private Font infoFont;
    
    private float flashAlpha;
    private float warningFlash;
    private float comboFlash;
    
    public UIManager(Game game) {
        this.game = game;
        this.titleFont = new Font("Arial", Font.BOLD, 48);
        this.subtitleFont = new Font("Arial", Font.ITALIC, 24);
        this.hudFont = new Font("Consolas", Font.BOLD, 16);
        this.infoFont = new Font("Arial", Font.PLAIN, 14);
    }
    
    public void renderMenu(Graphics2D g) {
        int width = Game.WIDTH;
        int height = Game.HEIGHT;
        
        g.setColor(new Color(20, 20, 40));
        g.fillRect(0, 0, width, height);
        
        drawBackgroundEffect(g, width, height);
        
        g.setColor(new Color(255, 200, 100));
        g.setFont(titleFont);
        String title = "遗迹之眼";
        FontMetrics fm = g.getFontMetrics();
        int titleX = (width - fm.stringWidth(title)) / 2;
        g.drawString(title, titleX, height / 3);
        
        g.setColor(new Color(180, 180, 200));
        g.setFont(subtitleFont);
        String subtitle = "Eye of Ruins";
        FontMetrics fmSub = g.getFontMetrics();
        int subX = (width - fmSub.stringWidth(subtitle)) / 2;
        g.drawString(subtitle, subX, height / 3 + 50);
        
        g.setColor(new Color(255, 255, 255, 200));
        g.setFont(infoFont);
        String startMsg = "按 ENTER 开始游戏";
        FontMetrics fmInfo = g.getFontMetrics();
        int startX = (width - fmInfo.stringWidth(startMsg)) / 2;
        g.drawString(startMsg, startX, height / 2 + 50);
        
        drawControlsHelp(g, width, height);
    }
    
    private void drawBackgroundEffect(Graphics2D g, int width, int height) {
        g.setColor(new Color(40, 40, 60, 50));
        for (int i = 0; i < 20; i++) {
            int x = (int) (Math.sin(System.currentTimeMillis() * 0.001 + i) * width / 3 + width / 2);
            int y = (int) (Math.cos(System.currentTimeMillis() * 0.0007 + i * 0.5) * height / 4 + height / 2);
            int size = 20 + (int) (Math.sin(System.currentTimeMillis() * 0.002 + i) * 10);
            g.fillOval(x - size / 2, y - size / 2, size, size);
        }
    }
    
    private void drawControlsHelp(Graphics2D g, int width, int height) {
        g.setColor(new Color(200, 200, 220, 180));
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        
        int startY = height - 180;
        int startX = 50;
        
        String[] controls = {
            "飞行控制:",
            "  W/S - 上升/下降",
            "  A/D - 左右横滚",
            "  方向键↑/↓ - 前后俯仰",
            "  Q/E - 旋转",
            "  SHIFT - 开启/关闭稳定模式",
            "",
            "相机控制:",
            "  空格/鼠标左键 - 拍照",
            "  R/滚轮上 - 放大",
            "  F/滚轮下 - 缩小",
            "  ←/→ - 手动调焦",
            "  PageUp/PageDown - 调整曝光",
            "",
            "其他:",
            "  ESC - 暂停"
        };
        
        int col1X = 50;
        int col2X = width / 2 + 50;
        
        for (int i = 0; i < controls.length; i++) {
            if (i < 8) {
                g.drawString(controls[i], col1X, startY + i * 18);
            } else if (i < 16) {
                g.drawString(controls[i], col2X, startY + (i - 8) * 18);
            }
        }
    }
    
    public void renderHUD(Graphics2D g) {
        int width = Game.WIDTH;
        int height = Game.HEIGHT;
        
        Drone drone = game.getDrone();
        BatterySystem battery = game.getBatterySystem();
        CameraSystem camera = game.getCameraSystem();
        WeatherSystem weather = game.getWeatherSystem();
        TargetManager targets = game.getTargetManager();
        
        g.setFont(hudFont);
        
        drawBatteryIndicator(g, 20, 20, battery);
        drawFlightInfo(g, 20, 80, drone, weather);
        drawCameraInfo(g, width - 200, 20, camera);
        drawScoreInfo(g, width / 2 - 100, 20, targets);
        drawWeatherInfo(g, 20, height - 60, weather);
        drawCrosshair(g, width / 2, height / 2);
        
        if (camera.isFlashActive()) {
            g.setColor(new Color(255, 255, 255, 150));
            g.fillRect(0, 0, width, height);
        }
        
        if (battery.isCriticalBattery()) {
            warningFlash = (float) Math.sin(System.currentTimeMillis() * 0.01) * 0.5f + 0.5f;
            g.setColor(new Color(255, 0, 0, (int) (warningFlash * 50)));
            g.fillRect(0, 0, width, height);
            
            g.setColor(Color.RED);
            g.setFont(new Font("Arial", Font.BOLD, 36));
            String warning = "电池警告！";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(warning, (width - fm.stringWidth(warning)) / 2, height / 2);
        } else if (battery.isLowBattery()) {
            warningFlash = (float) Math.sin(System.currentTimeMillis() * 0.005) * 0.5f + 0.5f;
            g.setColor(new Color(255, 150, 0, (int) (warningFlash * 30)));
            g.fillRect(0, 0, width, height);
        }
        
        if (targets.getCombo() > 1) {
            comboFlash = (float) Math.sin(System.currentTimeMillis() * 0.02) * 0.5f + 0.5f;
            g.setColor(new Color(255, 200, 50, (int) (comboFlash * 100)));
            g.setFont(new Font("Arial", Font.BOLD, 48));
            String comboText = "连击 x" + targets.getCombo();
            FontMetrics fm = g.getFontMetrics();
            g.drawString(comboText, (width - fm.stringWidth(comboText)) / 2, height / 2 - 100);
        }
    }
    
    private void drawBatteryIndicator(Graphics2D g, int x, int y, BatterySystem battery) {
        int barWidth = 150;
        int barHeight = 20;
        
        float percentage = battery.getBatteryPercentage();
        
        Color barColor;
        if (percentage > 50) {
            barColor = new Color(0, 200, 100);
        } else if (percentage > 20) {
            barColor = new Color(255, 200, 0);
        } else {
            barColor = new Color(255, 50, 50);
        }
        
        g.setColor(new Color(50, 50, 70, 200));
        g.fillRoundRect(x, y, barWidth + 4, barHeight + 4, 5, 5);
        
        g.setColor(new Color(30, 30, 50));
        g.fillRoundRect(x + 2, y + 2, barWidth, barHeight, 3, 3);
        
        g.setColor(barColor);
        g.fillRoundRect(x + 2, y + 2, (int) (barWidth * percentage / 100.0f), barHeight, 3, 3);
        
        g.setColor(Color.WHITE);
        String batText = String.format("电量: %.1f%%", percentage);
        g.drawString(batText, x, y - 5);
        
        float timeLeft = battery.getEstimatedRemainingTime();
        if (timeLeft < Float.MAX_VALUE) {
            String timeText = String.format("剩余: %.0f秒", timeLeft);
            g.drawString(timeText, x + barWidth + 10, y + barHeight / 2 + 5);
        }
    }
    
    private void drawFlightInfo(Graphics2D g, int x, int y, Drone drone, WeatherSystem weather) {
        g.setColor(new Color(50, 50, 70, 150));
        g.fillRoundRect(x - 10, y - 10, 180, 140, 5, 5);
        
        g.setColor(Color.WHITE);
        
        g.drawString(String.format("高度: %.1fm", drone.getZ()), x, y);
        g.drawString(String.format("速度: %.1f m/s", drone.getSpeed()), x, y + 20);
        
        float tiltDeg = (float) Math.toDegrees(drone.getTiltMagnitude());
        g.setColor(tiltDeg > 30 ? Color.RED : Color.WHITE);
        g.drawString(String.format("倾斜: %.1f°", tiltDeg), x, y + 40);
        
        g.setColor(Color.WHITE);
        g.drawString(String.format("模式: %s", drone.isStabilizeEnabled() ? "稳定" : "手动"), x, y + 60);
        
        g.setColor(new Color(150, 200, 255));
        g.drawString(String.format("风速: %.1f m/s", weather.getWindSpeed()), x, y + 80);
        g.drawString(String.format("天气: %s", getWeatherName(weather.getCurrentState())), x, y + 100);
        
        if (weather.isLightningActive()) {
            g.setColor(Color.YELLOW);
            g.drawString("⚡ 闪电中!", x, y + 120);
        }
    }
    
    private String getWeatherName(WeatherSystem.WeatherState state) {
        switch (state) {
            case CALM: return "晴朗";
            case WINDY: return "多风";
            case STORM: return "风暴";
            case THUNDERSTORM: return "雷暴";
            default: return "未知";
        }
    }
    
    private void drawCameraInfo(Graphics2D g, int x, int y, CameraSystem camera) {
        g.setColor(new Color(50, 50, 70, 150));
        g.fillRoundRect(x - 10, y - 10, 180, 120, 5, 5);
        
        g.setColor(Color.WHITE);
        
        g.drawString("--- 相机 ---", x, y);
        g.drawString(String.format("焦距: %.0fm", camera.getFocus()), x, y + 20);
        g.drawString(String.format("曝光: %+.1f", camera.getExposure()), x, y + 40);
        g.drawString(String.format("变焦: x%.1f", camera.getZoom()), x, y + 60);
        
        if (!camera.canCapture()) {
            g.setColor(Color.ORANGE);
            g.drawString(String.format("冷却: %.1fs", camera.getCaptureCooldown()), x, y + 80);
        } else {
            g.setColor(Color.GREEN);
            g.drawString("准备就绪", x, y + 80);
        }
        
        g.setColor(Color.WHITE);
        g.drawString(String.format("照片: %d张", camera.getPhotoCount()), x, y + 100);
    }
    
    private void drawScoreInfo(Graphics2D g, int x, int y, TargetManager targets) {
        g.setColor(new Color(50, 50, 70, 150));
        g.fillRoundRect(x - 10, y - 10, 200, 50, 5, 5);
        
        g.setColor(new Color(255, 200, 100));
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString(String.format("得分: %,d", targets.getScore()), x, y + 25);
    }
    
    private void drawWeatherInfo(Graphics2D g, int x, int y, WeatherSystem weather) {
        g.setColor(new Color(50, 50, 70, 150));
        g.fillRoundRect(x - 10, y - 10, 300, 50, 5, 5);
        
        float visibility = weather.getVisibility() * 100;
        float sandstorm = weather.getSandstormIntensity() * 100;
        float rain = weather.getRainIntensity() * 100;
        
        g.setColor(Color.WHITE);
        g.drawString(String.format("能见度: %.0f%% | 沙尘: %.0f%% | 降雨: %.0f%%", 
            visibility, sandstorm, rain), x, y + 20);
    }
    
    private void drawCrosshair(Graphics2D g, int x, int y) {
        g.setColor(new Color(255, 255, 255, 150));
        
        int size = 20;
        int gap = 5;
        
        g.drawLine(x - size, y, x - gap, y);
        g.drawLine(x + gap, y, x + size, y);
        g.drawLine(x, y - size, x, y - gap);
        g.drawLine(x, y + gap, x, y + size);
        
        g.setColor(new Color(255, 100, 100, 100));
        g.drawOval(x - 2, y - 2, 4, 4);
        
        g.setColor(new Color(255, 255, 255, 80));
        g.drawOval(x - 30, y - 30, 60, 60);
    }
    
    public void renderPaused(Graphics2D g) {
        int width = Game.WIDTH;
        int height = Game.HEIGHT;
        
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, width, height);
        
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 48));
        String pauseText = "游戏暂停";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(pauseText, (width - fm.stringWidth(pauseText)) / 2, height / 2);
        
        g.setFont(infoFont);
        String resumeText = "按 ESC 继续游戏";
        FontMetrics fmInfo = g.getFontMetrics();
        g.drawString(resumeText, (width - fmInfo.stringWidth(resumeText)) / 2, height / 2 + 50);
    }
    
    public void renderGameOver(Graphics2D g) {
        int width = Game.WIDTH;
        int height = Game.HEIGHT;
        
        g.setColor(new Color(30, 10, 10, 200));
        g.fillRect(0, 0, width, height);
        
        g.setColor(new Color(200, 50, 50));
        g.setFont(new Font("Arial", Font.BOLD, 48));
        String gameOverText = "任务失败";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(gameOverText, (width - fm.stringWidth(gameOverText)) / 2, height / 3);
        
        TargetManager targets = game.getTargetManager();
        g.setColor(new Color(255, 200, 100));
        g.setFont(new Font("Arial", Font.BOLD, 32));
        String scoreText = String.format("最终得分: %,d", targets.getScore());
        FontMetrics fmScore = g.getFontMetrics();
        g.drawString(scoreText, (width - fmScore.stringWidth(scoreText)) / 2, height / 2);
        
        g.setColor(new Color(150, 200, 255));
        g.setFont(new Font("Arial", Font.BOLD, 24));
        String captureText = String.format("成功抓拍: %d 个目标", targets.getCapturedTargets().size());
        FontMetrics fmCap = g.getFontMetrics();
        g.drawString(captureText, (width - fmCap.stringWidth(captureText)) / 2, height / 2 + 50);
        
        g.setColor(Color.WHITE);
        g.setFont(infoFont);
        String restartText = "按 R 重新开始";
        FontMetrics fmRestart = g.getFontMetrics();
        g.drawString(restartText, (width - fmRestart.stringWidth(restartText)) / 2, height - 100);
    }
}
