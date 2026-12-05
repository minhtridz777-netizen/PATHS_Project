package com.paths.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.Sound;

/** Dev 5. Khung hội thoại: chữ hiện dần, E/ENTER sang câu tiếp, tự xuống dòng. */
public class DialogueBox {

    private static final Font NAME_FONT = new Font("SansSerif", Font.BOLD, 15);
    private static final Font TEXT_FONT = new Font("SansSerif", Font.PLAIN, 17);
    private static final int CHARS_PER_FRAME = 2;

    private String speaker;
    private List<String> lines = new ArrayList<>();
    private int index = 0;
    private int charsShown = 0;
    private int blink = 0;
    private boolean open = false;

    public void open(String speaker, List<String> lines) {
        this.speaker = speaker;
        this.lines = new ArrayList<>(lines);
        this.index = 0;
        this.charsShown = 0;
        this.open = !lines.isEmpty();
    }

    public void update(KeyHandler keys) {
        if (!open) {
            return;
        }
        blink++;
        String current = lines.get(index);
        charsShown = Math.min(current.length(), charsShown + CHARS_PER_FRAME);

        if (keys.consumePress(KeyEvent.VK_E) || keys.consumePress(KeyEvent.VK_ENTER)) {
            if (charsShown < current.length()) {
                charsShown = current.length();
            } else {
                Sound.play("talk");
                index++;
                charsShown = 0;
                if (index >= lines.size()) {
                    open = false;
                }
            }
        }
    }

    public void draw(Graphics2D g2) {
        if (!open) {
            return;
        }
        int x = 40;
        int w = GamePanel.SCREEN_WIDTH - 80;
        int h = 130;
        int y = GamePanel.SCREEN_HEIGHT - h - 20;

        g2.setColor(new Color(20, 24, 32, 235));
        g2.fillRoundRect(x, y, w, h, 16, 16);
        g2.setColor(new Color(250, 214, 92));
        g2.drawRoundRect(x, y, w, h, 16, 16);

        // Thẻ tên người nói
        g2.setFont(NAME_FONT);
        int nameW = g2.getFontMetrics().stringWidth(speaker) + 24;
        g2.setColor(new Color(250, 214, 92));
        g2.fillRoundRect(x + 20, y - 14, nameW, 28, 14, 14);
        g2.setColor(new Color(30, 24, 10));
        g2.drawString(speaker, x + 32, y + 5);

        g2.setFont(TEXT_FONT);
        g2.setColor(Color.WHITE);
        String visible = lines.get(index).substring(0, charsShown);
        int ty = y + 42;
        for (String row : wrap(visible, g2.getFontMetrics(), w - 48)) {
            g2.drawString(row, x + 24, ty);
            ty += 24;
        }

        if (charsShown == lines.get(index).length() && (blink / 20) % 2 == 0) {
            g2.setColor(new Color(250, 214, 92));
            String hint = index == lines.size() - 1 ? "[E] Đóng" : "[E] Tiếp";
            g2.drawString(hint, x + w - 90, y + h - 14);
        }
    }

    /** Chia đoạn văn thành nhiều dòng sao cho mỗi dòng không rộng quá maxWidth pixel */
    private static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> rows = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = row.length() == 0 ? word : row + " " + word;
            if (fm.stringWidth(test) > maxWidth && row.length() > 0) {
                rows.add(row.toString());
                row = new StringBuilder(word);
            } else {
                row = new StringBuilder(test);
            }
        }
        if (row.length() > 0) {
            rows.add(row.toString());
        }
        return rows;
    }

    public boolean isOpen() {
        return open;
    }
}