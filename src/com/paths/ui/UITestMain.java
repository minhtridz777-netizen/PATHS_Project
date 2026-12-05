package com.paths.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.TestWindow;
import com.paths.core.World;
import com.paths.entity.player.Player;
import com.paths.quest.QuestGiverNpc;
import com.paths.quest.QuestManager;

/**
 * PHỤ TRÁCH: Dev 5 — BẢN GIAI ĐOẠN 4: thử NPC, hội thoại, banner.
 * Chuột phải vào file -> Run 'UITestMain.main()'
 *
 * Già làng đứng ngay cạnh Player. Phím E (Dev 2 đã làm ở Giai đoạn 3) để nói chuyện.
 *   E: nói chuyện / sang câu tiếp      1: giả lập giết 5 Slime   2: mở 3 rương   3: diệt 3 Skeleton
 * Kịch bản thử: E (nhận 3 nhiệm vụ) -> 1, 2, 3 (thấy 3 banner) -> E lần nữa (nhận thưởng)
 */
public class UITestMain {

    public static void main(String[] args) {
        KeyHandler keys = new KeyHandler();
        World world = new World(keys);
        Player player = world.getPlayer();
        player.setPosition(World.tile(6), World.tile(6));
        world.addNpc(new QuestGiverNpc(world, World.tile(8), World.tile(6)));
        QuestManager qm = world.getQuestManager();

        TestWindow.open("Giao diện - NPC & hội thoại", keys,
                () -> {
                    if (keys.consumePress(KeyEvent.VK_1)) for (int i = 0; i < 5; i++) qm.onMonsterKilled("SLIME");
                    if (keys.consumePress(KeyEvent.VK_2)) for (int i = 0; i < 3; i++) qm.onChestOpened();
                    if (keys.consumePress(KeyEvent.VK_3)) for (int i = 0; i < 3; i++) qm.onMonsterKilled("SKELETON");
                    if (keys.consumePress(KeyEvent.VK_T)) {
                        world.getUIManager().showDialogue("Người thử", List.of(
                                "Đây là câu thoại thứ nhất. Chữ hiện dần từng ký tự.",
                                "Còn đây là câu thứ hai, dài hơn một chút để bạn kiểm tra khung thoại có tự xuống dòng khi chữ chạm mép phải hay không."));
                    }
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
        g2.drawString("T: thử hội thoại   E: nói chuyện   1: diệt 5 Slime   2: mở 3 rương   3: diệt 3 Skeleton", 400, 160);
    }
}
