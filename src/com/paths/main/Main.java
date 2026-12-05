package com.paths.main;

import java.awt.Frame;
import javax.swing.JFrame;
import com.paths.core.GamePanel;

/** Dev 1. Điểm khởi đầu: mở cửa sổ, gắn GamePanel và bật vòng lặp game. */
public class Main {

    public static void main(String[] args) {
        JFrame window = new JFrame();
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setResizable(true);
        window.setTitle("PATHS - 2D Top-down Action RPG");

        GamePanel gamePanel = new GamePanel();
        window.add(gamePanel);
        window.pack(); // Kích thước mặc định 768x576 khi thu nhỏ cửa sổ
        window.setLocationRelativeTo(null); // Canh giữa màn hình

        // Khi bấm thu nhỏ từ chế độ phóng to, đưa về đúng kích thước 768x576 ban đầu
        window.addWindowStateListener(e -> {
            boolean wasMax = (e.getOldState() & Frame.MAXIMIZED_BOTH) != 0;
            boolean nowNormal = (e.getNewState() & Frame.MAXIMIZED_BOTH) == 0 && !window.isUndecorated();
            if (wasMax && nowNormal) {
                window.pack();
                window.setLocationRelativeTo(null);
            }
        });

        window.setExtendedState(JFrame.MAXIMIZED_BOTH); // Mở phóng to kín màn hình
        window.setVisible(true);

        gamePanel.requestFocusInWindow(); // Để bàn phím vào thẳng GamePanel
        gamePanel.startGameThread();
    }
}
