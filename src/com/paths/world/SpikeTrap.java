package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import com.paths.core.GamePanel;
import com.paths.core.Sprites;
import com.paths.entity.Entity;

/** Bẫy chông hầm ngục: chu kỳ 3 trạng thái (Ẩn -> Cảnh báo rung -> Bật chông). */
public class SpikeTrap extends WorldFeature {

    private int cycleTick;
    private boolean active = false;
    private boolean warning = false;
    private int hitCooldown = 0;

    public SpikeTrap(int col, int row, int phaseOffset) {
        super(col, row);
        this.cycleTick = phaseOffset;
    }

    @Override
    public void update(TileManager map, Camera camera) {
        cycleTick = (cycleTick + 1) % 180;
        warning = (cycleTick >= 90 && cycleTick < 120);
        boolean wasActive = active;
        active = (cycleTick >= 120);

        if (active && !wasActive && camera != null) {
            int sx = worldX - camera.getX();
            int sy = worldY - camera.getY();
            if (sx >= 0 && sx <= GamePanel.SCREEN_WIDTH && sy >= 0 && sy <= GamePanel.SCREEN_HEIGHT) {
                camera.shake(6, 2);
            }
        }
        if (hitCooldown > 0) {
            hitCooldown--;
        }
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        int sx = worldX - camera.getX();
        int sy = worldY - camera.getY();
        int size = GamePanel.TILE_SIZE;

        BufferedImage[][] grid = Sprites.grid("/tiles/trap_spikes.png", 3, 1);
        if (grid != null) {
            int col = active ? 2 : (warning ? ((cycleTick % 10 < 5) ? 1 : 0) : 0);
            g2.drawImage(grid[0][col], sx, sy, size, size, null);
            return;
        }

        g2.setColor(new Color(45, 45, 55));
        g2.fillRect(sx + 6, sy + 6, size - 12, size - 12);

        if (warning) {
            g2.setColor(new Color(220, 60, 60, (cycleTick % 10 < 5) ? 180 : 70));
            g2.drawRect(sx + 6, sy + 6, size - 12, size - 12);
        }

        int spikeLen = active ? 10 : 3;
        g2.setColor(active ? new Color(225, 235, 245) : new Color(95, 100, 110));
        int[] offsets = {14, 30};
        for (int ox : offsets) {
            for (int oy : offsets) {
                int[] px = {sx + ox - 3, sx + ox, sx + ox + 3};
                int[] py = {sy + oy + 2, sy + oy - spikeLen, sy + oy + 2};
                g2.fillPolygon(px, py, 3);
            }
        }
    }

    @Override
    public void onEntityStep(Entity entity, TileManager map, Camera camera) {
        if (active && hitCooldown == 0 && entity != null && entity.getBounds().intersects(bounds)) {
            hitCooldown = 45;
            if (camera != null) {
                camera.shake(14, 5);
            }
            entity.takeDamage(10);
        }
    }
}