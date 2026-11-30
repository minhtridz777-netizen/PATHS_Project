package com.paths.world;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint.CycleMethod;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.paths.core.GamePanel;
import com.paths.entity.GameObject;

/** Dev 3. Hệ thống chiếu sáng đa nguồn (Multi-Light): kết hợp đuốc cầm tay của nhân vật với đuốc tường và cổng ma thuật. */
public class LightingEffect {

    private final TileManager tileManager;
    private final BufferedImage lightMap;

    private float darknessAlpha = 0.0f;
    private int flickerTick = 0;
    private float currentRadius = 175.0f;
    private boolean torchOn = true;

    private final List<Ember> embers = new ArrayList<>();

    public LightingEffect(TileManager tileManager) {
        this.tileManager = tileManager;
        this.lightMap = new BufferedImage(GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT, BufferedImage.TYPE_INT_ARGB);
    }

    public void toggleTorch() {
        this.torchOn = !this.torchOn;
    }

    public boolean isTorchOn() {
        return torchOn;
    }

    public void update(GameObject target) {
        if (target == null) return;

        int col = (int) (target.getCenterX() / GamePanel.TILE_SIZE);
        int row = (int) (target.getCenterY() / GamePanel.TILE_SIZE);

        // Kích hoạt bóng tối khi đứng trên sàn hầm ngục (6) hoặc đang ở bản đồ hầm ngục map02
        boolean inDungeon = (tileManager.getTileType(col, row) == 6) || tileManager.isDungeonMap();

        float targetAlpha = inDungeon ? 1.0f : 0.0f;
        darknessAlpha += (targetAlpha - darknessAlpha) * 0.08f;
        if (darknessAlpha < 0.01f) darknessAlpha = 0.0f;

        flickerTick++;
        float baseRadius = torchOn ? 180.0f : 65.0f;
        double wave = Math.sin(flickerTick * 0.16) * 7.0 + Math.cos(flickerTick * 0.07) * 4.0;
        double jitter = (Math.random() - 0.5) * 5.0;
        currentRadius = (float) Math.max(45.0, baseRadius + wave + jitter);

        if (darknessAlpha > 0.25f && torchOn && Math.random() < 0.22) {
            embers.add(new Ember(target.getCenterX() + (Math.random() - 0.5) * 20, target.getCenterY() - 6));
        }

        Iterator<Ember> it = embers.iterator();
        while (it.hasNext()) {
            Ember e = it.next();
            e.x += e.vx + Math.sin(flickerTick * 0.1 + e.seed) * 0.25;
            e.y += e.vy;
            e.life--;
            if (e.life <= 0) it.remove();
        }
    }

    public void draw(Graphics2D g2, GameObject target, Camera camera) {
        if (darknessAlpha <= 0.0f || target == null) return;

        int camX = (camera != null) ? camera.getX() : 0;
        int camY = (camera != null) ? camera.getY() : 0;

        // 1. Vẽ lớp bóng tối lên buffer riêng rồi khoét lỗ sáng bằng AlphaComposite.DST_OUT
        Graphics2D lg = lightMap.createGraphics();
        lg.setComposite(AlphaComposite.Src);
        lg.setColor(new Color(5, 7, 16, (int) (238 * darknessAlpha)));
        lg.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);

        lg.setComposite(AlphaComposite.DstOut);

        // Khoét vùng sáng chính quanh nhân vật
        float px = (float) (target.getCenterX() - camX);
        float py = (float) (target.getCenterY() - camY);
        punchLightHole(lg, px, py, currentRadius);

        // Khoét vùng sáng phụ cho toàn bộ Đuốc tường, Suối hồi phục, Cổng dịch chuyển đang trên màn hình
        for (WorldFeature feature : tileManager.getFeatures()) {
            WorldFeature.LightSource src = feature.getLightSource();
            if (src != null) {
                float sx = src.worldX - camX;
                float sy = src.worldY - camY;
                if (sx >= -src.radius && sx <= GamePanel.SCREEN_WIDTH + src.radius
                        && sy >= -src.radius && sy <= GamePanel.SCREEN_HEIGHT + src.radius) {
                    punchLightHole(lg, sx, sy, src.radius);
                }
            }
        }
        lg.dispose();

        // 2. Vẽ tàn lửa và phủ lightMap lên màn hình chính
        for (Ember e : embers) {
            int sx = (int) (e.x - camX);
            int sy = (int) (e.y - camY);
            int alpha = (int) (Math.min(220, e.life * 6) * darknessAlpha);
            g2.setColor(new Color(255, 140, 40, Math.max(0, alpha)));
            g2.fillRect(sx, sy, 3, 3);
        }

        g2.drawImage(lightMap, 0, 0, null);

        // 3. Phủ sắc vàng lửa ấm nhẹ tại tâm đuốc nhân vật
        if (torchOn) {
            RadialGradientPaint warmGlow = new RadialGradientPaint(
                    new Point2D.Float(px, py),
                    currentRadius * 0.7f,
                    new float[]{0.0f, 1.0f},
                    new Color[]{new Color(255, 175, 70, (int) (35 * darknessAlpha)), new Color(255, 175, 70, 0)},
                    CycleMethod.NO_CYCLE
            );
            g2.setPaint(warmGlow);
            g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
        }
    }

    private void punchLightHole(Graphics2D lg, float cx, float cy, float radius) {
        RadialGradientPaint hole = new RadialGradientPaint(
                new Point2D.Float(cx, cy),
                radius,
                new float[]{0.0f, 0.55f, 1.0f},
                new Color[]{new Color(0, 0, 0, 255), new Color(0, 0, 0, 170), new Color(0, 0, 0, 0)},
                CycleMethod.NO_CYCLE
        );
        lg.setPaint(hole);
        lg.fillOval((int) (cx - radius), (int) (cy - radius), (int) (radius * 2), (int) (radius * 2));
    }

    private static class Ember {
        double x, y, vx, vy;
        int life;
        final double seed;

        Ember(double x, double y) {
            this.x = x;
            this.y = y;
            this.vx = (Math.random() - 0.5) * 0.4;
            this.vy = -0.5 - Math.random() * 0.6;
            this.life = 28 + (int) (Math.random() * 18);
            this.seed = Math.random() * 10;
        }
    }
}