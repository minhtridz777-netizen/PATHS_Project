package com.paths.entity.object;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

import com.paths.core.GamePanel;
import com.paths.core.World;
import com.paths.entity.GameObject;
import com.paths.entity.player.Player;
import com.paths.interfaces.IInteractable;
import com.paths.world.Camera;
import java.awt.image.BufferedImage;
import com.paths.core.Sound;
import com.paths.core.Sprites;

/** Dev 4. Rương kho báu: Thường (gỗ), Vàng (rơi Kiếm sắt), Hiệp sĩ - Rương 3 (rơi Kiếm hiệp sĩ). */
public class Chest extends GameObject implements IInteractable {

    public enum Tier { NORMAL, GOLDEN, KNIGHT }

    private static final Color WOOD = new Color(150, 100, 48);
    private static final Color WOOD_DARK = new Color(104, 66, 30);
    private static final Color METAL = new Color(120, 124, 136);
    private static final Color GOLD_TRIM = new Color(232, 186, 64);
    private static final Color KNIGHT_TRIM = new Color(155, 175, 245);

    protected final World world;
    private final Tier tier;
    private final boolean golden;
    private final LootTable loot;
    private boolean open = false;
    private int openTimer = 0;

    public Chest(World world, double x, double y, boolean golden) {
        this(world, x, y, golden ? Tier.GOLDEN : Tier.NORMAL);
    }

    public Chest(World world, double x, double y, Tier tier) {
        super(x, y, GamePanel.TILE_SIZE, GamePanel.TILE_SIZE);
        this.world = world;
        this.tier = tier;
        this.golden = (tier == Tier.GOLDEN);
        this.loot = switch (tier) {
            case GOLDEN -> new LootTable().add(ItemType.SWORD, 1).add(ItemType.GEM, 1).add(ItemType.POTION, 1);
            case KNIGHT -> new LootTable().add(ItemType.KNIGHT_SWORD, 1).add(ItemType.GEM, 1).add(ItemType.POTION, 1);
            case NORMAL -> new LootTable().add(ItemType.GOLD, 1).add(ItemType.GOLD, 0.5)
                    .add(ItemType.POTION, 0.7).add(ItemType.GEM, 0.25);
        };
    }

    @Override
    public void update() {
        if (open && openTimer < 40) {
            openTimer++;
        }
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        int sx = screenX(camera);
        int sy = screenY(camera);
        double u = width / 16.0;
        Color trim = switch (tier) {
            case GOLDEN -> GOLD_TRIM;
            case KNIGHT -> KNIGHT_TRIM;
            case NORMAL -> METAL;
        };

        // Ánh sáng tỏa ra khi vừa mở, mờ dần trong 40 frame
        if (open && openTimer < 40) {
            int alpha = (int) (150 * (1 - openTimer / 40.0));
            g2.setColor(tier == Tier.KNIGHT ? new Color(165, 210, 255, alpha) : new Color(255, 230, 140, alpha));
            int r = (int) (width * 0.4 + openTimer);
            g2.fillOval(sx + width / 2 - r, sy + height / 2 - r, r * 2, r * 2);
        }

        g2.setColor(new Color(0, 0, 0, 70));
        g2.fillOval(sx + 4, sy + height - 8, width - 8, 8);

        String prefix = switch (tier) {
            case GOLDEN -> "/items/chest_gold_";
            case KNIGHT -> "/items/chest_knight_";
            case NORMAL -> "/items/chest_";
        };
        String stateSuffix = !open ? "closed.png" : (openTimer < 8 ? "half.png" : "open.png");
        BufferedImage img = Sprites.image(prefix + stateSuffix);
        if (img == null && tier != Tier.NORMAL) {
            img = Sprites.image("/items/chest_" + (!open ? "closed.png" : "open.png"));
        } else if (img == null && open && openTimer < 8) {
            img = Sprites.image(prefix + "open.png");
        }
        if (img != null) {
            int popOffset = (open && openTimer < 8) ? -2 : 0; // Nảy nhẹ khi nắp vừa bật
            g2.drawImage(img, sx, sy + popOffset, width, height, null);
            return;
        }
        px(g2, sx, sy, u, WOOD_DARK, 2, 7, 12, 8);   // thân rương
        px(g2, sx, sy, u, WOOD, 3, 8, 10, 6);
        px(g2, sx, sy, u, trim, 2, 10, 12, 1);       // đai kim loại
        px(g2, sx, sy, u, trim, 7, 9, 2, 3);         // ổ khóa

        if (!open) {
            px(g2, sx, sy, u, WOOD_DARK, 2, 4, 12, 4); // nắp đóng
            px(g2, sx, sy, u, WOOD, 3, 4, 10, 2);
            px(g2, sx, sy, u, trim, 2, 6, 12, 1);
        } else {
            px(g2, sx, sy, u, new Color(40, 24, 12), 3, 7, 10, 2); // lòng rương tối
            px(g2, sx, sy, u, WOOD_DARK, 2, 2, 12, 3);              // nắp bật ngửa ra sau
            px(g2, sx, sy, u, trim, 2, 4, 12, 1);
        }
    }

    private static void px(Graphics2D g2, int x, int y, double u, Color c, double gx, double gy, double gw, double gh) {
        g2.setColor(c);
        int x0 = x + (int) Math.round(gx * u);
        int y0 = y + (int) Math.round(gy * u);
        g2.fillRect(x0, y0, x + (int) Math.round((gx + gw) * u) - x0, y + (int) Math.round((gy + gh) * u) - y0);
    }

    @Override
    public void onInteract(Player player) {
        if (open) {
            return;
        }
        open = true;
        Sound.play("chest");
        // Vật phẩm xếp hình rẻ quạt phía dưới rương
        List<ItemType> drops = loot.roll();
        for (int i = 0; i < drops.size(); i++) {
            double spread = drops.size() == 1 ? 0 : (i / (double) (drops.size() - 1) - 0.5) * 2; // -1 .. 1
            double ix = getCenterX() - Item.SIZE / 2.0 + spread * 34;
            double iy = y + height + 4 - Math.abs(spread) * 10;
            world.addItem(new Item(ix, iy, drops.get(i)));
        }
        world.onChestOpened(this);
        String msg = switch (tier) {
            case GOLDEN -> "Rương vàng đã mở!";
            case KNIGHT -> "Rương hiệp sĩ đã mở!";
            case NORMAL -> "Đã mở rương!";
        };
        world.getUIManager().showMessage(msg);
    }

    @Override
    public String getInteractionPrompt() {
        return switch (tier) {
            case GOLDEN -> "Nhấn [E] để mở rương vàng";
            case KNIGHT -> "Nhấn [E] để mở rương hiệp sĩ";
            case NORMAL -> "Nhấn [E] để mở rương";
        };
    }

    @Override
    public boolean canInteract() {
        return !open;
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isGolden() {
        return golden;
    }
}