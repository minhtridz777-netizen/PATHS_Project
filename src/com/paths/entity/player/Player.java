package com.paths.entity.player;

import java.awt.Graphics2D;
import java.awt.Rectangle;

import com.paths.core.GamePanel;
import com.paths.core.KeyHandler;
import com.paths.core.World;
import com.paths.entity.Direction;
import com.paths.entity.Entity;
import com.paths.inventory.Inventory;
import com.paths.world.Camera;

import java.util.HashSet;
import java.util.Set;
import com.paths.entity.monster.Monster;
import com.paths.world.CollisionChecker;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import com.paths.entity.object.Item;
import com.paths.interfaces.IInteractable;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.util.ArrayDeque;
import java.util.Deque;
import com.paths.core.Sound;

/** Dev 2. Nhân vật chính: di chuyển, chém, bị đánh, tương tác, nhặt đồ, lướt. */
public class Player extends Entity {

    public static final int BASE_DAMAGE = 10;
    private static final int ATTACK_DURATION = 14;
    private static final int ATTACK_COOLDOWN = 22;
    private static final int INVINCIBLE_FRAMES = 50;
    // Tầm đánh tăng dần theo 3 cấp kiếm: Kiếm ban đầu (36) < Kiếm sắt (48) < Kiếm hiệp sĩ (64)
    private static final int REACH_BASIC = 36;
    private static final int REACH_IRON = 48;
    private static final int REACH_KNIGHT = 64;
    private static final double INTERACT_RANGE = GamePanel.TILE_SIZE * 1.3;

    private static final int DASH_FRAMES = 10;
    private static final int DASH_COOLDOWN = 50;
    private static final double DASH_SPEED = 3.0; // Gấp 3 tốc độ thường
    private static final int TRAIL_LIFE = 12;

    private final World world;
    private final KeyHandler keys;
    private final Inventory inventory = new Inventory(20);
    private final PlayerAnimator animator = new PlayerAnimator();

    private int gold = 0;
    private int attackBonus = 0;
    private int swordTier = 0; // 0: Kiếm ban đầu (ATK 10), 1: Kiếm sắt (ATK 15), 2: Kiếm hiệp sĩ (ATK 40)
    private boolean moving = false;
    private boolean actuallyMoved = false;
    private int diagonalGrace = 0; // Giữ hướng nhìn mượt khi vừa nhả 2 phím đi chéo lệch nhau 1-3 frame
    private int attackTimer = 0;
    private int attackCooldown = 0;
    private int invincibleTimer = 0;
    private final Set<Monster> hitThisSwing = new HashSet<>();

    private int dashTimer = 0;
    private int dashCooldown = 0;
    private double dashDX, dashDY;
    private double lastMoveX = 0, lastMoveY = 1; // Hướng đi gần nhất (đã chuẩn hóa), để biết lướt về đâu
    private final Deque<double[]> trail = new ArrayDeque<>(); // {x, y, thời gian sống còn lại, mã hướng nhìn}

    public Player(World world, KeyHandler keys) {
        super(0, 0, GamePanel.TILE_SIZE, GamePanel.TILE_SIZE, 100, 4);
        this.world = world;
        this.keys = keys;
    }

    @Override
    public void update() {
        updateCommonTimers(world.getCollisionChecker()); // Luôn gọi đầu tiên (hiệu ứng trúng đòn, đẩy lùi)
        if (!alive) {
            moving = false;
            actuallyMoved = false;
            return;
        }
        if (invincibleTimer > 0) invincibleTimer--;
        if (attackCooldown > 0) attackCooldown--;
        if (dashCooldown > 0) dashCooldown--;
        updateTrail();

        if (dashTimer > 0) {
            dashTimer--;
            double prevX = x, prevY = y;
            moveWithCollision(dashDX, dashDY, world.getCollisionChecker());
            actuallyMoved = Math.hypot(x - prevX, y - prevY) > 0.05;
            trail.addLast(new double[]{x, y, TRAIL_LIFE, direction.ordinal()});
        } else if (attackTimer > 0) {
            attackTimer--;
            actuallyMoved = false;
            applyAttackHits(); // Đang chém thì đứng yên, chỉ kiểm tra trúng quái
        } else {
            handleMovement();
            if (keys.dashPressed && dashCooldown == 0 && moving) {
                startDash();
            } else if (keys.attackPressed && attackCooldown == 0) {
                attack();
            }
        }
        handleInteraction();
        pickUpItems();
        animator.update(actuallyMoved);
    }

