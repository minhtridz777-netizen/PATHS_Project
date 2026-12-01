package com.paths.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.TestWindow;
import com.paths.core.World;
import com.paths.entity.object.Chest;
import com.paths.entity.object.Item;
import com.paths.entity.object.ItemType;
import com.paths.entity.player.Player;
import com.paths.quest.Quest;
import com.paths.quest.QuestManager;

/**
 * PHỤ TRÁCH: Dev 5 — BẢN GIAI ĐOẠN 3: thử túi đồ, nhiệm vụ, gợi ý tương tác.
 * Chuột phải vào file -> Run 'UITestMain.main()'
 *
 * Dữ liệu giả: 3 Bình máu + 1 Kiếm trong túi, 3 nhiệm vụ, 1 rương cạnh Player.
 *   I: mở túi đồ   H: uống bình máu   K: -20 máu
 *   1: giả lập giết 1 Slime   2: giả lập mở 1 rương   3: giả lập giết Boss
 * Ở nhánh của Dev 5, icon vật phẩm vẫn là ô vàng (bản khung) vì Dev 4 đang vẽ icon song song.
 */
public class UITestMain {

    public static void main(String[] args) {
        KeyHandler keys = new KeyHandler();
        World world = new World(keys);
        Player player = world.getPlayer();
        player.setPosition(World.tile(6), World.tile(11));
        world.addChest(new Chest(world, World.tile(7), World.tile(11), false));

        for (int i = 0; i < 3; i++) {
            player.getInventory().addItem(new Item(0, 0, ItemType.POTION));
        }
        player.getInventory().addItem(new Item(0, 0, ItemType.SWORD));

        QuestManager qm = world.getQuestManager();
        qm.addQuest(new Quest("q1", "Dọn dẹp đồng cỏ", "Diệt Slime", "KILL_SLIME", 5));
        qm.addQuest(new Quest("q2", "Thợ săn kho báu", "Mở rương", "OPEN_CHEST", 3));
        qm.addQuest(new Quest("q3", "Ánh sáng cuối hầm", "Hạ Boss", "KILL_BOSS", 1));

        TestWindow.open("Giao diện - Giai đoạn 3", keys,
                () -> {
                    if (keys.consumePress(KeyEvent.VK_K)) player.takeDamage(20);
                    if (keys.consumePress(KeyEvent.VK_1)) qm.onMonsterKilled("SLIME");
                    if (keys.consumePress(KeyEvent.VK_2)) qm.onChestOpened();
                    if (keys.consumePress(KeyEvent.VK_3)) qm.onMonsterKilled("BOSS");
                    world.update();
                },
                g2 -> {
                    world.render(g2);
                    drawHelp(g2);
                });
    }

    private static void drawHelp(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.setColor(Color.WHITE);
        g2.drawString("I: túi đồ  H: uống  K: -20 máu  1: diệt Slime  2: mở rương  3: hạ Boss",
                330, GamePanel.SCREEN_HEIGHT - 10);
    }
}