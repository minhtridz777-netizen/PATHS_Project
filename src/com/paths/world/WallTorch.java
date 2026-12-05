package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;

import com.paths.core.GamePanel;
import com.paths.entity.Entity;

/** Đuốc gắn tường trong hầm ngục: tự phát sáng vùng xung quanh và bập bùng ngọn lửa. */
public class WallTorch extends WorldFeature {

    private int tick = (int) (Math.random() * 100);
    private float currentRadius = 120f;

    public WallTorch(int col, int row) {
        super(col, row);
    }

    @Override
    public void update(TileManager map, Camera camera) {
        tick++;
        currentRadius = (float) (115.0 + Math.sin(tick * 0.18) * 8.0 + (Math.random() - 0.5) * 4.0);
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        int sx = worldX - camera.getX() + GamePanel.TILE_SIZE / 2;
        int sy = worldY - camera.getY() + GamePanel.TILE_SIZE / 2;

        // Giá đỡ đuốc bằng sắt
        g2.setColor(new Color(65, 60, 70));
        g2.fillRect(sx - 3, sy - 2, 6, 14);

        // Ngọn lửa 2 lớp (ngoài cam, trong vàng sáng)
        int flicker = (int) Math.round(Math.sin(tick * 0.3) * 2);
        g2.setColor(new Color(255, 110, 20, 220));
        g2.fillOval(sx - 6, sy - 12 + flicker, 12, 14);
        g2.setColor(new Color(255, 230, 110, 240));
        g2.fillOval(sx - 3, sy - 9 + flicker, 6, 8);
    }

    @Override
    public void onEntityStep(Entity entity, TileManager map, Camera camera) {
        // Đuốc gắn tường chỉ chiếu sáng, không gây sát thương
    }

    @Override
    public LightSource getLightSource() {
        float cx = worldX + GamePanel.TILE_SIZE / 2.0f;
        float cy = worldY + GamePanel.TILE_SIZE / 2.0f;
        return new LightSource(cx, cy, currentRadius, new Color(255, 165, 60, 45));
    }
}