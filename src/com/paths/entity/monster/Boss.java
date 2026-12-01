package com.paths.entity.monster;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.paths.core.GamePanel;
import com.paths.core.Sound;
import com.paths.core.World;
import com.paths.entity.GameObject;
import com.paths.entity.monster.ai.ChaseBehavior;
import com.paths.entity.object.ItemType;
import com.paths.entity.object.LootTable;
import com.paths.entity.player.Player;
import com.paths.world.Camera;

/** Dev 4. Boss "Chúa tể Bóng tối" ở cuối hầm ngục: 400 máu, to 2x2 ô, có chiêu thức riêng. */
public class Boss extends Monster {

    private static final LootTable LOOT = new LootTable()
            .add(ItemType.GEM, 1).add(ItemType.GEM, 1).add(ItemType.GOLD, 1).add(ItemType.POTION, 1);

    private static final Color ROBE = new Color(74, 44, 110);
    private static final Color ROBE_DARK = new Color(46, 26, 72);
    private static final Color CROWN = new Color(232, 186, 64);
    private static final Color FACE = new Color(26, 18, 34);
    private static final Color EYE = new Color(255, 70, 70);

    private static final int SKILL_INTERVAL = 150;
    private static final int WINDUP_FRAMES = 40;
    private static final int CHARGE_FRAMES = 24;
    private static final double CHARGE_SPEED = 8;
    private static final int FIREBALL_COUNT = 12;
    private static final int FIREBALL_DAMAGE = 12;

    private enum Skill { NONE, WINDUP, CHARGING }

    private int phase = 1;
    private Skill skill = Skill.NONE;
    private int skillTimer = SKILL_INTERVAL;
    private int skillFrame = 0;
    private int skillCount = 0;
    private double chargeDX, chargeDY;
    private final List<Fireball> fireballs = new ArrayList<>();

    /** Quả cầu lửa: bay thẳng, chạm Player thì gây sát thương, chạm tường hoặc hết giờ thì biến mất */
    private static class Fireball {
        double x, y, vx, vy;
        int life = 150;

