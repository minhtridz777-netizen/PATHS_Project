package com.paths.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.Sound;
import com.paths.core.Sprites;
import com.paths.core.World;
import com.paths.entity.monster.Boss;
import com.paths.entity.object.Item;
import com.paths.entity.object.ItemType;
import com.paths.entity.player.Player;
import com.paths.interfaces.IInteractable;
import com.paths.inventory.Inventory;
import com.paths.quest.Quest;

/**
 * Dev 5. Toàn bộ giao diện trên màn hình (HUD), vẽ theo tọa độ màn hình cố định.
 * Nơi khác chỉ cần gọi showMessage(). Khi túi đồ hoặc hội thoại đang mở, isBlockingGameplay() trả về true.
 */
public class UIManager {

    private static final Font HUD_FONT = new Font("SansSerif", Font.BOLD, 14);
    private static final Font MESSAGE_FONT = new Font("SansSerif", Font.PLAIN, 15);
    private static final Font BOSS_FONT = new Font("Serif", Font.BOLD, 16);
    private static final Font SMALL_FONT = new Font("SansSerif", Font.PLAIN, 12);
    private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 13);
    private static final int MESSAGE_FRAMES = 150; // 150 frame = 2.5 giây
    private static final int MAX_MESSAGES = 4;

    // Kích thước bảng túi đồ: 5 cột x 4 hàng = 20 ô
    private static final int INV_COLS = 5;
    private static final int SLOT = 56;
    private static final int SLOT_GAP = 8;

    protected final World world;
    private final HealthBar playerBar = new HealthBar(48, 20, 200, 16);
    private final HealthBar bossBar = new HealthBar(234, 104, 300, 14);
    private final MiniMap miniMap;
    private final List<Message> messages = new ArrayList<>();

    private boolean inventoryOpen = false;
    private int selectedSlot = 0;

    private final DialogueBox dialogue = new DialogueBox();
    private String bannerTitle;
    private String bannerSubtitle;
    private int bannerTimer = 0;
    private static final int BANNER_FRAMES = 150;

    /** 1 thông báo: nội dung + số frame còn hiện. Class lồng private vì chỉ UIManager dùng */
    private static class Message {
        final String text;
        int timer = MESSAGE_FRAMES;

        Message(String text) {
            this.text = text;
        }
    }

    public UIManager(World world) {
        this.world = world;
        this.miniMap = new MiniMap(world, GamePanel.SCREEN_WIDTH - 160, 15, 145);
    }

    public void update() {
        for (Message m : messages) {
            m.timer--;
        }
        messages.removeIf(m -> m.timer <= 0);
        if (bannerTimer > 0) {
            bannerTimer--;
        }
        if (dialogue.isOpen()) {
            dialogue.update(world.getKeyHandler()); // Đang hội thoại: phím chỉ dành cho khung thoại
            return;
        }
        handleKeys();
    }

    private void handleKeys() {
        KeyHandler keys = world.getKeyHandler();
        Player player = world.getPlayer();
        if (player.isDead()) {
            inventoryOpen = false;
            return;
        }

        if (keys.consumePress(KeyEvent.VK_I)) {
            inventoryOpen = !inventoryOpen;
            keys.clearPresses(); // Bỏ các lần bấm cũ để không lỡ di chuyển ô chọn ngay khi mở
            return;
        }
        if (keys.consumePress(KeyEvent.VK_H)) {
            drinkPotion(player);
        }
        if (!inventoryOpen) {
            return;
        }

        Inventory inv = player.getInventory();
        if (keys.consumePress(KeyEvent.VK_ESCAPE)) inventoryOpen = false;
        if (keys.consumePress(KeyEvent.VK_A) || keys.consumePress(KeyEvent.VK_LEFT)) selectedSlot--;
        if (keys.consumePress(KeyEvent.VK_D) || keys.consumePress(KeyEvent.VK_RIGHT)) selectedSlot++;
        if (keys.consumePress(KeyEvent.VK_W) || keys.consumePress(KeyEvent.VK_UP)) selectedSlot -= INV_COLS;
        if (keys.consumePress(KeyEvent.VK_S) || keys.consumePress(KeyEvent.VK_DOWN)) selectedSlot += INV_COLS;
        selectedSlot = Math.floorMod(selectedSlot, inv.getCapacity()); // Đi quá mép thì vòng lại

        if (keys.consumePress(KeyEvent.VK_ENTER) && selectedSlot < inv.getItems().size()) {
            Item item = inv.getItems().get(selectedSlot);
            if (item.getType() == ItemType.POTION) {
                drinkPotion(player);
            } else if (item.getType() == ItemType.SWORD) {
                player.equipSwordTier(1);
                showMessage("Đang cầm Kiếm sắt (ATK " + player.getAttackPower() + ", tầm " + player.getAttackReach() + ")");
            } else if (item.getType() == ItemType.KNIGHT_SWORD) {
                player.equipSwordTier(2);
                showMessage("Đang cầm Kiếm hiệp sĩ (ATK " + player.getAttackPower() + ", tầm " + player.getAttackReach() + ")");
            } else {
                showMessage(item.getName() + " là trang bị, đã có tác dụng khi nhặt");
            }
        }
    }

    private void drinkPotion(Player player) {
        Inventory inv = player.getInventory();
        if (inv.countOf(ItemType.POTION) == 0) {
            showMessage("Không còn Bình máu");
        } else if (player.getCurrentHp() >= player.getMaxHp()) {
            showMessage("Máu đang đầy");
        } else if (inv.useItemOfType(ItemType.POTION, player)) {
            showMessage("+" + Inventory.POTION_HEAL + " máu");
            Sound.play("potion");
        }
    }

    public void draw(Graphics2D g2) {
        drawStatusPanel(g2);
        miniMap.draw(g2);
        drawQuestTracker(g2);
        drawBossBar(g2);
        drawInteractionPrompt(g2);
        if (!dialogue.isOpen()) {
            drawMessages(g2); // Khung thoại chiếm góc dưới, tạm ẩn thông báo
        }
        drawBanner(g2);
        if (inventoryOpen) {
            drawInventory(g2);
        }
        dialogue.draw(g2);
    }

    /** Chữ lớn giữa màn hình, hiện dần lên trong 0.3 giây đầu và mờ dần trong 0.5 giây cuối */
    private void drawBanner(Graphics2D g2) {
        if (bannerTimer <= 0) {
            return;
        }
        int shown = BANNER_FRAMES - bannerTimer;
        int alpha = Math.min(255, Math.min(shown * 255 / 18, bannerTimer * 255 / 30));
        int y = 200;
        g2.setColor(new Color(16, 20, 24, Math.min(190, alpha)));
        g2.fillRect(0, y - 40, GamePanel.SCREEN_WIDTH, 72);
        g2.setFont(new Font("Serif", Font.BOLD, 30));
        int w = g2.getFontMetrics().stringWidth(bannerTitle);
        g2.setColor(new Color(250, 214, 92, alpha));
        g2.drawString(bannerTitle, (GamePanel.SCREEN_WIDTH - w) / 2, y);
        g2.setFont(HUD_FONT);
        w = g2.getFontMetrics().stringWidth(bannerSubtitle);
        g2.setColor(new Color(255, 255, 255, alpha));
        g2.drawString(bannerSubtitle, (GamePanel.SCREEN_WIDTH - w) / 2, y + 22);
    }

    public void showBanner(String title, String subtitle) {
        bannerTitle = title;
        bannerSubtitle = subtitle;
        bannerTimer = BANNER_FRAMES;
        Sound.play("quest");
    }

    /** Bảng góc trên trái: thanh máu, vàng, sức tấn công, số bình máu */
    private void drawStatusPanel(Graphics2D g2) {
        Player player = world.getPlayer();

        g2.setColor(new Color(16, 20, 24, 190));
        g2.fillRoundRect(10, 10, 250, 64, 12, 12);
        g2.setColor(new Color(255, 255, 255, 40));
        g2.drawRoundRect(10, 10, 250, 64, 12, 12);

        g2.setFont(HUD_FONT);
        g2.setColor(new Color(255, 120, 110));
        g2.drawString("HP", 20, 33);
        playerBar.draw(g2, player);

        // Dòng 2: biểu tượng vẽ bằng hình khối + con số
        int rowY = 58;
        drawCoin(g2, 22, rowY - 11);
        g2.setColor(new Color(250, 214, 92));
        g2.drawString(String.valueOf(player.getGold()), 40, rowY);

        drawSwordIcon(g2, 100, rowY - 12, player.getSwordTier());
        g2.setColor(new Color(220, 226, 236));
        g2.drawString("ATK " + player.getAttackPower(), 118, rowY);

        drawPotionIcon(g2, 190, rowY - 13);
        g2.setColor(new Color(255, 150, 160));
        g2.drawString("x" + player.getInventory().countOf(ItemType.POTION), 206, rowY);
    }

    /** Danh sách nhiệm vụ ngay dưới bản đồ nhỏ: đang làm (sáng) và đã xong (mờ, có dấu tích) */
    private void drawQuestTracker(Graphics2D g2) {
        List<Quest> active = world.getQuestManager().getActiveQuests();
        List<Quest> done = world.getQuestManager().getCompletedQuests();
        if (active.isEmpty() && done.isEmpty()) {
            return;
        }
        int x = GamePanel.SCREEN_WIDTH - 165;
        int y = 140;
        int lineH = 34;
        int h = 26 + (active.size() + done.size()) * lineH;

        g2.setColor(new Color(16, 20, 24, 180));
        g2.fillRoundRect(x, y, 155, h, 10, 10);
        g2.setFont(TITLE_FONT);
        g2.setColor(new Color(250, 214, 92));
        g2.drawString("Nhiệm vụ", x + 10, y + 18);

        int ly = y + 38;
        for (Quest q : active) {
            g2.setFont(TITLE_FONT);
            g2.setColor(Color.WHITE);
            g2.drawString(q.getTitle(), x + 10, ly);
            g2.setFont(SMALL_FONT);
            g2.setColor(new Color(190, 200, 210));
            g2.drawString(q.getDescription() + "  " + q.getProgress() + "/" + q.getTargetAmount(), x + 10, ly + 14);
            ly += lineH;
        }
        for (Quest q : done) {
            g2.setFont(TITLE_FONT);
            g2.setColor(new Color(120, 200, 130));
            drawCheck(g2, x + 10, ly - 9);
            g2.drawString(q.getTitle(), x + 26, ly);
            g2.setFont(SMALL_FONT);
            g2.setColor(new Color(120, 130, 140));
            g2.drawString("Đã hoàn thành", x + 10, ly + 14);
            ly += lineH;
        }
    }

    /** Thanh máu Boss: chỉ hiện khi Boss còn trên bản đồ và đang đánh nhau với Player */
    private void drawBossBar(Graphics2D g2) {
        Boss boss = world.getBoss();
        if (boss == null || !boss.isEngaged()) {
            return;
        }
        g2.setColor(new Color(16, 20, 24, 200));
        g2.fillRoundRect(224, 78, 320, 50, 12, 12);
        g2.setFont(BOSS_FONT);
        String name = boss.getDisplayName();
        int nameWidth = g2.getFontMetrics().stringWidth(name);
        g2.setColor(new Color(214, 170, 255));
        g2.drawString(name, 384 - nameWidth / 2, 98);
        bossBar.draw(g2, boss);
    }

    /** Đứng gần rương / NPC thì hiện viên thuốc "Nhấn [E] để..." ở giữa phía dưới */
    private void drawInteractionPrompt(Graphics2D g2) {
        Player player = world.getPlayer();
        if (player.isDead() || isBlockingGameplay()) {
            return;
        }
        IInteractable target = world.findNearestInteractable(player, GamePanel.TILE_SIZE * 1.3);
        if (target == null) {
            return;
        }
        String text = target.getInteractionPrompt();
        g2.setFont(HUD_FONT);
        int w = g2.getFontMetrics().stringWidth(text) + 28;
        int x = (GamePanel.SCREEN_WIDTH - w) / 2;
        int y = GamePanel.SCREEN_HEIGHT - 70;
        g2.setColor(new Color(16, 20, 24, 210));
        g2.fillRoundRect(x, y, w, 30, 30, 30);
        g2.setColor(new Color(250, 214, 92));
        g2.drawRoundRect(x, y, w, 30, 30, 30);
        g2.setColor(Color.WHITE);
        g2.drawString(text, x + 14, y + 20);
    }

    private void drawInventory(Graphics2D g2) {
        Inventory inv = world.getPlayer().getInventory();
        int rows = (inv.getCapacity() + INV_COLS - 1) / INV_COLS;
        int gridW = INV_COLS * SLOT + (INV_COLS - 1) * SLOT_GAP;
        int gridH = rows * SLOT + (rows - 1) * SLOT_GAP;
        int panelW = gridW + 40;
        int panelH = gridH + 130;
        int px = (GamePanel.SCREEN_WIDTH - panelW) / 2;
        int py = (GamePanel.SCREEN_HEIGHT - panelH) / 2;

        g2.setColor(new Color(0, 0, 0, 120)); // Làm tối cả màn hình phía sau
        g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
        g2.setColor(new Color(28, 32, 40, 240));
        g2.fillRoundRect(px, py, panelW, panelH, 16, 16);
        g2.setColor(new Color(250, 214, 92));
        g2.drawRoundRect(px, py, panelW, panelH, 16, 16);

        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.drawString("Túi đồ  (" + inv.getItems().size() + "/" + inv.getCapacity() + ")", px + 20, py + 30);

        for (int i = 0; i < inv.getCapacity(); i++) {
            int sx = px + 20 + (i % INV_COLS) * (SLOT + SLOT_GAP);
            int sy = py + 46 + (i / INV_COLS) * (SLOT + SLOT_GAP);
            g2.setColor(new Color(50, 56, 68));
            g2.fillRoundRect(sx, sy, SLOT, SLOT, 8, 8);
            if (i < inv.getItems().size()) {
                inv.getItems().get(i).drawIcon(g2, sx + 8, sy + 8, SLOT - 16);
            }
            if (i == selectedSlot) {
                g2.setColor(new Color(250, 214, 92));
                g2.drawRoundRect(sx - 1, sy - 1, SLOT + 1, SLOT + 1, 8, 8);
                g2.drawRoundRect(sx - 2, sy - 2, SLOT + 3, SLOT + 3, 10, 10);
            }
        }

        int infoY = py + 46 + gridH + 26;
        if (selectedSlot < inv.getItems().size()) {
            Item item = inv.getItems().get(selectedSlot);
            g2.setFont(HUD_FONT);
            g2.setColor(Color.WHITE);
            g2.drawString(item.getName(), px + 20, infoY);
            g2.setFont(SMALL_FONT);
            g2.setColor(new Color(190, 200, 210));
            g2.drawString(item.getType().getDescription(), px + 20, infoY + 18);
        }
        g2.setFont(SMALL_FONT);
        g2.setColor(new Color(140, 150, 160));
        g2.drawString("WASD: chọn   ENTER: dùng   I / ESC: đóng", px + 20, py + panelH - 14);
    }

    /** Thông báo xếp chồng ở góc dưới trái, mờ dần trong 0.5 giây cuối */
    private void drawMessages(Graphics2D g2) {
        g2.setFont(MESSAGE_FONT);
        int y = GamePanel.SCREEN_HEIGHT - 20;
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message m = messages.get(i);
            int alpha = Math.min(255, m.timer * 255 / 30);
            int w = g2.getFontMetrics().stringWidth(m.text) + 20;
            g2.setColor(new Color(16, 20, 24, Math.min(190, alpha)));
            g2.fillRoundRect(10, y - 18, w, 26, 10, 10);
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.drawString(m.text, 20, y);
            y -= 32;
        }
    }

    /** Dấu tích vẽ bằng 2 nét (không dùng ký tự ✓ vì nhiều font của Java không có ký tự này) */
    private void drawCheck(Graphics2D g2, int x, int y) {
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawPolyline(new int[]{x, x + 4, x + 11}, new int[]{y + 5, y + 9, y}, 3);
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawCoin(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(214, 160, 40));
        g2.fillOval(x, y, 13, 13);
        g2.setColor(new Color(250, 214, 92));
        g2.fillOval(x + 2, y + 2, 9, 9);
    }

    /** Icon kiếm đang dùng trên HUD: hiển thị đúng Kiếm ban đầu / Kiếm sắt / Kiếm hiệp sĩ */
    private void drawSwordIcon(Graphics2D g2, int x, int y, int swordTier) {
        String path = switch (swordTier) {
            case 1 -> "/items/sword_iron.png";
            case 2 -> "/items/sword_knight.png";
            default -> "/items/sword_basic.png";
        };
        BufferedImage img = Sprites.image(path);
        if (img != null) {
            g2.drawImage(img, x - 2, y - 2, 18, 18, null);
            return;
        }
        g2.setColor(new Color(200, 210, 224));
        g2.fillRect(x + 6, y, 3, 10);
        g2.setColor(new Color(150, 100, 50));
        g2.fillRect(x + 3, y + 10, 9, 2);
        g2.fillRect(x + 6, y + 12, 3, 3);
    }

    private void drawPotionIcon(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(200, 210, 224));
        g2.fillRect(x + 4, y, 5, 4);
        g2.setColor(new Color(220, 60, 80));
        g2.fillOval(x, y + 3, 13, 12);
    }

    /** Thêm thông báo. Nếu trùng với thông báo mới nhất đang hiện thì chỉ làm mới thời gian */
    public void showMessage(String text) {
        if (!messages.isEmpty()) {
            Message last = messages.get(messages.size() - 1);
            if (last.text.equals(text)) {
                last.timer = MESSAGE_FRAMES;
                return;
            }
        }
        messages.add(new Message(text));
        if (messages.size() > MAX_MESSAGES) {
            messages.remove(0);
        }
    }

    public boolean isInventoryOpen() {
        return inventoryOpen;
    }

    public void showDialogue(String speaker, List<String> lines) {
        inventoryOpen = false;
        dialogue.open(speaker, lines);
    }

    public boolean isDialogueOpen() {
        return dialogue.isOpen();
    }

    public boolean isBlockingGameplay() {
        return isInventoryOpen() || isDialogueOpen();
    }
}
