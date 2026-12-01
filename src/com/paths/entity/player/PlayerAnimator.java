package com.paths.entity.player;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import com.paths.core.Sprites;
import com.paths.entity.Direction;

/**
 * Dev 2. Vẽ nhân vật và hoạt ảnh. Ưu tiên ảnh trong res/ (player/knight.png, items/sword_*.png);
 * thiếu file thì tự vẽ bằng hình khối trên lưới 16x16 như cũ.
 */
public class PlayerAnimator {

    private static final int FRAME_DURATION = 8;
    private static final int IDLE_FRAME_DURATION = 14;
    private static final int DEATH_FRAME_DURATION = 12;

    /**
     * Sprite sheet hiệp sĩ 4 cột x 10 hàng (64x160), mỗi khung 16x16:
     * 0: IDLE_SIDE, 1: RUN_SIDE, 2: IDLE_DOWN, 3: RUN_DOWN, 4: IDLE_UP, 5: RUN_UP,
     * 6: ATK_SIDE,  7: ATK_DOWN (0..1) & ATK_UP (2..3), 8: DASH (0..2) & HURT (3), 9: DEATH.
     * Vẫn tương thích ngược nếu file chỉ có 5 hàng (64x80).
     */
    private static final String SHEET = "/player/knight.png";
    private static final int ROW_IDLE_SIDE = 0, ROW_RUN_SIDE = 1;
    private static final int ROW_IDLE_DOWN = 2, ROW_RUN_DOWN = 3;
    private static final int ROW_IDLE_UP = 4, ROW_RUN_UP = 5;
    private static final int ROW_ATK_SIDE = 6, ROW_ATK_VERTICAL = 7;
    private static final int ROW_DASH_HURT = 8, ROW_DEATH_FULL = 9;
    // Hằng số cho bản 5 hàng cũ (nếu có)
    private static final int LEGACY_IDLE = 0, LEGACY_RUN = 1, LEGACY_ATK = 2, LEGACY_HURT = 3, LEGACY_DEATH = 4;

    private static final String SWORD_BASIC = "/items/sword_basic.png";   // Cấp 0: Kiếm ban đầu
    private static final String SWORD_IRON = "/items/sword_iron.png";     // Cấp 1: Kiếm sắt (rương vàng)
    private static final String SWORD_KNIGHT = "/items/sword_knight.png"; // Cấp 2: Kiếm hiệp sĩ (rương 3 Map 02)
    /** Ảnh kiếm vẽ mũi chỉ lên-trái (-135 độ), chuôi ở góc dưới-phải */
    private static final double SWORD_IMAGE_ANGLE = -3 * Math.PI / 4;
    private static final Map<BufferedImage, double[]> SWORD_GRIPS = new HashMap<>();

    // Ảnh sưu tầm (tùy chọn): res/player/player.png là lưới SHEET_COLS x SHEET_ROWS khung hình.
    // Sửa các số dưới đây cho khớp với ảnh bạn tải về.
    private static final String SHEET_PATH = "/player/player.png";
    private static final int SHEET_COLS = 4;
    private static final int SHEET_ROWS = 4;
    private static final int ROW_DOWN = 0;
    private static final int ROW_LEFT = 1;
    private static final int ROW_RIGHT = 2;
    private static final int ROW_UP = 3;
    private static final int IDLE_COL = 0; // Cột của khung đứng yên

    private final BufferedImage[][] sheet = Sprites.grid(SHEET_PATH, SHEET_COLS, SHEET_ROWS);
    private boolean moving = false;

    private static final Color SKIN = new Color(242, 199, 154);
    private static final Color HAIR = new Color(92, 58, 30);
    private static final Color TUNIC = new Color(58, 143, 92);
    private static final Color TUNIC_DARK = new Color(38, 101, 64);
    private static final Color BELT = new Color(110, 72, 40);
    private static final Color PANTS = new Color(64, 56, 82);
    private static final Color EYE = new Color(30, 30, 40);
    private static final Color SHADOW = new Color(0, 0, 0, 70);
    private static final Color HURT = new Color(230, 60, 60);
    private static final Color BLADE = new Color(222, 230, 240);
    private static final Color HILT = new Color(150, 100, 50);
    private static final Color BLADE_UPGRADED = new Color(120, 220, 255);
    private static final Color HILT_UPGRADED = new Color(232, 186, 64);

