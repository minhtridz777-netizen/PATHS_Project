package com.paths.world;

import com.paths.entity.GameObject;

/** Dev 3. Quản lý góc nhìn (viewport) bám theo nhân vật, kẹp biên bản đồ và rung màn hình. */
public class Camera {

    // Hệ số làm mượt: càng nhỏ camera trượt càng êm (0.15 là mức chuẩn)
    private static final double SMOOTHING = 0.15;

    private final int screenWidth;
    private final int screenHeight;

    private double x;
    private double y;

    private int shakeFrames = 0;
    private int shakeIntensity = 0;
    private int shakeOffsetX = 0;
    private int shakeOffsetY = 0;

    public Camera(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
    }

    /** Cập nhật vị trí camera bám theo tâm của mục tiêu và kẹp trong giới hạn bản đồ */
    public void update(GameObject target, int mapWidthPx, int mapHeightPx) {
        if (target != null) {
            // Đưa tâm nhân vật về chính giữa màn hình
            double targetX = target.getCenterX() - (screenWidth / 2.0);
            double targetY = target.getCenterY() - (screenHeight / 2.0);

            // Nội suy tuyến tính (Lerp) để camera lướt theo từ từ thay vì giật cứng
            x += (targetX - x) * SMOOTHING;
            y += (targetY - y) * SMOOTHING;
        }

        // Kẹp biên: không cho camera đi ra ngoài vùng đen bên ngoài bản đồ
        double maxX = Math.max(0, mapWidthPx - screenWidth);
        double maxY = Math.max(0, mapHeightPx - screenHeight);
        if (x < 0) x = 0;
        if (y < 0) y = 0;
        if (x > maxX) x = maxX;
        if (y > maxY) y = maxY;

        // Tính độ lệch rung màn hình (tính sau khi kẹp biên để đứng sát góc map vẫn rung được)
        if (shakeFrames > 0) {
            shakeOffsetX = (int) Math.round((Math.random() * 2 - 1) * shakeIntensity);
            shakeOffsetY = (int) Math.round((Math.random() * 2 - 1) * shakeIntensity);
            shakeFrames--;
        } else {
            shakeOffsetX = 0;
            shakeOffsetY = 0;
            shakeIntensity = 0;
        }
    }

    /** Nhảy thẳng góc nhìn tới mục tiêu ngay lập tức (dùng khi vừa qua Cổng dịch chuyển sang bản đồ khác) */
    public void snapTo(GameObject target, int mapWidthPx, int mapHeightPx) {
        if (target == null) {
            return;
        }
        double maxX = Math.max(0, mapWidthPx - screenWidth);
        double maxY = Math.max(0, mapHeightPx - screenHeight);
        x = Math.max(0, Math.min(maxX, target.getCenterX() - (screenWidth / 2.0)));
        y = Math.max(0, Math.min(maxY, target.getCenterY() - (screenHeight / 2.0)));
    }

    /** Kích hoạt hiệu ứng rung màn hình trong số frame nhất định với biên độ pixel */
    public void shake(int frames, int intensity) {
        this.shakeFrames = Math.max(this.shakeFrames, frames);
        this.shakeIntensity = Math.max(this.shakeIntensity, intensity);
    }

    public int getX() {
        return (int) Math.round(x) + shakeOffsetX;
    }

    public int getY() {
        return (int) Math.round(y) + shakeOffsetY;
    }
}