    /** Bấm E: tương tác với rương / NPC gần nhất */
    private void handleInteraction() {
        if (keys.consumePress(KeyEvent.VK_E)) {
            IInteractable target = world.findNearestInteractable(this, INTERACT_RANGE);
            if (target != null) {
                target.onInteract(this);
            }
        }
    }

    /** Chạm vào vật phẩm là nhặt. Duyệt trên bản sao vì danh sách có thể thay đổi trong lúc nhặt */
    private void pickUpItems() {
        CollisionChecker cc = world.getCollisionChecker();
        for (Item item : new ArrayList<>(world.getItems())) {
            if (item.canInteract() && cc.intersects(this, item)) {
                item.onInteract(this);
            }
        }
    }

    /** Đọc phím WASD, tính hướng đi rồi di chuyển có kiểm tra va chạm */
    private void handleMovement() {
        double dx = 0;
        double dy = 0;
        if (keys.upPressed) dy -= 1;
        if (keys.downPressed) dy += 1;
        if (keys.leftPressed) dx -= 1;
        if (keys.rightPressed) dx += 1;

        moving = dx != 0 || dy != 0;
        if (!moving) {
            actuallyMoved = false;
            diagonalGrace = 0;
            return;
        }
        // Hướng nhìn 4 phía: đi chéo ưu tiên hướng ngang, có đệm 3 frame khi vừa buông phím chéo
        if (dx != 0 && dy != 0) {
            direction = dx < 0 ? Direction.LEFT : Direction.RIGHT;
            diagonalGrace = 3;
        } else if (dx != 0) {
            direction = dx < 0 ? Direction.LEFT : Direction.RIGHT;
            diagonalGrace = 0;
        } else {
            if (diagonalGrace > 0) {
                diagonalGrace--;
            } else {
                direction = dy < 0 ? Direction.UP : Direction.DOWN;
            }
        }

        // Đi chéo: (1, 1) dài 1.41 nên phải chia cho độ dài, không thì đi chéo nhanh hơn đi thẳng
        double length = Math.hypot(dx, dy);
        lastMoveX = dx / length;
        lastMoveY = dy / length;
        double prevX = x, prevY = y;
        moveWithCollision(lastMoveX * speed, lastMoveY * speed, world.getCollisionChecker());
        actuallyMoved = Math.hypot(x - prevX, y - prevY) > 0.05;
    }

    /** Bắt đầu lướt theo hướng đang đi (đi chéo thì lướt chéo) */
    private void startDash() {
        dashTimer = DASH_FRAMES;
        Sound.play("dash");
        dashCooldown = DASH_COOLDOWN;
        dashDX = lastMoveX * speed * DASH_SPEED;
        dashDY = lastMoveY * speed * DASH_SPEED;
    }

        /** Giảm thời gian sống của các bóng mờ, bóng nào hết thời gian thì bỏ khỏi hàng đợi */
    private void updateTrail() {
        for (double[] t : trail) {
            t[2]--;
        }
        while (!trail.isEmpty() && trail.peekFirst()[2] <= 0) {
            trail.pollFirst();
        }
    }

    /** Bắt đầu 1 nhát chém */
    @Override
    public void attack() {
        attackTimer = ATTACK_DURATION;
        Sound.play("attack");
        attackCooldown = ATTACK_COOLDOWN;
        hitThisSwing.clear();
        moving = false;
    }

    /** Quái nào nằm trong vùng chém và chưa trúng nhát này thì mất máu + bị đẩy lùi */
    private void applyAttackHits() {
        Rectangle box = getAttackBox();
        CollisionChecker cc = world.getCollisionChecker();
        for (Monster m : world.getMonsters()) {
            if (m.isDead() || hitThisSwing.contains(m)) {
                continue;
            }
            if (cc.intersects(box, m)) {
                m.takeDamage(getAttackPower());
                m.applyKnockback(this, 7);
                hitThisSwing.add(m);
            }
        }
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        // Nhấp nháy khi bất tử: cứ 4 frame ẩn, 4 frame hiện
        if (alive && invincibleTimer > 0 && (invincibleTimer / 4) % 2 == 0) {
            return;
        }
        // Bóng mờ vẽ TRƯỚC nhân vật để nằm phía dưới, giữ đúng hướng và tư thế lướt tại thời điểm đó
        Direction[] dirs = Direction.values();
        Composite saved = g2.getComposite();
        for (double[] t : trail) {
            float alpha = (float) (0.40 * t[2] / TRAIL_LIFE);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            Direction trailDir = (t.length > 3 && t[3] >= 0 && t[3] < dirs.length) ? dirs[(int) t[3]] : direction;
            animator.draw(g2, (int) Math.round(t[0]) - camera.getX(), (int) Math.round(t[1]) - camera.getY(),
                    width, trailDir, false, -1, false, swordTier, true);
        }
        g2.setComposite(saved);

        double attackProgress = isAttacking() ? 1.0 - (double) attackTimer / ATTACK_DURATION : -1;
        animator.draw(g2, screenX(camera), screenY(camera), width, direction, isHurt(), attackProgress,
                !alive, swordTier, isDashing());
    }

