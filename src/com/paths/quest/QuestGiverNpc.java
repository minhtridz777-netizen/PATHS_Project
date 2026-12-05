package com.paths.quest;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import com.paths.core.GamePanel;
import com.paths.core.Sprites;
import com.paths.core.World;
import com.paths.entity.GameObject;
import com.paths.entity.object.Item;
import com.paths.entity.object.ItemType;
import com.paths.entity.player.Player;
import com.paths.interfaces.IInteractable;
import com.paths.ui.UIManager;
import com.paths.world.Camera;

/** Dev 5. NPC Già làng: nói chuyện để nhận nhiệm vụ và nhận thưởng. Lời thoại theo biến stage. */
public class QuestGiverNpc extends GameObject implements IInteractable {

    private static final String NAME = "Già làng";
    private static final int REWARD_GOLD = 100;
    private static final int REWARD_POTIONS = 4;

    protected final World world;
    private int stage = 0;
    private int animCounter = 0;
    private boolean facingLeft = false;

    public QuestGiverNpc(World world, double x, double y) {
        super(x, y, GamePanel.TILE_SIZE, GamePanel.TILE_SIZE);
        this.world = world;
    }

    @Override
    public void update() {
        animCounter++;
        Player p = world.getPlayer();
        if (p != null && distanceTo(p) < GamePanel.TILE_SIZE * 3.5) {
            double dx = p.getCenterX() - getCenterX();
            if (Math.abs(dx) > 4) {
                facingLeft = dx < 0;
            }
        }
    }

    @Override
    public void onInteract(Player player) {
        UIManager ui = world.getUIManager();
        QuestManager qm = world.getQuestManager();

        switch (stage) {
            case 0 -> {
                ui.showDialogue(NAME, List.of(
                        "Chào cháu! Ta là già làng. Haizzz, dạo này làng ta không được yên ổn...",
                        "Slime tràn ngập đồng cỏ phía nam, còn lũ Skeleton thì lảng vảng khắp khu rừng phía đông còn Chúa tể bóng tối thì biến lâu đài thành hầm ngục:((((",
                        "Cháu hãy dọn 5 Slime, diệt 3 Skeleton và mở 3 rương lấy đồ. Xong việc quay lại đây ta sẽ có hậu tạ!"));
                qm.addQuest(new Quest("q1", "Dọn dẹp đồng cỏ", "Diệt Slime", "KILL_SLIME", 5));
                qm.addQuest(new Quest("q2", "Thợ săn kho báu", "Mở rương", "OPEN_CHEST", 3));
                qm.addQuest(new Quest("q3", "Dọn đường vào hầm", "Diệt Skeleton", "KILL_SKELETON", 3));
                stage = 1;
            }
            case 1 -> {
                if (qm.isAllCompleted()) {
                    giveReward(player);
                    ui.showDialogue(NAME, List.of(
                            "Cháu làm được thật rồi! Ta thay mặt cả cái làng này cảm ơn cháu.",
                            "Đây là chút quà: " + REWARD_GOLD + " vàng và " + REWARD_POTIONS + " Bình máu. Cháu thương thì thương cho chót, có thể nào đánh đuổi tên Chúa tể Bóng tối kia ra khỏi lâu đài được không?"));
                    stage = 2;
                } else {
                    int left = qm.getActiveQuests().size();
                    ui.showDialogue(NAME, List.of(
                            "Cháu còn " + left + " nhiệm vụ nữa. Làm xong đi rồi hẵng quay lại nhé.",
                            "Nhớ là có 1 rương vàng giấu trong rừng phía đông, bên trong có thanh kiếm tốt lắm!"));
                }
            }
            default -> ui.showDialogue(NAME, List.of(
                    "Trong lâu đài còn giấu một thanh kiếm rất mạnh mẽ. Ta nghĩ cháu là người xứng đáng có được nó hơn ai hết!"));
        }
    }

    private void giveReward(Player player) {
        player.addGold(REWARD_GOLD);
        for (int i = 0; i < REWARD_POTIONS; i++) {
            player.getInventory().addItem(new Item(0, 0, ItemType.POTION));
        }
    }

    /** Có việc mới cho người chơi -> hiện dấu "!" */
    private boolean hasNews() {
        return stage == 0 || (stage == 1 && world.getQuestManager().isAllCompleted());
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        int sx = screenX(camera);
        int sy = screenY(camera);
        double u = width / 16.0;

        g2.setColor(new Color(0, 0, 0, 70));
        g2.fillOval(sx + (int) (3 * u), sy + (int) (13.5 * u), (int) (10 * u), (int) (3 * u));

        BufferedImage img = Sprites.image("/npc/elder.png");
        if (img != null) {
            int cols = Math.max(1, img.getWidth() / Math.max(1, img.getHeight()));
            if (cols > 1) {
                BufferedImage[][] grid = Sprites.grid("/npc/elder.png", cols, 1);
                BufferedImage frame = grid[0][(animCounter / 18) % cols];
                Sprites.draw(g2, frame, sx, sy, width, height, facingLeft);
            } else {
                Sprites.draw(g2, img, sx, sy, width, height, facingLeft);
            }
        } else {
            drawPixelElder(g2, sx, sy, u);
        }

        if (hasNews()) {
            int bob = (int) Math.round(Math.sin(animCounter * 0.12) * 3);
            g2.setColor(new Color(250, 214, 92));
            g2.fillRoundRect(sx + width / 2 - 9, sy - 26 + bob, 18, 22, 8, 8);
            g2.setColor(new Color(40, 30, 10));
            g2.setFont(new Font("SansSerif", Font.BOLD, 15));
            g2.drawString("!", sx + width / 2 - 3, sy - 10 + bob);
        }
    }

    /** Vẽ Già làng bằng hình khối khi chưa có ảnh res/npc/elder.png */
    private void drawPixelElder(Graphics2D g2, int x, int y, double u) {
        px(g2, x, y, u, new Color(70, 82, 130), 4, 8, 8, 6);    // Áo choàng
        px(g2, x, y, u, new Color(250, 214, 92), 7, 8, 2, 6);   // Dải áo vàng
        px(g2, x, y, u, new Color(235, 194, 156), 5, 3, 6, 5);  // Khuôn mặt
        px(g2, x, y, u, new Color(230, 232, 238), 5, 6, 6, 3);  // Râu trắng
        px(g2, x, y, u, new Color(55, 64, 105), 4, 1, 8, 3);    // Mũ
        px(g2, x, y, u, new Color(30, 30, 36), 6, 4.5, 1, 1);   // Mắt trái
        px(g2, x, y, u, new Color(30, 30, 36), 9, 4.5, 1, 1);   // Mắt phải
        px(g2, x, y, u, new Color(128, 84, 46), 12.5, 5, 1.5, 9); // Gậy gỗ
    }

    private static void px(Graphics2D g2, int x, int y, double u, Color c, double gx, double gy, double gw, double gh) {
        g2.setColor(c);
        int x0 = x + (int) Math.round(gx * u);
        int y0 = y + (int) Math.round(gy * u);
        g2.fillRect(x0, y0, x + (int) Math.round((gx + gw) * u) - x0, y + (int) Math.round((gy + gh) * u) - y0);
    }

    @Override
    public String getInteractionPrompt() {
        return "Nhấn [E] để nói chuyện với " + NAME;
    }
}