        Fireball(double x, double y, double vx, double vy) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
        }
    }

    public Boss(World world, double x, double y) {
        super(world, x, y, GamePanel.TILE_SIZE * 2, GamePanel.TILE_SIZE * 2, 400, 2, 20);
        detectionRange = GamePanel.TILE_SIZE * 5;
        loseRange = GamePanel.TILE_SIZE * 12;
    }

    @Override
    protected LootTable getLootTable() {
        return LOOT;
    }

    @Override
    public String getKind() {
        return "BOSS";
    }

    @Override
    public void update() {
        if (alive && skill != Skill.NONE) {
            // Đang tung chiêu: tự xử lý, không chạy AI rượt đuổi của Monster
            animCounter++;
            updateCommonTimers(world.getCollisionChecker());
            if (attackCooldown > 0) attackCooldown--;
            updateSkill();
            touchPlayer();
        } else {
            super.update(); // AI tuần tra / rượt đuổi + cắn khi chạm, viết sẵn ở Monster
            if (alive && isEngaged() && --skillTimer <= 0) {
                startNextSkill();
            }
        }
        updateFireballs();
    }

    private void touchPlayer() {
        Player p = world.getPlayer();
        if (!p.isDead() && world.getCollisionChecker().intersects(this, p)) {
            attack();
        }
    }

    /** Pha 1 chỉ lao tới. Pha 2 xen kẽ: lần chẵn bắn cầu lửa, lần lẻ lao tới */
    private void startNextSkill() {
        skillCount++;
        skillTimer = phase == 2 ? SKILL_INTERVAL * 2 / 3 : SKILL_INTERVAL;
        if (phase == 2 && skillCount % 2 == 0) {
            shootFireRing();
        } else {
            skill = Skill.WINDUP;
            skillFrame = 0;
        }
    }

    private void updateSkill() {
        skillFrame++;
        if (skill == Skill.WINDUP && skillFrame >= WINDUP_FRAMES) {
            // Chốt hướng lao về chỗ Player đang đứng ngay lúc này
            Player p = world.getPlayer();
            double dx = p.getCenterX() - getCenterX();
            double dy = p.getCenterY() - getCenterY();
            double len = Math.max(1, Math.hypot(dx, dy));
            chargeDX = dx / len * CHARGE_SPEED;
            chargeDY = dy / len * CHARGE_SPEED;
            skill = Skill.CHARGING;
            skillFrame = 0;
        } else if (skill == Skill.CHARGING) {
            double oldX = x;
            double oldY = y;
            moveWithCollision(chargeDX, chargeDY, world.getCollisionChecker());
            boolean hitWall = Math.abs(x - oldX) + Math.abs(y - oldY) < CHARGE_SPEED * 0.5;
            if (hitWall) {
                world.getCamera().shake(18, 7);
            }
            if (hitWall || skillFrame >= CHARGE_FRAMES) {
                skill = Skill.NONE;
            }
        }
    }

    private void shootFireRing() {
        double speedBall = 3.2;
        for (int i = 0; i < FIREBALL_COUNT; i++) {
            double angle = i * 2 * Math.PI / FIREBALL_COUNT + animCounter * 0.1;
            fireballs.add(new Fireball(getCenterX(), getCenterY(),
                    Math.cos(angle) * speedBall, Math.sin(angle) * speedBall));
        }
        world.getCamera().shake(10, 4);
    }

    private void updateFireballs() {
        Player p = world.getPlayer();
        Iterator<Fireball> it = fireballs.iterator();
        while (it.hasNext()) {
            Fireball f = it.next();
            f.x += f.vx;
            f.y += f.vy;
            f.life--;
            int col = (int) (f.x / GamePanel.TILE_SIZE);
            int row = (int) (f.y / GamePanel.TILE_SIZE);
            boolean hitPlayer = !p.isDead() && p.getBounds().contains(f.x, f.y);
            if (hitPlayer) {
                p.takeDamage(FIREBALL_DAMAGE);
            }
            if (hitPlayer || f.life <= 0 || world.getTileManager().isTileBlocking(col, row)) {
                it.remove();
            }
        }
    }
    /** Máu xuống dưới 50% lần đầu tiên -> sang pha 2 */
    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        if (alive && phase == 1 && currentHp <= maxHp / 2) {
            phase = 2;
            speed = 3;
            skillTimer = 30;
            world.getCamera().shake(25, 6);
            world.getUIManager().showMessage(getDisplayName() + " nổi giận!");
            Sound.play("boss");
        }
    }
    @Override
    protected void onDeath() {
        fireballs.clear();
        skill = Skill.NONE;
        super.onDeath(); // Báo World + rơi đồ (viết ở Monster)
        world.getCamera().shake(40, 8);
    }

    @Override
    public void draw(Graphics2D g2, Camera camera) {
        super.draw(g2, camera); // Bóng + thân + thanh máu nhỏ (Monster)
        int sx = screenX(camera);
        int sy = screenY(camera);

        if (alive && skill == Skill.WINDUP) { // Vòng cảnh báo co dần vào
            int r = (int) (width * (1.2 - 0.5 * skillFrame / (double) WINDUP_FRAMES));
            g2.setColor(new Color(255, 60, 60, 170));
            g2.drawOval(sx + width / 2 - r, sy + height / 2 - r, r * 2, r * 2);
            g2.drawOval(sx + width / 2 - r + 2, sy + height / 2 - r + 2, r * 2 - 4, r * 2 - 4);
        }
        for (Fireball f : fireballs) {
            int fx = (int) f.x - camera.getX();
            int fy = (int) f.y - camera.getY();
            g2.setColor(new Color(255, 120, 40, 90));
            g2.fillOval(fx - 11, fy - 11, 22, 22);
            g2.setColor(new Color(255, 190, 80));
            g2.fillOval(fx - 6, fy - 6, 12, 12);
            g2.setColor(Color.WHITE);
            g2.fillOval(fx - 2, fy - 2, 4, 4);
        }
    }

    @Override
    protected void drawBody(Graphics2D g2, int sx, int sy) {
        int pulse = (int) (40 + 30 * Math.sin(animCounter * (phase == 2 ? 0.2 : 0.08)));
        g2.setColor(phase == 2 ? new Color(255, 60, 60, pulse) : new Color(150, 80, 220, pulse));
        g2.fillOval(sx - 6, sy - 6, width + 12, height + 12);

        int sway = (int) Math.round(Math.sin(animCounter * 0.06));
        fill(g2, sx, sy, ROBE_DARK, 3 + sway, 13, 10, 2);
        fill(g2, sx, sy, ROBE, 3, 6, 10, 8);
        fill(g2, sx, sy, ROBE_DARK, 7, 6, 2, 8);
        fill(g2, sx, sy, ROBE, 1, 7, 2, 5);
        fill(g2, sx, sy, ROBE, 13, 7, 2, 5);

        fill(g2, sx, sy, ROBE_DARK, 5, 1, 6, 6);
        fill(g2, sx, sy, FACE, 6, 3, 4, 3);
        Color eye = phase == 2 ? new Color(255, 230, 120) : EYE;
        fill(g2, sx, sy, eye, 6, 4, 1, 1);
        fill(g2, sx, sy, eye, 9, 4, 1, 1);

        fill(g2, sx, sy, CROWN, 5, 0, 6, 1);
        fill(g2, sx, sy, CROWN, 5, -1, 1, 1);
        fill(g2, sx, sy, CROWN, 7, -1, 2, 1);
        fill(g2, sx, sy, CROWN, 10, -1, 1, 1);
    }

    @Override
    public void applyKnockback(GameObject source, double force) {
        if (skill == Skill.CHARGING) {
            return; // Đang lao thì không thể bị đẩy lùi
        }
        super.applyKnockback(source, force * 0.25);
    }

    public boolean isEngaged() {
        return alive && (aiState instanceof ChaseBehavior || skill != Skill.NONE);
    }

    public String getDisplayName() {
        return "Chúa tể Bóng tối";
    }

    public int getPhase() {
        return phase;
    }
}