    private int counter = 0;
    private int walkFrame = 0;
    private int idleCounter = 0;
    private int idleFrame = 0;
    private int deathTicks = 0;
    private Direction facing = Direction.RIGHT; // Sprite chỉ có trái/phải: đi lên/xuống thì giữ hướng cũ

    private Graphics2D g2;
    private int ox, oy;
    private double unit;
    private boolean hurt;
    private boolean upgraded;
    private int swordTier = 0;

    public void update(boolean moving) {
        this.moving = moving;
        if (!moving && ++idleCounter >= IDLE_FRAME_DURATION) {
            idleCounter = 0;
            idleFrame = (idleFrame + 1) % 4;
        }
        if (moving) {
            counter++;
            if (counter >= FRAME_DURATION) {
                counter = 0;
                walkFrame = (walkFrame + 1) % 4;
            }
        } else {
            counter = 0;
            walkFrame = 0;
        }
    }

    /**
     * @param attackProgress -1 nếu không chém, 0.0 -> 1.0 nếu đang chém
     * @param dead           true thì vẽ nằm gục
     * @param upgradedSword  true thì vẽ kiếm xịn (đã nhặt Kiếm sắt)
     */
    public void draw(Graphics2D g2, int sx, int sy, int size, Direction dir,
                     boolean hurt, double attackProgress, boolean dead, boolean upgradedSword) {
        draw(g2, sx, sy, size, dir, hurt, attackProgress, dead, upgradedSword ? 1 : 0, false);
    }

    public void draw(Graphics2D g2, int sx, int sy, int size, Direction dir,
                     boolean hurt, double attackProgress, boolean dead, boolean upgradedSword, boolean dashing) {
        draw(g2, sx, sy, size, dir, hurt, attackProgress, dead, upgradedSword ? 1 : 0, dashing);
    }

    /**
     * Vẽ nhân vật với đầy đủ trạng thái (kể cả cấp kiếm 0..2 và tư thế Lướt).
     */
    public void draw(Graphics2D g2, int sx, int sy, int size, Direction dir,
                     boolean hurt, double attackProgress, boolean dead, int swordTier, boolean dashing) {
        this.g2 = g2;
        this.ox = sx;
        this.oy = sy;
        this.unit = size / 16.0;
        this.hurt = hurt || dead;
        this.swordTier = Math.max(0, Math.min(2, swordTier));
        this.upgraded = this.swordTier > 0;
        if (dir == Direction.LEFT || dir == Direction.RIGHT) {
            facing = dir;
        }
        deathTicks = dead ? deathTicks + 1 : 0;

        BufferedImage rawSheet = Sprites.image(SHEET);
        if (rawSheet != null) {
            int rows = Math.max(1, rawSheet.getHeight() / 16);
            BufferedImage[][] frames = Sprites.grid(SHEET, 4, rows);
            if (frames != null) {
                drawFromSheet(frames, rows, sx, sy, size, dir, hurt, attackProgress, dead, dashing);
                return;
            }
        }

        if (dead) {
            AffineTransform saved = g2.getTransform();
            g2.rotate(Math.PI / 2, sx + size / 2.0, sy + size / 2.0);
            drawBody(Direction.DOWN, 0, 0);
            g2.setTransform(saved);
            return;
        }

        boolean attacking = attackProgress >= 0;
        // Chém lên trên thì kiếm nằm SAU người -> vẽ kiếm trước rồi vẽ người đè lên
        if (attacking && dir == Direction.UP) {
            drawSword(sx, sy, size, dir, attackProgress);
        }
        int step = attacking ? 0 : switch (walkFrame) {
            case 1 -> 1;
            case 3 -> -1;
            default -> 0;
        };
        int bob = !attacking && walkFrame % 2 == 1 ? 1 : 0;
        drawBody(dir, step, bob);
        if (attacking && dir != Direction.UP) {
            drawSword(sx, sy, size, dir, attackProgress);
        }
    }

