package com.paths.world;

import java.awt.Rectangle;

import com.paths.core.GamePanel;
import com.paths.entity.Entity;
import com.paths.entity.GameObject;

/** Dev 3. Kiểm tra va chạm giữa thực thể với địa hình bản đồ và giữa hai đối tượng với nhau. */
public class CollisionChecker {

    private final TileManager tileManager;

    public CollisionChecker(TileManager tileManager) {
        this.tileManager = tileManager;
    }

    /**
     * Kiểm tra thực thể có thể di chuyển thêm đoạn (dx, dy) mà không đâm vào ô chặn đường không.
     * Hỗ trợ mọi kích thước hitbox (từ nhân vật nhỏ tới Boss lớn hơn nhiều ô gạch).
     */
    public boolean canMove(Entity entity, double dx, double dy) {
        if (entity == null) {
            return false;
        }

        // Lấy hộp va chạm hiện tại và tính độ dịch pixel chính xác khớp với Math.round(x + dx)
        Rectangle current = entity.getBounds();
        int shiftX = (int) Math.round(entity.getX() + dx) - (int) Math.round(entity.getX());
        int shiftY = (int) Math.round(entity.getY() + dy) - (int) Math.round(entity.getY());
        int nextX = current.x + shiftX;
        int nextY = current.y + shiftY;

        // Chặn cứng mép ngoài bản đồ (tránh tọa độ âm bị chia nguyên về 0)
        if (nextX < 0 || nextY < 0
                || nextX + current.width > tileManager.getMapWidthPx()
                || nextY + current.height > tileManager.getMapHeightPx()) {
            return false;
        }

        int tileSize = GamePanel.TILE_SIZE;

        // Xác định vùng các cột và hàng mà hộp va chạm tương lai sẽ đè lên
        int leftCol   = nextX / tileSize;
        int rightCol  = (nextX + current.width - 1) / tileSize;
        int topRow    = nextY / tileSize;
        int bottomRow = (nextY + current.height - 1) / tileSize;

        // Duyệt toàn bộ vùng phủ để không bỏ sót vật cản nằm ở giữa thân Boss lớn
        for (int col = leftCol; col <= rightCol; col++) {
            for (int row = topRow; row <= bottomRow; row++) {
                if (tileManager.isTileBlocking(col, row)) {
                    return false;
                }
            }
        }

        return true;
    }

    /** Kiểm tra 2 đối tượng (ví dụ: Nhân vật và Quái / Rương / Vật phẩm) có chạm nhau không */
    public boolean intersects(GameObject a, GameObject b) {
        if (a == null || b == null) {
            return false;
        }
        return a.getBounds().intersects(b.getBounds());
    }

    /** Kiểm tra 1 vùng hình chữ nhật (ví dụ: vùng chém của kiếm) có trúng đối tượng không */
    public boolean intersects(Rectangle area, GameObject target) {
        if (area == null || target == null) {
            return false;
        }
        return area.intersects(target.getBounds());
    }
}