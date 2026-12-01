package com.paths.core;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import com.paths.entity.GameObject;
import com.paths.entity.monster.Boss;
import com.paths.entity.monster.Monster;
import com.paths.entity.object.Chest;
import com.paths.entity.object.Item;
import com.paths.entity.player.Player;
import com.paths.interfaces.IInteractable;
import com.paths.quest.QuestGiverNpc;
import com.paths.quest.QuestManager;
import com.paths.ui.UIManager;
import com.paths.world.Camera;
import com.paths.world.CollisionChecker;
import com.paths.world.LightingEffect;
import com.paths.world.TileManager;
import com.paths.entity.monster.Skeleton;
import com.paths.entity.monster.Slime;
import com.paths.quest.Quest;

/**
 * Dev 1. Toàn bộ thế giới của 1 ván chơi: bản đồ, camera, Player, quái, vật phẩm, rương, NPC, nhiệm vụ, UI.
 * Các module gọi nhau qua World (world.getPlayer(), world.addItem()...) thay vì gọi thẳng nhau.
 * Chỉ Dev 1 sửa file này.
 */
public class World {

    private final KeyHandler keys;

    private final TileManager tileManager;          // Dev 3
    private final CollisionChecker collisionChecker; // Dev 3
    private final Camera camera;                    // Dev 3
    private final LightingEffect lighting;          // Dev 3

    private final Player player;                    // Dev 2

    /** Gom nhóm thực thể theo từng bản đồ để khi qua Cổng dịch chuyển không bị lẫn Quái/Rương/NPC giữa 2 tầng */
    private static class LevelEntities {
        final List<Monster> monsters = new ArrayList<>(); // Dev 4
        final List<Item> items = new ArrayList<>();       // Dev 4
        final List<Chest> chests = new ArrayList<>();     // Dev 4
        final List<QuestGiverNpc> npcs = new ArrayList<>(); // Dev 5
    }

    private final LevelEntities map01Entities = new LevelEntities();
    private final LevelEntities map02Entities = new LevelEntities();
    private LevelEntities activeEntities = map01Entities;
    private boolean inDungeonMap = false;

    private final QuestManager questManager;        // Dev 5
    private final UIManager uiManager;              // Dev 5

    private boolean bossDefeated = false;

