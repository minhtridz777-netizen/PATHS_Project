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
        CollisionChecker cc = new CollisionChecker(map);

        Entity probe = new Entity(World.tile(6), World.tile(6), 24, 24, 1, 5) {
            @Override
            public void attack() {
            }

            @Override
            public void update() {
                double dx = 0;
                double dy = 0;
                if (keys.upPressed) dy -= speed;
                if (keys.downPressed) dy += speed;
                if (keys.leftPressed) dx -= speed;
                if (keys.rightPressed) dx += speed;

                moveWithCollision(dx, dy, cc);

                // In dấu chân khi bước trên cát hoặc cỏ
                if (dx != 0 || dy != 0) {
                    Rectangle b = getBounds();
                    map.addFootprint(b.getCenterX(), b.y + b.height - 2);
                }

                if (keys.consumePress(KeyEvent.VK_B)) {
                    if (width == 24) {
                        width = 64;
                        height = 64;
                    } else {
                        width = 24;
                        height = 24;
                    }
                }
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

        TestWindow.open("Test Bản đồ - Giai đoạn 3 (Sinh thái & Ngày/Đêm)", keys,
                () -> {
                    probe.update();
                    map.update();
                    if (keys.consumePress(KeyEvent.VK_SPACE)) {
                        camera.shake(20, 6);
                    }
                    if (keys.consumePress(KeyEvent.VK_T)) {
                        map.advanceTime(0.25);
                    }
                    camera.update(probe, map.getMapWidthPx(), map.getMapHeightPx());
                },
                g2 -> {
                    map.draw(g2, camera);
                    probe.draw(g2, camera);

                    int col = (int) (probe.getCenterX() / GamePanel.TILE_SIZE);
                    int row = (int) (probe.getCenterY() / GamePanel.TILE_SIZE);
                    g2.setColor(new Color(0, 0, 0, 175));
                    g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, 26);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
                    g2.drawString(String.format("Ô (%d, %d) %s | %s | T: Đổi giờ | B: Boss | SPACE: Rung",
                            col, row, map.getTileName(map.getTileType(col, row)), map.getTimePeriodName()), 10, 18);
                });
    }
}