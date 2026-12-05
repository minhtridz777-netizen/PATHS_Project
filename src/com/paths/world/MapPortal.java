package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;

import com.paths.core.GamePanel;
import com.paths.core.World;
import com.paths.entity.Entity;

/** Cổng dịch chuyển cổ ngữ: đưa nhân vật sang bản đồ khác (map01 <-> map02) khi bước vào. */
public class MapPortal extends WorldFeature {

    private final String targetMapPath;
    private final int spawnCol;
    private final int spawnRow;
    private int tick = 0;
    private int cooldown = 40;

    public MapPortal(int col, int row, String targetMapPath, int spawnCol, int spawnRow) {
        super(col, row);
        this.targetMapPath = targetMapPath;
        this.spawnCol = spawnCol;
        this.spawnRow = spawnRow;
    }

    @Override
    public void update(TileManager map, Camera camera) {
        tick++;
        if (cooldown > 0) cooldown--;
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        int sx = worldX - camera.getX() + GamePanel.TILE_SIZE / 2;
        int sy = worldY - camera.getY() + GamePanel.TILE_SIZE / 2;

        for (int i = 3; i >= 1; i--) {
            int r = i * 7 + (int) Math.round(Math.sin(tick * 0.1 + i) * 2);
            g2.setColor(i % 2 == 0 ? new Color(145, 70, 255, 130) : new Color(70, 210, 255, 160));
            g2.fillOval(sx - r, sy - r, r * 2, r * 2);
        }
        g2.setColor(Color.WHITE);
        g2.fillOval(sx - 4, sy - 4, 8, 8);
    }

    @Override
    public void onEntityStep(Entity entity, TileManager map, Camera camera) {
        if (cooldown == 0 && entity != null && entity.getBounds().intersects(bounds)) {
            map.switchMap(targetMapPath);
            entity.setPosition(World.tile(spawnCol), World.tile(spawnRow));
            if (camera != null) {
                camera.snapTo(entity, map.getMapWidthPx(), map.getMapHeightPx());
                camera.shake(12, 4);
            }
        }
    }

    @Override
    public LightSource getLightSource() {
        return new LightSource(worldX + GamePanel.TILE_SIZE / 2f, worldY + GamePanel.TILE_SIZE / 2f,
                110f, new Color(160, 90, 255, 45));
    }
}