    public World(KeyHandler keys) {
        this.keys = keys;
        // Thứ tự quan trọng: bản đồ trước, rồi những thứ cần đến bản đồ
        tileManager = new TileManager();
        collisionChecker = new CollisionChecker(tileManager);
        camera = new Camera(GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
        lighting = new LightingEffect(tileManager);
        player = new Player(this, keys);
        questManager = new QuestManager(this);
        uiManager = new UIManager(this);
    }

    /**
     * Đặt người chơi, quái, rương, NPC lên bản đồ. Tọa độ tính theo Ô (cột, hàng), dùng hàm tile(n).
     * Map 01 giữ đúng toàn bộ vị trí theo kế hoạch gốc; Boss và đội canh gác tầng sâu nằm ở Map 02.
     */
    public void spawnLevel() {
        player.setPosition(tile(6), tile(6));

        // ================= MAP 01: MẶT ĐẤT & TIỀN SẢNH HẦM NGỤC (ĐÚNG BẢN GỐC) =================
        activeEntities = map01Entities;

        // Slime ở đồng cỏ bên trái sông
        int[][] slimes = {{12, 11}, {15, 17}, {10, 18}, {13, 24}, {4, 13}, {16, 10}};
        for (int[] p : slimes) {
            addMonster(new Slime(this, tile(p[0]), tile(p[1])));
        }

        // Skeleton trong rừng (bên phải sông) và tiền sảnh hầm ngục Map 01
        int[][] skeletons = {{25, 5}, {30, 8}, {35, 4}, {27, 11}, {36, 10}, {28, 20}, {34, 20}};
        for (int[] p : skeletons) {
            addMonster(new Skeleton(this, tile(p[0]), tile(p[1])));
        }

        // Rương trên Map 01: 4 rương thường + 1 rương vàng (có Kiếm sắt) giấu trong rừng
        int[][] chestSpots = {{3, 3}, {11, 27}, {37, 2}, {35, 26}};
        for (int[] p : chestSpots) {
            addChest(new Chest(this, tile(p[0]), tile(p[1]), false));
        }
        addChest(new Chest(this, tile(33), tile(11), true));

        // NPC Già làng đứng trong làng, nói chuyện để nhận nhiệm vụ
        addNpc(new QuestGiverNpc(this, tile(8), tile(4)));

        // ================= MAP 02: TẦNG SÂU HẦM NGỤC & ĐẠI SẢNH BOSS =================
        activeEntities = map02Entities;

        int[][] deepSkeletons = {{16, 10}, {8, 18}, {28, 20}};
        for (int[] p : deepSkeletons) {
            addMonster(new Skeleton(this, tile(p[0]), tile(p[1])));
        }
        addChest(new Chest(this, tile(35), tile(26), Chest.Tier.KNIGHT));
        addMonster(new Boss(this, tile(20), tile(26)));

        // Khởi đầu ván chơi ở Map 01
        inDungeonMap = tileManager.isDungeonMap();
        activeEntities = inDungeonMap ? map02Entities : map01Entities;
    }

    /** Cập nhật cả thế giới mỗi frame. Thứ tự: bản đồ -> UI -> người chơi -> bẫy/cổng/ánh sáng -> quái -> đồ vật -> camera */
    public void update() {
        tileManager.update();
        uiManager.update();

        // Khi đang mở túi đồ hoặc đang nói chuyện với NPC thì thế giới đứng yên
        if (uiManager.isBlockingGameplay()) {
            return;
        }

        double prevX = player.getX();
        double prevY = player.getY();
        player.update();
        if (player.getX() != prevX || player.getY() != prevY) {
            Rectangle b = player.getBounds();
            tileManager.addFootprint(b.getCenterX(), b.y + b.height - 2);
        }

        tileManager.updateFeatures(player, camera);
        if (tileManager.isDungeonMap() != inDungeonMap) {
            inDungeonMap = tileManager.isDungeonMap();
            activeEntities = inDungeonMap ? map02Entities : map01Entities;
            uiManager.showMessage("Đã vào: " + tileManager.getCurrentMapName());
        }
        lighting.update(player);

        // Duyệt trên BẢN SAO danh sách: trong lúc update, quái có thể chết và rơi đồ
        // (thêm phần tử vào items), duyệt bản sao thì không bị lỗi ConcurrentModificationException
        for (Monster m : new ArrayList<>(activeEntities.monsters)) {
            m.update();
        }
        for (Item item : new ArrayList<>(activeEntities.items)) {
            item.update();
        }
        for (Chest chest : new ArrayList<>(activeEntities.chests)) {
            chest.update();
        }
        for (QuestGiverNpc npc : activeEntities.npcs) {
            npc.update();
        }

        activeEntities.monsters.removeIf(Monster::isRemovable);
        activeEntities.items.removeIf(Item::isPickedUp);

        questManager.update();
        camera.update(player, tileManager.getMapWidthPx(), tileManager.getMapHeightPx());
    }

    /** Vẽ theo lớp (layer): vẽ sau sẽ đè lên vẽ trước. UI luôn vẽ cuối cùng. */
    public void render(Graphics2D g2) {
        tileManager.draw(g2, camera);
        for (Chest chest : activeEntities.chests) {
            chest.draw(g2, camera);
        }
        for (Item item : activeEntities.items) {
            item.draw(g2, camera);
        }
        for (QuestGiverNpc npc : activeEntities.npcs) {
            npc.draw(g2, camera);
        }
        for (Monster m : activeEntities.monsters) {
            m.draw(g2, camera);
        }
        player.draw(g2, camera);
        lighting.draw(g2, player, camera);
        uiManager.draw(g2);
    }

    // ===================== SỰ KIỆN (các Dev khác gọi vào) =====================

    /** Monster (Dev 4) gọi khi 1 con quái vừa chết */
    public void onMonsterKilled(Monster monster) {
        questManager.onMonsterKilled(monster.getKind());
        if (monster instanceof Boss) {
            bossDefeated = true;
        }
    }

    /** Chest (Dev 4) gọi khi người chơi vừa mở 1 rương */
    public void onChestOpened(Chest chest) {
        questManager.onChestOpened();
    }

    /**
     * Tìm vật thể tương tác được (rương, NPC) gần nhất trong bán kính maxDistance (px).
     * Player (Dev 2) dùng khi bấm E, UIManager (Dev 5) dùng để hiện dòng gợi ý "Nhấn [E]...".
     * Trả về null nếu không có gì ở gần.
     */
    public IInteractable findNearestInteractable(GameObject from, double maxDistance) {
        IInteractable best = null;
        double bestDist = maxDistance;
        List<GameObject> candidates = new ArrayList<>();
        candidates.addAll(activeEntities.chests);
        candidates.addAll(activeEntities.npcs);
        for (GameObject obj : candidates) {
            IInteractable target = (IInteractable) obj;
            double d = from.distanceTo(obj);
            if (target.canInteract() && d <= bestDist) {
                best = target;
                bestDist = d;
            }
        }
        return best;
    }

    // ===================== THÊM ĐỐI TƯỢNG =====================

    public void addMonster(Monster monster) {
        activeEntities.monsters.add(monster);
    }

    /** Thêm vật phẩm lên bản đồ (vd quái chết rơi đồ, rương mở ra đồ) */
    public void addItem(Item item) {
        activeEntities.items.add(item);
    }

    public void addChest(Chest chest) {
        activeEntities.chests.add(chest);
    }

    public void addNpc(QuestGiverNpc npc) {
        activeEntities.npcs.add(npc);
    }

    // ===================== GETTER =====================

    public KeyHandler getKeyHandler() { return keys; }
    public TileManager getTileManager() { return tileManager; }
    public CollisionChecker getCollisionChecker() { return collisionChecker; }
    public Camera getCamera() { return camera; }
    public Player getPlayer() { return player; }
    public List<Monster> getMonsters() { return activeEntities.monsters; }
    public List<Item> getItems() { return activeEntities.items; }
    public List<Chest> getChests() { return activeEntities.chests; }
    public List<QuestGiverNpc> getNpcs() { return activeEntities.npcs; }
    public QuestManager getQuestManager() { return questManager; }
    public UIManager getUIManager() { return uiManager; }

    /** Boss còn sống trên bản đồ hiện tại (null nếu không có hoặc đã bị xóa) */
    public Boss getBoss() {
        for (Monster m : activeEntities.monsters) {
            if (m instanceof Boss boss) {
                return boss;
            }
        }
        return null;
    }

    public boolean isBossDefeated() {
        return bossDefeated;
    }

    /** Đổi số Ô sang pixel. Ví dụ tile(5) = 240 */
    public static int tile(int n) {
        return n * GamePanel.TILE_SIZE;
    }
}
