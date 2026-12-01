package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import com.paths.core.GamePanel;
import com.paths.core.Sprites;
import com.paths.entity.Entity;

/** Bệ đá cổ hồi phục: tỏa hào quang xanh ngọc và hồi máu cho nhân vật đứng gần. */
public class HealingFountain extends WorldFeature {

    private int tick = 0;
    private int healCooldown = 0;

    public HealingFountain(int col, int row) {
        super(col, row);
    }

    @Override
    public void update(TileManager map, Camera camera) {
        tick++;
        if (healCooldown > 0) healCooldown--;
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        int sx = worldX - camera.getX();
        int sy = worldY - camera.getY();
        int size = GamePanel.TILE_SIZE;

        // Vòng tròn ma thuật xanh ngọc dưới mặt đất
        int pulse = (int) Math.round(Math.sin(tick * 0.08) * 4);
        g2.setColor(new Color(60, 235, 180, 55));
        g2.fillOval(sx - 6 - pulse, sy - 6 - pulse, size + 12 + pulse * 2, size + 12 + pulse * 2);

        BufferedImage[][] grid = Sprites.grid("/tiles/fountain_anim.png", 4, 1);
        if (grid != null) {
            g2.drawImage(grid[0][(tick / 10) % 4], sx, sy, size, size, null);
            int lift = (tick % 36);
            g2.setColor(new Color(170, 255, 230, Math.max(0, 220 - lift * 6)));
            g2.fillRect(sx + 22, sy + 18 - lift / 2, 4, 4);
            return;
        }

        // Bệ đá cổ ở giữa
        g2.setColor(new Color(110, 125, 135));
        g2.fillRoundRect(sx + 8, sy + 10, size - 16, size - 14, 8, 8);
        g2.setColor(new Color(80, 245, 200, 210));
        g2.fillOval(sx + 14, sy + 14, size - 28, size - 28);

        // Hạt năng lượng bay lên
        int lift = (tick % 36);
        g2.setColor(new Color(170, 255, 230, Math.max(0, 220 - lift * 6)));
        g2.fillRect(sx + 22, sy + 20 - lift / 2, 4, 4);
    }

    @Override
    public void onEntityStep(Entity entity, TileManager map, Camera camera) {
        if (healCooldown == 0 && entity != null && entity.getBounds().intersects(bounds)) {
            entity.heal(5);
            healCooldown = 60; // Hồi 5 HP mỗi giây khi đứng trên bệ
        }
    }

    @Override
    public LightSource getLightSource() {
        return new LightSource(worldX + GamePanel.TILE_SIZE / 2f, worldY + GamePanel.TILE_SIZE / 2f,
                95f, new Color(70, 240, 190, 40));
    }
}