    /**
     * Hitbox nhỏ hơn hình vẽ: chỉ lấy phần thân dưới (24 x 26 px).
     * Nhờ vậy đầu nhân vật "chồng" lên tường phía trên một chút, nhìn tự nhiên hơn,
     * và dễ đi lọt qua lối đi rộng đúng 1 ô.
     */
    @Override
    public Rectangle getBounds() {
        return new Rectangle((int) Math.round(x) + 12, (int) Math.round(y) + 20, width - 24, height - 22);
    }

    /** Tầm vươn của nhát chém hiện tại theo cấp kiếm đang cầm */
    public int getAttackReach() {
        return switch (swordTier) {
            case 1 -> REACH_IRON;
            case 2 -> REACH_KNIGHT;
            default -> REACH_BASIC;
        };
    }

    /**
     * Vùng chém: hình chữ nhật nằm trước mặt theo hướng đang nhìn.
     * Cả chiều vươn xa (reach) và bề rộng cung chém đều tăng dần: Kiếm thường < Kiếm sắt < Kiếm hiệp sĩ.
     */
    public Rectangle getAttackBox() {
        if (!isAttacking()) {
            return new Rectangle();
        }
        Rectangle b = getBounds();
        int cx = b.x + b.width / 2;
        int cy = b.y + b.height / 2;
        int r = getAttackReach();
        int halfW = switch (swordTier) {
            case 1 -> 26;
            case 2 -> 32;
            default -> 22;
        };
        int span = halfW * 2;
        return switch (direction) {
            case UP -> new Rectangle(cx - halfW, b.y - r, span, r + 4);
            case DOWN -> new Rectangle(cx - halfW, b.y + b.height - 4, span, r + 4);
            case LEFT -> new Rectangle(b.x - r, cy - halfW, r + 4, span);
            case RIGHT -> new Rectangle(b.x + b.width - 4, cy - halfW, r + 4, span);
        };
    }

    @Override
    public void takeDamage(int amount) {
        if (invincibleTimer > 0 || dashTimer > 0 || !alive) {
            return; // Đang bất tử hoặc đang lướt -> né được đòn
        }
        super.takeDamage(amount); // Dùng lại logic trừ máu của Entity
        invincibleTimer = INVINCIBLE_FRAMES;
        world.getCamera().shake(12, 5);
        Sound.play("hurt");
    }

    public boolean isAttacking() {
        return attackTimer > 0;
    }

    public boolean isInvincible() {
        return invincibleTimer > 0;
    }

    public boolean isDashing() {
        return dashTimer > 0;
    }

    /** 0.0 = vừa lướt xong, 1.0 = đã sẵn sàng lướt tiếp */
    public double getDashReadiness() {
        return 1.0 - (double) dashCooldown / DASH_COOLDOWN;
    }

    public int getAttackPower() {
        return BASE_DAMAGE + attackBonus;
    }

    public int getSwordTier() {
        return swordTier;
    }

    /** Trang bị trực tiếp một cấp kiếm: 0 = Kiếm thường (ATK 10), 1 = Kiếm sắt (ATK 15), 2 = Kiếm hiệp sĩ (ATK 40) */
    public void equipSwordTier(int tier) {
        this.swordTier = Math.max(0, Math.min(2, tier));
        this.attackBonus = switch (this.swordTier) {
            case 1 -> 5;
            case 2 -> 30;
            default -> 0;
        };
    }

    /** Tự động nâng lên thanh kiếm mạnh hơn khi nhặt từ rương */
    public void upgradeSwordTier(int tier) {
        if (tier > this.swordTier) {
            equipSwordTier(tier);
        }
    }

    public void addAttackBonus(int amount) {
        attackBonus += amount;
        if (attackBonus >= 30) {
            swordTier = 2;
        } else if (attackBonus >= 5) {
            swordTier = Math.max(swordTier, 1);
        }
    }

    public void addGold(int amount) {
        gold += amount;
    }

    public int getGold() {
        return gold;
    }

    public Inventory getInventory() {
        return inventory;
    }

    public World getWorld() {
        return world;
    }

    public KeyHandler getKeys() {
        return keys;
    }
}