package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import com.paths.core.GamePanel;
import com.paths.entity.Entity;

/**
 * Dev 3 - Lớp cơ sở trừu tượng (Abstraction) cho các thực thể tương tác trên bản đồ.
 * Áp dụng tính Kế thừa và Đa hình (Polymorphism) cho Bẫy, Đuốc tường, Suối hồi phục và Cổng dịch chuyển.
 */
public abstract class WorldFeature {

    protected final int col;
    protected final int row;
    protected final int worldX;
    protected final int worldY;
    protected final Rectangle bounds;

    public WorldFeature(int col, int row) {
        this.col = col;
        this.row = row;
        this.worldX = col * GamePanel.TILE_SIZE;
        this.worldY = row * GamePanel.TILE_SIZE;
        this.bounds = new Rectangle(worldX, worldY, GamePanel.TILE_SIZE, GamePanel.TILE_SIZE);
    }

    /** Cập nhật trạng thái mỗi frame */
    public abstract void update(TileManager map, Camera camera);

    /** Vẽ đối tượng lên màn hình */
    public abstract void draw(Graphics2D g2, Camera camera);

    /** Xử lý tương tác khi một thực thể (nhân vật) đứng lên hoặc chạm vào */
    public abstract void onEntityStep(Entity entity, TileManager map, Camera camera);

    /** Nguồn sáng phụ phát ra từ vật thể này (mặc định null nếu không phát sáng) */
    public LightSource getLightSource() {
        return null;
    }

    public Rectangle getBounds() {
        return bounds;
    }

    /** Lớp dữ liệu đóng gói thông tin một nguồn sáng trên bản đồ */
    public static class LightSource {
        public final float worldX;
        public final float worldY;
        public final float radius;
        public final Color coreColor;

        public LightSource(float worldX, float worldY, float radius, Color coreColor) {
            this.worldX = worldX;
            this.worldY = worldY;
            this.radius = radius;
            this.coreColor = coreColor;
        }
    }
}