    /** Vẽ nhân vật bằng sprite sheet (hỗ trợ đủ 4 hướng + Lướt + Chém + Bị thương + Chết) */
    private void drawFromSheet(BufferedImage[][] frames, int totalRows, int sx, int sy, int size, Direction dir,
                               boolean hurt, double attackProgress, boolean dead, boolean dashing) {
        boolean fullDirectional = totalRows >= 10;

        if (!dead || deathTicks < DEATH_FRAME_DURATION * 2) {
            g2.setColor(SHADOW);
            g2.fillOval(sx + (int) (3 * unit), sy + (int) (13.2 * unit), (int) (10 * unit), (int) (3 * unit));
        }

        if (dead) {
            int deathRow = fullDirectional ? ROW_DEATH_FULL : LEGACY_DEATH;
            boolean flip = facing == Direction.LEFT;
            BufferedImage f = frames[deathRow][Math.min(3, deathTicks / DEATH_FRAME_DURATION)];
            Sprites.draw(g2, f, sx, sy, size, size, flip);
            return;
        }

        boolean attacking = attackProgress >= 0;
        if (attacking && dir == Direction.UP) {
            drawSword(sx, sy, size, dir, attackProgress);
        }

        BufferedImage f;
        boolean flip;
        if (!fullDirectional) {
            flip = facing == Direction.LEFT;
            if (attacking) {
                f = frames[LEGACY_ATK][Math.min(3, (int) (attackProgress * 4))];
            } else if (hurt) {
                f = frames[LEGACY_HURT][0];
            } else if (moving) {
                f = frames[LEGACY_RUN][walkFrame];
            } else {
                f = frames[LEGACY_IDLE][idleFrame];
            }
        } else {
            flip = (dir == Direction.LEFT) || (hurt && facing == Direction.LEFT);
            if (attacking) {
                int step = Math.min(3, (int) (attackProgress * 4));
                if (dir == Direction.DOWN) {
                    f = frames[ROW_ATK_VERTICAL][step >= 1 && step <= 2 ? 1 : 0];
                    flip = false;
                } else if (dir == Direction.UP) {
                    f = frames[ROW_ATK_VERTICAL][step >= 1 && step <= 2 ? 3 : 2];
                    flip = false;
                } else {
                    f = frames[ROW_ATK_SIDE][step];
                }
            } else if (dashing) {
                if (dir == Direction.DOWN) {
                    f = frames[ROW_DASH_HURT][1];
                    flip = false;
                } else if (dir == Direction.UP) {
                    f = frames[ROW_DASH_HURT][2];
                    flip = false;
                } else {
                    f = frames[ROW_DASH_HURT][0];
                }
            } else if (hurt) {
                f = frames[ROW_DASH_HURT][3];
            } else if (moving) {
                f = switch (dir) {
                    case DOWN -> frames[ROW_RUN_DOWN][walkFrame];
                    case UP -> frames[ROW_RUN_UP][walkFrame];
                    case LEFT, RIGHT -> frames[ROW_RUN_SIDE][walkFrame];
                };
            } else {
                f = switch (dir) {
                    case DOWN -> frames[ROW_IDLE_DOWN][idleFrame];
                    case UP -> frames[ROW_IDLE_UP][idleFrame];
                    case LEFT, RIGHT -> frames[ROW_IDLE_SIDE][idleFrame];
                };
            }
        }

        Sprites.draw(g2, f, sx, sy, size, size, flip);
        if (hurt) {
            g2.setColor(new Color(255, 70, 70, 85));
            g2.fillOval(sx + (int) (3 * unit), sy + (int) (2 * unit), (int) (10 * unit), (int) (13 * unit));
        }
        if (attacking && dir != Direction.UP) {
            drawSword(sx, sy, size, dir, attackProgress);
        }
    }

