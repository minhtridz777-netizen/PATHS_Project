package com.paths.entity.monster;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.KeyEvent;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.TestWindow;
import com.paths.core.World;
import com.paths.entity.player.Player;

/**
 * PHỤ TRÁCH: Dev 4 — BẢN GIAI ĐOẠN 4: thử đánh Boss.
 * Chuột phải vào file -> Run 'MonsterTestMain.main()'
 *
 * Player đứng sẵn trong hầm ngục, gần phòng Boss.
 *   SPACE: chém      K: gây 50 sát thương cho Boss (để nhanh chóng xem pha 2)
 *   L: hồi đầy máu Player (đỡ phải chơi lại khi thử chiêu)
 * Quan sát: vòng đỏ co lại = sắp lao tới -> chạy ngang để né. Dưới 200 máu: hào quang đỏ + cầu lửa.
 */
public class MonsterTestMain {

    public static void main(String[] args) {
        KeyHandler keys = new KeyHandler();
        World world = new World(keys);
        Player player = world.getPlayer();
        player.setPosition(World.tile(31), World.tile(21));
        Boss boss = new Boss(world, World.tile(30), World.tile(24));
        world.addMonster(boss);

        TestWindow.open("Boss", keys,
                () -> {
                    if (keys.consumePress(KeyEvent.VK_K)) boss.takeDamage(50);
                    if (keys.consumePress(KeyEvent.VK_L)) player.heal(999);
                    world.update();
                },
                g2 -> {
                    world.render(g2);
                    g2.setColor(new Color(0, 0, 0, 150));
                    g2.fillRect(0, GamePanel.SCREEN_HEIGHT - 26, GamePanel.SCREEN_WIDTH, 26);
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                    g2.drawString("SPACE: chém  K: Boss -50  L: hồi máu  |  Boss " + boss.getCurrentHp()
                                    + "/400  pha " + boss.getPhase() + "  |  HP " + player.getCurrentHp(),
                            10, GamePanel.SCREEN_HEIGHT - 8);
                });
    }
}