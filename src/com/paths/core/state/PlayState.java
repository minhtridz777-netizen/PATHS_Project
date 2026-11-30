package com.paths.core.state;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.Sound;
import com.paths.core.World;
import com.paths.entity.GameObject;
import com.paths.entity.monster.Monster;
import com.paths.entity.player.Player;
import com.paths.world.Camera;

/** Dev 1. Màn hình đang chơi: tạo World khi bắt đầu ván rồi giao cho World update/vẽ mỗi frame. */
public class PlayState implements GameState {

    private static final Font DEBUG_FONT = new Font("Monospaced", Font.BOLD, 13);
    private static final Font HINT_FONT = new Font("SansSerif", Font.PLAIN, 15);
    private static final int GAME_OVER_DELAY = 90;
    private static final int VICTORY_DELAY = 180; // 3 giây: xem Boss tan biến + banner nhiệm vụ tắt hẳn
    private static final int HELP_FRAMES = 360;
    private static final String[] HELP_LINES = {
            "WASD / mũi tên : di chuyển", "SPACE : chém    SHIFT : lướt", "E : mở rương / nói chuyện",
            "I : túi đồ      H : uống bình máu", "P / ESC : tạm dừng"};

    private final GameStateManager manager;
    private World world;
    private boolean debug = false;
    private int deathTimer = 0;
    private int victoryTimer = 0;
    private int helpTimer = 0;
    private int playFrames = 0;

    public PlayState(GameStateManager manager) {
        this.manager = manager;
    }

    @Override
    public void onEnter() {
        Sound.loop("music");
        if (world == null) {
            world = new World(manager.getGamePanel().getKeyHandler());
            world.spawnLevel();
            helpTimer = HELP_FRAMES;
        }
        Sound.stopMusic();
    }

    @Override
    public void update() {
        KeyHandler keys = world.getKeyHandler();
        if (keys.consumePress(KeyEvent.VK_F3)) {
            debug = !debug;
        }
        world.update();
        playFrames++;
        if (helpTimer > 0) {
            helpTimer--;
        }

        // Dùng | (không phải ||) để LUÔN đọc cả 2 phím, tránh 1 lần bấm bị "treo" lại cho lần sau
        boolean pausePressed = keys.consumePress(KeyEvent.VK_P) | keys.consumePress(KeyEvent.VK_ESCAPE);
        if (pausePressed && !world.getUIManager().isBlockingGameplay() && !world.getPlayer().isDead()) {
            manager.setState(new PauseState(manager, this));
            return;
        }

        if (world.getPlayer().isDead() && ++deathTimer > GAME_OVER_DELAY) {
            manager.setState(new GameOverState(manager, this));
        } else if (world.isBossDefeated() && ++victoryTimer > VICTORY_DELAY) {
            manager.setState(new VictoryState(manager, this));
        }
    }

    @Override
    public void render(Graphics2D g2) {
        world.render(g2);
        if (debug) {
            drawDebug(g2);
        }
        if (helpTimer > 0 && !world.getUIManager().isBlockingGameplay() && !world.getPlayer().isDead()) {
            drawHelp(g2); // Ẩn khi đang mở túi đồ / hội thoại để không đè lên nhau
        }
    }

    private void drawHelp(Graphics2D g2) {
        int alpha = Math.min(255, helpTimer * 255 / 60);
        int w = 300;
        int h = HELP_LINES.length * 20 + 20;
        int x = 280;
        int y = GamePanel.SCREEN_HEIGHT - h - 110;
        g2.setColor(new Color(16, 20, 24, Math.min(200, alpha)));
        g2.fillRoundRect(x, y, w, h, 14, 14);
        g2.setFont(HINT_FONT);
        g2.setColor(new Color(255, 255, 255, alpha));
        for (int i = 0; i < HELP_LINES.length; i++) {
            g2.drawString(HELP_LINES[i], x + 20, y + 26 + i * 20);
        }
    }

    private void drawDebug(Graphics2D g2) {
        Camera cam = world.getCamera();
        Player p = world.getPlayer();

        g2.setStroke(new BasicStroke(1.5f));
        drawHitbox(g2, p, cam, new Color(80, 255, 160));
        for (Monster m : world.getMonsters()) {
            drawHitbox(g2, m, cam, new Color(255, 90, 90));
        }
        Rectangle attack = p.getAttackBox();
        if (p.isAttacking() && !attack.isEmpty()) {
            g2.setColor(new Color(255, 230, 80));
            g2.drawRect(attack.x - cam.getX(), attack.y - cam.getY(), attack.width, attack.height);
        }
        g2.setStroke(new BasicStroke(1f));

        int col = (int) (p.getCenterX() / GamePanel.TILE_SIZE);
        int row = (int) (p.getCenterY() / GamePanel.TILE_SIZE);
        String[] lines = {
                "FPS     : " + manager.getGamePanel().getCurrentFps(),
                String.format("Player  : x=%.0f y=%.0f  ô(%d,%d)", p.getX(), p.getY(), col, row),
                "Loại ô  : " + world.getTileManager().getTileType(col, row),
                "HP      : " + p.getCurrentHp() + "/" + p.getMaxHp(),
                "Quái    : " + world.getMonsters().size(),
                "Vật phẩm: " + world.getItems().size(),
        };
        int boxY = GamePanel.SCREEN_HEIGHT - 20 - lines.length * 16;
        g2.setColor(new Color(0, 0, 0, 170));
        g2.fillRect(GamePanel.SCREEN_WIDTH - 290, boxY - 16, 280, lines.length * 16 + 12);
        g2.setFont(DEBUG_FONT);
        g2.setColor(new Color(160, 255, 180));
        for (int i = 0; i < lines.length; i++) {
            g2.drawString(lines[i], GamePanel.SCREEN_WIDTH - 280, boxY + i * 16);
        }
    }

    private void drawHitbox(Graphics2D g2, GameObject obj, Camera cam, Color color) {
        Rectangle b = obj.getBounds();
        g2.setColor(color);
        g2.drawRect(b.x - cam.getX(), b.y - cam.getY(), b.width, b.height);
    }

    @Override
    public void onExit() {
    }

    public World getWorld() {
        return world;
    }

    public int getPlayFrames() {
        return playFrames;
    }
}