    private void drawBody(Direction dir, int step, int bob) {
        if (sheet != null) {
            drawSprite(dir);
            return;
        }
        g2.setColor(SHADOW);
        g2.fillOval(ox + (int) (3 * unit), oy + (int) (13.5 * unit), (int) (10 * unit), (int) (3 * unit));

        fill(PANTS, 5, 12 + Math.max(0, step), 2, 3 - Math.max(0, step));
        fill(PANTS, 9, 12 + Math.max(0, -step), 2, 3 - Math.max(0, -step));

        fill(TUNIC, 4, 7 + bob, 8, 5);
        fill(TUNIC_DARK, 4, 11 + bob, 8, 1);
        fill(BELT, 4, 10 + bob, 8, 1);

        if (dir == Direction.LEFT || dir == Direction.RIGHT) {
            int handX = dir == Direction.LEFT ? 6 : 8;
            fill(SKIN, handX + step, 8 + bob, 2, 3);
        } else {
            fill(SKIN, 3, 8 + bob + Math.max(0, -step), 1, 3);
            fill(SKIN, 12, 8 + bob + Math.max(0, step), 1, 3);
        }
        drawHead(dir, bob);
    }

    /** Vẽ 1 khung hình từ ảnh sưu tầm: hàng theo hướng nhìn, cột theo khung đi bộ */
    private void drawSprite(Direction dir) {
        int row = switch (dir) {
            case DOWN -> ROW_DOWN;
            case LEFT -> ROW_LEFT;
            case RIGHT -> ROW_RIGHT;
            case UP -> ROW_UP;
        };
        int col = moving ? walkFrame % SHEET_COLS : IDLE_COL;
        int size = (int) Math.round(unit * 16);
        g2.setColor(SHADOW);
        g2.fillOval(ox + (int) (3 * unit), oy + (int) (13.5 * unit), (int) (10 * unit), (int) (3 * unit));
        g2.drawImage(sheet[row][col], ox, oy, size, size, null);
    }

    private void drawHead(Direction dir, int bob) {
        fill(SKIN, 4, 1 + bob, 8, 6);
        switch (dir) {
            case DOWN -> {
                fill(HAIR, 4, 1 + bob, 8, 2);
                fill(HAIR, 4, 3 + bob, 1, 2);
                fill(HAIR, 11, 3 + bob, 1, 2);
                fill(EYE, 6, 4 + bob, 1, 1);
                fill(EYE, 9, 4 + bob, 1, 1);
            }
            case UP -> fill(HAIR, 4, 1 + bob, 8, 6);
            case LEFT -> {
                fill(HAIR, 4, 1 + bob, 8, 2);
                fill(HAIR, 8, 3 + bob, 4, 3);
                fill(EYE, 5, 4 + bob, 1, 1);
            }
            case RIGHT -> {
                fill(HAIR, 4, 1 + bob, 8, 2);
                fill(HAIR, 4, 3 + bob, 4, 3);
                fill(EYE, 10, 4 + bob, 1, 1);
            }
        }
    }

