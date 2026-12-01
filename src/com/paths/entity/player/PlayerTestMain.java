package com.paths.entity.player;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.TestWindow;
import com.paths.core.World;
import com.paths.entity.monster.Skeleton;
import com.paths.entity.monster.Slime;

/**
 * PHỤ TRÁCH: Dev 2 — BẢN GIAI ĐOẠN 4: thử kỹ năng Lướt.
 * Chuột phải vào file -> Run 'PlayerTestMain.main()'
 *
 *   WASD + SHIFT: lướt (thấy bóng mờ)   SPACE: chém
 * Thử lướt XUYÊN qua Skeleton: không bị mất máu vì đang lướt thì né được đòn.
 * Thử lướt vào tường: phải dừng ở sát tường, không xuyên qua.
 */
public class PlayerTestMain {

    public static void main(String[] args) {
        KeyHandler keys = new KeyHandler();
        World world = new World(keys);
        Player player = world.getPlayer();
        player.setPosition(World.tile(6), World.tile(11));
        world.addMonster(new Skeleton(world, World.tile(10), World.tile(11)));
        world.addMonster(new Slime(world, World.tile(8), World.tile(14)));

        TestWindow.open("Player - lướt", keys,
                world::update,
                g2 -> {
                    world.render(g2);
                    drawInfo(g2, player);
                });
    }

    private static void drawInfo(Graphics2D g2, Player p) {
        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRect(0, GamePanel.SCREEN_HEIGHT - 26, GamePanel.SCREEN_WIDTH, 26);
        // Thanh hồi chiêu lướt
        g2.setColor(new Color(60, 70, 90));
        g2.fillRect(560, GamePanel.SCREEN_HEIGHT - 18, 190, 10);
        g2.setColor(new Color(120, 200, 255));
        g2.fillRect(560, GamePanel.SCREEN_HEIGHT - 18, (int) (190 * p.getDashReadiness()), 10);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2.setColor(Color.WHITE);
        g2.drawString("WASD + SHIFT: lướt   SPACE: chém   |   HP " + p.getCurrentHp()
                + (p.isDashing() ? "   ĐANG LƯỚT" : ""), 10, GamePanel.SCREEN_HEIGHT - 8);
    }
}