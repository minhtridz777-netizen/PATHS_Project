package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import com.paths.core.GamePanel;
import com.paths.entity.Entity;

/** Biển Chỉ Dẫn Cổ Ngữ: hiển thị lời dẫn cốt truyện & gợi ý khám phá khi nhân vật lại gần. */
public class StorySign extends WorldFeature {

    private final String message;
    private final Rectangle readZone;
    private int cooldown = 0;

    public StorySign(int col, int row, String message) {
        super(col, row);
        this.message = message;
        this.readZone = new Rectangle(worldX - 16, worldY - 16,
                GamePanel.TILE_SIZE + 32, GamePanel.TILE_SIZE + 32);
    }

    @Override
    public void update(TileManager map, Camera camera) {
        if (cooldown > 0) cooldown--;
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        int sx = worldX - camera.getX();
        int sy = worldY - camera.getY();
        int size = GamePanel.TILE_SIZE;

        // Cọc gỗ & bảng chỉ dẫn
        g2.setColor(new Color(95, 62, 34));
        g2.fillRect(sx + size / 2 - 3, sy + 20, 6, size - 24);
        g2.setColor(new Color(148, 104, 62));
        g2.fillRoundRect(sx + 8, sy + 10, size - 16, 16, 4, 4);
        g2.setColor(new Color(235, 200, 120));
        g2.drawLine(sx + 13, sy + 16, sx + size - 14, sy + 16);
        g2.drawLine(sx + 13, sy + 21, sx + size - 18, sy + 21);
    }

    @Override
    public void onEntityStep(Entity entity, TileManager map, Camera camera) {
        if (cooldown == 0 && entity != null && entity.getBounds().intersects(readZone)) {
            cooldown = 240;
            map.showStoryBanner(message);
        }
    }
}