    /** Vẽ lưỡi kiếm quét cung trước mặt, độ dài thanh kiếm và vệt chém tăng dần theo 3 cấp kiếm */
    private void drawSword(int sx, int sy, int size, Direction dir, double progress) {
        double base = switch (dir) {
            case RIGHT -> 0;
            case DOWN -> Math.PI / 2;
            case LEFT -> Math.PI;
            case UP -> -Math.PI / 2;
        };
        double sweep = Math.toRadians(swordTier == 2 ? 155 : (swordTier == 1 ? 146 : 136));
        double angle = base - sweep / 2 + sweep * progress;

        double cx = sx + size / 2.0;
        double cy = sy + size * 0.62;
        double length = switch (swordTier) {
            case 1 -> size * 0.92;
            case 2 -> size * 1.18;
            default -> size * 0.72;
        };

        // Vệt chém mờ dần theo thời gian, đổi sắc ánh kim theo cấp kiếm
        int alpha = Math.max(0, (int) (125 * (1 - progress)));
        Color arcColor = switch (swordTier) {
            case 1 -> new Color(150, 225, 255, alpha);
            case 2 -> new Color(255, 232, 130, alpha);
            default -> new Color(240, 245, 255, alpha);
        };
        g2.setColor(arcColor);
        double startDeg = -Math.toDegrees(base - sweep / 2);
        double extentDeg = -Math.toDegrees(sweep * progress);
        g2.fill(new Arc2D.Double(cx - length, cy - length, length * 2, length * 2, startDeg, extentDeg, Arc2D.PIE));
        if (swordTier == 2 && alpha > 15) {
            g2.setColor(new Color(140, 175, 255, alpha / 2));
            double inner = length * 0.78;
            g2.fill(new Arc2D.Double(cx - inner, cy - inner, inner * 2, inner * 2, startDeg, extentDeg, Arc2D.PIE));
        }

        String swordPath = switch (swordTier) {
            case 1 -> SWORD_IRON;
            case 2 -> SWORD_KNIGHT;
            default -> SWORD_BASIC;
        };
        BufferedImage swordImage = Sprites.image(swordPath);
        if (swordImage != null) {
            // Phóng kích thước thanh kiếm tăng dần để khớp đúng tầm đánh thực tế: Thường < Sắt < Hiệp sĩ
            double spriteScale = switch (swordTier) {
                case 1 -> size / 27.5;
                case 2 -> size / 21.5;
                default -> size / 33.5;
            };
            double[] grip = gripOf(swordImage);
            AffineTransform savedTransform = g2.getTransform();
            g2.translate(cx + Math.cos(angle) * size * 0.1, cy + Math.sin(angle) * size * 0.1);
            g2.rotate(angle - SWORD_IMAGE_ANGLE);
            g2.scale(spriteScale, spriteScale);
            g2.drawImage(swordImage, (int) -grip[0], (int) -grip[1], null);
            g2.setTransform(savedTransform);
            return;
        }

        Stroke saved = g2.getStroke();
        double tipX = cx + Math.cos(angle) * length;
        double tipY = cy + Math.sin(angle) * length;
        double hiltX = cx + Math.cos(angle) * size * 0.2;
        double hiltY = cy + Math.sin(angle) * size * 0.2;
        g2.setStroke(new BasicStroke((float) (unit * 1.6f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(upgraded ? BLADE_UPGRADED : BLADE);
        g2.drawLine((int) hiltX, (int) hiltY, (int) tipX, (int) tipY);
        g2.setColor(upgraded ? HILT_UPGRADED : HILT);
        g2.drawLine((int) cx, (int) cy, (int) hiltX, (int) hiltY);
        g2.setStroke(saved);
    }

    /** Điểm cầm kiếm trong ảnh: lùi 3px từ góc dưới-phải của phần không trong suốt (gần núm chuôi) */
    private static synchronized double[] gripOf(BufferedImage img) {
        return SWORD_GRIPS.computeIfAbsent(img, im -> {
            int maxX = 0, maxY = 0;
            for (int y = 0; y < im.getHeight(); y++) {
                for (int x = 0; x < im.getWidth(); x++) {
                    if ((im.getRGB(x, y) >>> 24) != 0) {
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            return new double[] {maxX - 3, maxY - 3};
        });
    }

    private void fill(Color color, double gx, double gy, double gw, double gh) {
        g2.setColor(hurt ? blend(color, HURT) : color);
        int x0 = ox + (int) Math.round(gx * unit);
        int y0 = oy + (int) Math.round(gy * unit);
        int x1 = ox + (int) Math.round((gx + gw) * unit);
        int y1 = oy + (int) Math.round((gy + gh) * unit);
        g2.fillRect(x0, y0, x1 - x0, y1 - y0);
    }

    private static Color blend(Color a, Color b) {
        return new Color((a.getRed() + b.getRed()) / 2, (a.getGreen() + b.getGreen()) / 2,
                (a.getBlue() + b.getBlue()) / 2, a.getAlpha());
    }
}