package com.paths.core.state;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import com.paths.core.GamePanel;

/** Dev 1. Hàm vẽ chữ dùng chung cho các màn hình: canh giữa, lớp phủ, danh sách lựa chọn. */
public final class ScreenText {

    public static final Font TITLE = new Font("Serif", Font.BOLD, 64);
    public static final Font HEADING = new Font("Serif", Font.BOLD, 40);
    public static final Font OPTION = new Font("SansSerif", Font.BOLD, 22);
    public static final Font BODY = new Font("SansSerif", Font.PLAIN, 16);
    public static final Color GOLD = new Color(250, 214, 92);

    private ScreenText() {
    }

    /** Vẽ chữ canh giữa theo chiều ngang, có bóng đổ nhẹ cho dễ đọc trên nền rối */
    public static void centered(Graphics2D g2, String text, Font font, Color color, int y) {
        g2.setFont(font);
        int x = (GamePanel.SCREEN_WIDTH - g2.getFontMetrics().stringWidth(text)) / 2;
        g2.setColor(new Color(0, 0, 0, 140));
        g2.drawString(text, x + 2, y + 2);
        g2.setColor(color);
        g2.drawString(text, x, y);
    }

    /** Phủ 1 lớp màu trong suốt lên toàn màn hình */
    public static void overlay(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
    }

    /**
     * Danh sách lựa chọn dọc, mục đang chọn màu vàng có mũi tên tam giác bên trái.
     * (Vẽ tam giác bằng fillPolygon thay vì ký tự ▶ vì nhiều font của Java không có ký tự này.)
     */
    public static void options(Graphics2D g2, String[] options, int selected, int startY) {
        g2.setFont(OPTION);
        for (int i = 0; i < options.length; i++) {
            int y = startY + i * 44;
            boolean active = i == selected;
            int w = g2.getFontMetrics().stringWidth(options[i]);
            int x = (GamePanel.SCREEN_WIDTH - w) / 2;
            if (active) {
                g2.setColor(GOLD);
                g2.fillPolygon(new int[]{x - 26, x - 26, x - 12}, new int[]{y - 16, y, y - 8}, 3);
            }
            g2.setColor(active ? GOLD : new Color(220, 224, 232));
            g2.drawString(options[i], x, y);
        }
    }
}