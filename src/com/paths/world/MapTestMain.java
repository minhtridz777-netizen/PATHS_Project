package com.paths.world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.TestWindow;
import com.paths.core.World;
import com.paths.entity.Entity;

public class MapTestMain {

    public static void main(String[] args) {
        KeyHandler keys = new KeyHandler();
        TileManager map = new TileManager();
        Camera camera = new Camera(GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);

        // Tạo nhân vật thử nghiệm (ô vuông trắng) tại ô (6, 6), tốc độ 5 px/frame
        Entity probe = new Entity(World.tile(6), World.tile(6), 24, 24, 1, 5) {
            @Override
            public void attack() {
            }

            @Override
            public void update() {
                if (keys.upPressed) y -= speed;
                if (keys.downPressed) y += speed;
                if (keys.leftPressed) x -= speed;
                if (keys.rightPressed) x += speed;
            }

            @Override
            public void draw(Graphics2D g2, Camera cam) {
                Rectangle b = getBounds();
                g2.setColor(new Color(255, 255, 255, 210));
                g2.fillRect(b.x - cam.getX(), b.y - cam.getY(), b.width, b.height);
                g2.setColor(Color.RED);
                g2.drawRect(b.x - cam.getX(), b.y - cam.getY(), b.width - 1, b.height - 1);
            }
        };

        TestWindow.open("Test Bản đồ - Giai đoạn 2 (Camera & Nước động)", keys,
                () -> {
                    probe.update();
                    map.update();
                    if (keys.consumePress(KeyEvent.VK_SPACE)) {
                        camera.shake(20, 6);
                    }
                    camera.update(probe, map.getMapWidthPx(), map.getMapHeightPx());
                },
                g2 -> {
                    map.draw(g2, camera);
                    probe.draw(g2, camera);

                    int col = (int) (probe.getCenterX() / GamePanel.TILE_SIZE);
                    int row = (int) (probe.getCenterY() / GamePanel.TILE_SIZE);
                    g2.setColor(new Color(0, 0, 0, 160));
                    g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, 26);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                    g2.drawString(String.format("Ô (%d, %d) %s   |   WASD di chuyển   |   SPACE rung màn hình",
                            col, row, map.getTileName(map.getTileType(col, row))), 10, 18);
                });
    }
}