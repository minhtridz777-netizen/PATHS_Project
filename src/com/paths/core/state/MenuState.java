package com.paths.core.state;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.Sound;
import com.paths.entity.GameObject;
import com.paths.world.Camera;
import com.paths.world.TileManager;

/** Dev 1. Màn hình chính. Nền là bản đồ game trôi chậm theo một điểm giả. W/S chọn, ENTER xác nhận. */
public class MenuState implements GameState {

    private static final String[] OPTIONS = {"Bắt đầu chơi", "Hướng dẫn", "Thoát"};
    private static final String[] HELP = {
            "WASD / mũi tên : di chuyển",
            "SPACE : chém          SHIFT : lướt né đòn",
            "E : mở rương / nói chuyện",
            "I : túi đồ            H : uống bình máu",
            "P / ESC : tạm dừng",
            "",
            "Nói chuyện với Già làng để nhận nhiệm vụ.",
            "Hạ Chúa tể Bóng tối trong hầm ngục để chiến thắng!"};

    private final GameStateManager manager;
    private final TileManager background = new TileManager();
    private final Camera camera = new Camera(GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
    private final GameObject panTarget = new GameObject(0, 0, 1, 1) {
        @Override
        public void update() {
        }

        @Override
        public void draw(Graphics2D g2, Camera cam) {
        }
    };

    private int selected = 0;
    private boolean showHelp = false;
    private int tick = 0;

    public MenuState(GameStateManager manager) {
        this.manager = manager;
    }

    @Override
    public void onEnter() {
        Sound.stopMusic();
        selected = 0;
        showHelp = false;
    }

    @Override
    public void update() {
        tick++;
        double w = background.getMapWidthPx();
        double h = background.getMapHeightPx();
        panTarget.setPosition(w / 2 + Math.cos(tick * 0.0021) * w * 0.32, h / 2 + Math.sin(tick * 0.0033) * h * 0.3);
        camera.update(panTarget, background.getMapWidthPx(), background.getMapHeightPx());
        background.update();

        KeyHandler keys = manager.getGamePanel().getKeyHandler();
        if (showHelp) {
            if (keys.consumePress(KeyEvent.VK_ENTER) || keys.consumePress(KeyEvent.VK_ESCAPE)) {
                showHelp = false;
            }
            return;
        }
        if (keys.consumePress(KeyEvent.VK_W) || keys.consumePress(KeyEvent.VK_UP)) {
            selected = (selected + OPTIONS.length - 1) % OPTIONS.length;
        }
        if (keys.consumePress(KeyEvent.VK_S) || keys.consumePress(KeyEvent.VK_DOWN)) {
            selected = (selected + 1) % OPTIONS.length;
        }
        if (keys.consumePress(KeyEvent.VK_ENTER)) {
            Sound.play("select");
            switch (selected) {
                case 0 -> manager.setState(new PlayState(manager));
                case 1 -> showHelp = true;
                default -> System.exit(0);
            }
        }
    }

    @Override
    public void render(Graphics2D g2) {
        background.draw(g2, camera);
        // Phủ tối dần từ trên xuống để chữ nổi bật
        g2.setPaint(new GradientPaint(0, 0, new Color(10, 12, 20, 210), 0, GamePanel.SCREEN_HEIGHT, new Color(10, 12, 20, 120)));
        g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);

        ScreenText.centered(g2, "PATHS", ScreenText.TITLE, ScreenText.GOLD, 170);
        ScreenText.centered(g2, "Phiêu lưu  ·  Sinh tồn  ·  Kho báu", ScreenText.BODY, new Color(220, 224, 232), 205);

        if (showHelp) {
            drawHelp(g2);
        } else {
            ScreenText.options(g2, OPTIONS, selected, 300);
            ScreenText.centered(g2, "W / S: chọn    ENTER: xác nhận", ScreenText.BODY, new Color(160, 168, 180), 530);
        }
    }

    private void drawHelp(Graphics2D g2) {
        int w = 470;
        int h = HELP.length * 26 + 50;
        int x = (GamePanel.SCREEN_WIDTH - w) / 2;
        int y = 235;
        g2.setColor(new Color(20, 24, 32, 230));
        g2.fillRoundRect(x, y, w, h, 16, 16);
        g2.setColor(ScreenText.GOLD);
        g2.drawRoundRect(x, y, w, h, 16, 16);
        g2.setFont(ScreenText.BODY);
        g2.setColor(Color.WHITE);
        for (int i = 0; i < HELP.length; i++) {
            g2.drawString(HELP[i], x + 28, y + 36 + i * 26);
        }
        ScreenText.centered(g2, "ENTER: quay lại", ScreenText.BODY, new Color(160, 168, 180), y + h + 30);
    }

    @Override
    public void onExit() {
    }
}