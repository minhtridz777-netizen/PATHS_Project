package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

import com.paths.core.GamePanel;

/** Dev 3. Quản lý bản đồ, auto-tiling chuẩn, hệ sinh thái sống (cá, bướm, đom đóm, dấu chân), chu kỳ ngày/đêm và va chạm. */
public class TileManager {

    protected int mapCols = 40;
    protected int mapRows = 30;
    protected int[][] mapTileNum = new int[mapCols][mapRows]; // [cột][hàng] -> loại tile

    private final Map<String, BufferedImage> sprites = new HashMap<>();
    private int animTick = 0;

    // Thời gian trong ngày: 0.0 -> 1.0 (0.25 = trưa, 0.65 = hoàng hôn, 0.85 = đêm)
    private double timeOfDay = 0.28;
    private boolean autoDayNightCycle = true;

    // Hệ sinh thái động: Cá bơi dưới hồ, Bướm/Đom đóm trên cạn, Dấu chân trên cát
    private final List<KoiFish> fishes = new ArrayList<>();
    private final List<Butterfly> butterflies = new ArrayList<>();
    private final List<Footprint> footprints = new ArrayList<>();

    public TileManager() {
        loadAllSprites();
        loadMap("/maps/map01.txt");
        initEcosystem();
    }

    private void loadAllSprites() {
        String[] names = {
                "grass_0", "grass_1", "grass_2",
                "sand_0", "sand_1",
                "tree_0", "tree_1",
                "tree_tall_0_top", "tree_tall_0_bot",
                "flower",
                "wall_tl", "wall_t", "wall_tr",
                "wall_l",  "wall_c", "wall_r",
                "wall_bl", "wall_b", "wall_br",
                "water_tl", "water_t", "water_tr",
                "water_l",  "water_c", "water_r",
                "water_bl", "water_b", "water_br",
                "dirt_tl", "dirt_t", "dirt_tr",
                "dirt_l",  "dirt_c", "dirt_r",
                "dirt_bl", "dirt_b", "dirt_br",
                "floor_tl", "floor_t", "floor_tr",
                "floor_l",  "floor_c", "floor_r",
                "floor_bl", "floor_b", "floor_br"
        };

        for (String name : names) {
            BufferedImage img = loadImageSafe(name);
            if (img != null) {
                sprites.put(name, img);
            }
        }
    }

    private BufferedImage loadImageSafe(String fileName) {
        try {
            InputStream is = getClass().getResourceAsStream("/tiles/" + fileName + ".png");
            if (is != null) {
                return ImageIO.read(is);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private BufferedImage getSprite(String primary, String fallback) {
        BufferedImage img = sprites.get(primary);
        return (img != null) ? img : sprites.get(fallback);
    }

    public void loadMap(String filePath) {
        try {
            InputStream is = getClass().getResourceAsStream(filePath);
            if (is == null) {
                System.err.println("[TileManager] Khong tim thay file map: " + filePath);
                return;
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(is));

            int row = 0;
            while (row < mapRows) {
                String line = br.readLine();
                if (line == null) break;

                String[] numbers = line.trim().split("\\s+");
                for (int col = 0; col < mapCols && col < numbers.length; col++) {
                    mapTileNum[col][row] = Integer.parseInt(numbers[col]);
                }
                row++;
            }
            br.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Khởi tạo đàn cá ở các ô nước và bướm/đom đóm quanh các khóm hoa */
    private void initEcosystem() {
        fishes.clear();
        butterflies.clear();
        int tileSize = GamePanel.TILE_SIZE;

        for (int col = 0; col < mapCols; col++) {
            for (int row = 0; row < mapRows; row++) {
                int type = mapTileNum[col][row];
                // Thả cá ở các ô nước trung tâm (4 phía đều là nước)
                if (type == 2 && getTileType(col - 1, row) == 2 && getTileType(col + 1, row) == 2
                        && getTileType(col, row - 1) == 2 && getTileType(col, row + 1) == 2) {
                    if ((col + row) % 2 == 0) {
                        fishes.add(new KoiFish(col * tileSize + 24, row * tileSize + 24));
                    }
                }
                // Thả bướm ở gần hoa (7)
                if (type == 7 && butterflies.size() < 12) {
                    butterflies.add(new Butterfly(col * tileSize + 24, row * tileSize + 24, (col + row) % 2 == 0));
                }
            }
        }
    }

    /** Ghi nhận dấu chân khi nhân vật bước trên Cát (5) hoặc Cỏ (0) */
    public void addFootprint(double worldX, double worldY) {
        int col = (int) (worldX / GamePanel.TILE_SIZE);
        int row = (int) (worldY / GamePanel.TILE_SIZE);
        int type = getTileType(col, row);
        if (type == 5 || type == 0) {
            if (footprints.isEmpty()) {
                footprints.add(new Footprint(worldX, worldY, type == 5));
            } else {
                Footprint last = footprints.get(footprints.size() - 1);
                if (Math.hypot(worldX - last.x, worldY - last.y) > 14) {
                    footprints.add(new Footprint(worldX, worldY, type == 5));
                }
            }
        }
    }

    /** Tua nhanh thời gian trong ngày (dùng để test hiệu ứng Ngày - Hoàng hôn - Đêm) */
    public void advanceTime(double delta) {
        timeOfDay = (timeOfDay + delta) % 1.0;
    }

    public String getTimePeriodName() {
        if (timeOfDay < 0.20 || timeOfDay >= 0.80) return "Ban đêm (Đom đóm)";
        if (timeOfDay < 0.30) return "Bình minh";
        if (timeOfDay < 0.60) return "Ban ngày";
        return "Hoàng hôn";
    }

    public void update() {
        animTick++;

        if (autoDayNightCycle) {
            // Một vòng ngày đêm trọn vẹn mất ~90 giây ở 60 FPS
            timeOfDay = (timeOfDay + 0.00018) % 1.0;
        }

        // Cập nhật đàn cá bơi dưới nước (chỉ bơi trong các ô mã 2)
        int tileSize = GamePanel.TILE_SIZE;
        for (KoiFish fish : fishes) {
            fish.update(this, tileSize);
        }

        // Cập nhật bướm / đom đóm bay lượn
        for (Butterfly b : butterflies) {
            b.update(getMapWidthPx(), getMapHeightPx());
        }

        // Làm mờ dần dấu chân cũ
        Iterator<Footprint> it = footprints.iterator();
        while (it.hasNext()) {
            Footprint fp = it.next();
            fp.life--;
            if (fp.life <= 0) {
                it.remove();
            }
        }
    }

    public void draw(Graphics2D g2, Camera camera) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int tileSize = GamePanel.TILE_SIZE;
        int camX = (camera != null) ? camera.getX() : 0;
        int camY = (camera != null) ? camera.getY() : 0;

        int startCol = Math.max(0, camX / tileSize - 1);
        int endCol   = Math.min(mapCols - 1, (camX + GamePanel.SCREEN_WIDTH) / tileSize + 1);
        int startRow = Math.max(0, camY / tileSize - 1);
        int endRow   = Math.min(mapRows - 1, (camY + GamePanel.SCREEN_HEIGHT) / tileSize + 1);

        // 1. Vẽ địa hình nền
        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                int type = mapTileNum[col][row];
                int screenX = col * tileSize - camX;
                int screenY = row * tileSize - camY;
                drawTileAt(g2, type, col, row, screenX, screenY, tileSize);
            }
        }

        // 2. Vẽ dấu chân trên cát/cỏ
        for (Footprint fp : footprints) {
            int sx = (int) fp.x - camX;
            int sy = (int) fp.y - camY;
            int alpha = Math.min(110, fp.life);
            g2.setColor(fp.onSand ? new Color(165, 118, 68, alpha) : new Color(75, 130, 48, alpha));
            g2.fillOval(sx - 4, sy - 2, 8, 5);
        }

        // 3. Vẽ đàn cá Koi bơi dưới mặt nước + vòng gợn sóng
        for (KoiFish fish : fishes) {
            fish.draw(g2, camX, camY, animTick);
        }

        // 4. Vẽ bướm (ban ngày) hoặc đom đóm phát sáng (ban đêm)
        boolean isNight = (timeOfDay < 0.22 || timeOfDay > 0.72);
        for (Butterfly b : butterflies) {
            b.draw(g2, camX, camY, animTick, isNight);
        }

        // 5. Phủ ánh sáng khí quyển (Hoàng hôn cam ấm / Đêm xanh thẫm)
        drawAtmosphereTint(g2);
    }

    private void drawTileAt(Graphics2D g2, int type, int col, int row, int screenX, int screenY, int tileSize) {
        if (type == 1 || type == 3 || type == 4 || type == 5 || type == 7) {
            drawGrassBase(g2, col, row, screenX, screenY, tileSize);
        }

        int hash = Math.abs((col * 73856093) ^ (row * 19349663));

        switch (type) {
            case 0:
                drawGrassBase(g2, col, row, screenX, screenY, tileSize);
                return;

            case 1: {
                // Sửa lỗi tường biên trái: dùng wall_b làm mặc định cho tường bao quanh map
                BufferedImage img = getWallSprite(col, row);
                if (img != null) {
                    g2.drawImage(img, screenX, screenY, tileSize, tileSize, null);
                    if (row < mapRows - 1 && getTileType(col, row + 1) != 1) {
                        g2.setColor(new Color(0, 0, 0, 55));
                        g2.fillRect(screenX, screenY + tileSize, tileSize, 7);
                    }
                    return;
                }
                break;
            }

            case 2: {
                // Kiểm tra cả cụm hồ nước: nếu cụm nước nằm trong vùng có cát (5) -> dùng đồng bộ 1 kiểu bờ cát sạch đẹp
                if (isPondSurroundedBySand(col, row)) {
                    drawCleanSandyPond(g2, col, row, screenX, screenY, tileSize);
                } else {
                    BufferedImage img = getAutoTileSprite("water", 2, col, row, "water_c");
                    if (img != null) {
                        g2.drawImage(img, screenX, screenY, tileSize, tileSize, null);
                    } else {
                        g2.setColor(getTileColor(2));
                        g2.fillRect(screenX, screenY, tileSize, tileSize);
                    }
                }
                drawWaterRipples(g2, col, row, screenX, screenY, tileSize);
                return;
            }

            case 3: {
                BufferedImage img;
                if (isTallTreeTop(col, row)) {
                    img = getSprite("tree_tall_0_top", "tree_0");
                } else if (isTallTreeBot(col, row)) {
                    img = getSprite("tree_tall_0_bot", "tree_0");
                } else {
                    img = getSprite((hash % 2 == 0) ? "tree_0" : "tree_1", "tree_0");
                }
                if (img != null) {
                    if (!isTallTreeTop(col, row)) {
                        g2.setColor(new Color(0, 0, 0, 50));
                        g2.fillOval(screenX + 6, screenY + tileSize - 10, tileSize - 12, 10);
                    }
                    g2.drawImage(img, screenX, screenY, tileSize, tileSize, null);
                    return;
                }
                break;
            }

            case 4:
                drawSmoothDirt(g2, col, row, screenX, screenY, tileSize);
                return;

            case 5:
                drawSmoothSand(g2, col, row, screenX, screenY, tileSize, hash);
                return;

            case 6: {
                BufferedImage img = getAutoTileSprite("floor", 6, col, row, "floor_c");
                if (img != null) {
                    g2.drawImage(img, screenX, screenY, tileSize, tileSize, null);
                    return;
                }
                break;
            }

            case 7: {
                BufferedImage img = sprites.get("flower");
                if (img != null) {
                    int sway = (int) Math.round(Math.sin(animTick * 0.05 + col + row) * 1.2);
                    g2.setColor(new Color(0, 0, 0, 35));
                    g2.fillOval(screenX + 10, screenY + tileSize - 8, tileSize - 20, 6);
                    g2.drawImage(img, screenX + sway, screenY, tileSize, tileSize, null);
                    return;
                }
                break;
            }
        }

        g2.setColor(getTileColor(type));
        g2.fillRect(screenX, screenY, tileSize, tileSize);
    }

    /** Chọn sprite tường chuẩn: tường dọc biên trái/phải dùng wall_b có họa tiết gạch thay vì wall_c xám trơn */
    private BufferedImage getWallSprite(int col, int row) {
        if (col == 0 || col == mapCols - 1) {
            return getSprite("wall_b", "wall_c");
        }
        return getAutoTileSprite("wall", 1, col, row, "wall_b");
    }

    /** Kiểm tra xem vùng nước quanh (col, row) có thuộc ốc đảo bãi cát không (bán kính 2 ô) */
    private boolean isPondSurroundedBySand(int col, int row) {
        for (int dc = -2; dc <= 2; dc++) {
            for (int dr = -2; dr <= 2; dr++) {
                if (getTileType(col + dc, row + dr) == 5) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Vẽ hồ nước trên cát liền mạch: nền nước tĩnh sắc nét + viền cát ướt & bọt sóng bo góc đồng nhất 100% */
    private void drawCleanSandyPond(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        BufferedImage waterImg = getSprite("water_c", null);
        if (waterImg != null) {
            g2.drawImage(waterImg, screenX, screenY, tileSize, tileSize, null);
        } else {
            g2.setColor(getTileColor(2));
            g2.fillRect(screenX, screenY, tileSize, tileSize);
        }

        boolean topW   = getTileType(col, row - 1) == 2;
        boolean botW   = getTileType(col, row + 1) == 2;
        boolean leftW  = getTileType(col - 1, row) == 2;
        boolean rightW = getTileType(col + 1, row) == 2;

        int foamPulse = 3 + (int) Math.round(Math.sin(animTick * 0.08 + col * 0.6) * 1.5);
        Color sandColor = new Color(224, 173, 114);
        Color wetSand   = new Color(188, 140, 86);
        Color foam      = new Color(242, 252, 255, 225);

        if (!topW) {
            g2.setColor(wetSand);
            g2.fillRect(screenX, screenY, tileSize, 4);
            g2.setColor(foam);
            g2.fillRect(screenX, screenY + 4, tileSize, foamPulse);
        }
        if (!botW) {
            g2.setColor(wetSand);
            g2.fillRect(screenX, screenY + tileSize - 4, tileSize, 4);
            g2.setColor(foam);
            g2.fillRect(screenX, screenY + tileSize - 4 - foamPulse, tileSize, foamPulse);
        }
        if (!leftW) {
            g2.setColor(wetSand);
            g2.fillRect(screenX, screenY, 4, tileSize);
            g2.setColor(foam);
            g2.fillRect(screenX + 4, screenY, foamPulse, tileSize);
        }
        if (!rightW) {
            g2.setColor(wetSand);
            g2.fillRect(screenX + tileSize - 4, screenY, 4, tileSize);
            g2.setColor(foam);
            g2.fillRect(screenX + tileSize - 4 - foamPulse, screenY, foamPulse, tileSize);
        }

        // Bo góc ngoài
        int r = 10;
        g2.setColor(sandColor);
        if (!topW && !leftW)   g2.fillRect(screenX, screenY, r, r);
        if (!topW && !rightW)  g2.fillRect(screenX + tileSize - r, screenY, r, r);
        if (!botW && !leftW)   g2.fillRect(screenX, screenY + tileSize - r, r, r);
        if (!botW && !rightW)  g2.fillRect(screenX + tileSize - r, screenY + tileSize - r, r, r);

        // Bo góc lõm (inner corners) để phần eo hồ nối mượt vào thân hồ
        int innerR = 7;
        if (topW && leftW && getTileType(col - 1, row - 1) != 2) {
            g2.setColor(wetSand);
            g2.fillRect(screenX, screenY, innerR, innerR);
            g2.setColor(foam);
            g2.fillRect(screenX + innerR, screenY, 3, innerR + 3);
            g2.fillRect(screenX, screenY + innerR, innerR + 3, 3);
        }
        if (topW && rightW && getTileType(col + 1, row - 1) != 2) {
            g2.setColor(wetSand);
            g2.fillRect(screenX + tileSize - innerR, screenY, innerR, innerR);
            g2.setColor(foam);
            g2.fillRect(screenX + tileSize - innerR - 3, screenY, 3, innerR + 3);
            g2.fillRect(screenX + tileSize - innerR - 3, screenY + innerR, innerR + 3, 3);
        }
        if (botW && leftW && getTileType(col - 1, row + 1) != 2) {
            g2.setColor(wetSand);
            g2.fillRect(screenX, screenY + tileSize - innerR, innerR, innerR);
            g2.setColor(foam);
            g2.fillRect(screenX + innerR, screenY + tileSize - innerR - 3, 3, innerR + 3);
            g2.fillRect(screenX, screenY + tileSize - innerR - 3, innerR + 3, 3);
        }
        if (botW && rightW && getTileType(col + 1, row + 1) != 2) {
            g2.setColor(wetSand);
            g2.fillRect(screenX + tileSize - innerR, screenY + tileSize - innerR, innerR, innerR);
            g2.setColor(foam);
            g2.fillRect(screenX + tileSize - innerR - 3, screenY + tileSize - innerR - 3, 3, innerR + 3);
            g2.fillRect(screenX + tileSize - innerR - 3, screenY + tileSize - innerR - 3, innerR + 3, 3);
        }
    }

    /** Vẽ các vòng gợn sóng lan tỏa nhẹ trên mặt nước */
    private void drawWaterRipples(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        int cycle = (animTick + col * 17 + row * 29) % 90;
        if (cycle < 45) {
            int radius = 4 + cycle / 4;
            int alpha = Math.max(0, 140 - cycle * 3);
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.drawOval(screenX + tileSize / 2 - radius, screenY + tileSize / 2 - radius / 2, radius * 2, radius);
        }
    }

    private void drawGrassBase(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        int hash = Math.abs((col * 73856093) ^ (row * 19349663)) % 24;
        String key = "grass_0";
        if (hash >= 19 && hash <= 21) key = "grass_1";
        else if (hash >= 22) key = "grass_2";

        BufferedImage grass = getSprite(key, "grass_0");
        if (grass != null) {
            g2.drawImage(grass, screenX, screenY, tileSize, tileSize, null);
        } else {
            g2.setColor(getTileColor(0));
            g2.fillRect(screenX, screenY, tileSize, tileSize);
        }
    }

    private void drawSmoothDirt(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        BufferedImage img = getAutoTileSprite("dirt", 4, col, row, "dirt_c");
        if (img != null) {
            g2.drawImage(img, screenX, screenY, tileSize, tileSize, null);
        } else {
            g2.setColor(getTileColor(4));
            g2.fillRect(screenX, screenY, tileSize, tileSize);
        }

        boolean top   = isSameGroup(col, row - 1, 4);
        boolean bot   = isSameGroup(col, row + 1, 4);
        boolean left  = isSameGroup(col - 1, row, 4);
        boolean right = isSameGroup(col + 1, row, 4);

        g2.setColor(new Color(118, 179, 77));
        int cSize = 8;
        if (top && left && !isSameGroup(col - 1, row - 1, 4))   g2.fillRect(screenX, screenY, cSize, cSize);
        if (top && right && !isSameGroup(col + 1, row - 1, 4))  g2.fillRect(screenX + tileSize - cSize, screenY, cSize, cSize);
        if (bot && left && !isSameGroup(col - 1, row + 1, 4))   g2.fillRect(screenX, screenY + tileSize - cSize, cSize, cSize);
        if (bot && right && !isSameGroup(col + 1, row + 1, 4))  g2.fillRect(screenX + tileSize - cSize, screenY + tileSize - cSize, cSize, cSize);
    }

    private void drawSmoothSand(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize, int hash) {
        BufferedImage sand = getSprite((hash % 4 == 0) ? "sand_1" : "sand_0", "sand_0");
        if (sand != null) {
            g2.drawImage(sand, screenX, screenY, tileSize, tileSize, null);
        } else {
            g2.setColor(getTileColor(5));
            g2.fillRect(screenX, screenY, tileSize, tileSize);
        }

        boolean topG   = getTileType(col, row - 1) == 0;
        boolean botG   = getTileType(col, row + 1) == 0;
        boolean leftG  = getTileType(col - 1, row) == 0;
        boolean rightG = getTileType(col + 1, row) == 0;

        Color grassBlend = new Color(118, 179, 77);
        g2.setColor(grassBlend);
        if (topG)  for (int x = 0; x < tileSize; x += 8) g2.fillRect(screenX + x, screenY, 4, 4);
        if (botG)  for (int x = 4; x < tileSize; x += 8) g2.fillRect(screenX + x, screenY + tileSize - 4, 4, 4);
        if (leftG) for (int y = 0; y < tileSize; y += 8) g2.fillRect(screenX, screenY + y, 4, 4);
        if (rightG) for (int y = 4; y < tileSize; y += 8) g2.fillRect(screenX + tileSize - 4, screenY + y, 4, 4);

        int corner = 12;
        if (topG && leftG)   g2.fillRect(screenX, screenY, corner, corner);
        if (topG && rightG)  g2.fillRect(screenX + tileSize - corner, screenY, corner, corner);
        if (botG && leftG)   g2.fillRect(screenX, screenY + tileSize - corner, corner, corner);
        if (botG && rightG)  g2.fillRect(screenX + tileSize - corner, screenY + tileSize - corner, corner, corner);
    }

    /** Phủ ánh sáng khí quyển theo thời gian trong ngày (Hoàng hôn / Đêm) */
    private void drawAtmosphereTint(Graphics2D g2) {
        Color tint = null;
        if (timeOfDay >= 0.60 && timeOfDay < 0.76) {
            // Hoàng hôn cam ấm dịu
            tint = new Color(255, 130, 50, 38);
        } else if (timeOfDay >= 0.76 || timeOfDay < 0.20) {
            // Ban đêm xanh thẫm huyền ảo (vẫn nhìn rõ mọi chi tiết)
            tint = new Color(15, 25, 65, 85);
        }
        if (tint != null) {
            g2.setColor(tint);
            g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
        }
    }

    private BufferedImage getAutoTileSprite(String prefix, int targetType, int col, int row, String fallback) {
        boolean top   = isSameGroup(col, row - 1, targetType);
        boolean bot   = isSameGroup(col, row + 1, targetType);
        boolean left  = isSameGroup(col - 1, row, targetType);
        boolean right = isSameGroup(col + 1, row, targetType);

        String suffix;
        if (!top && !left)       suffix = "_tl";
        else if (!top && !right) suffix = "_tr";
        else if (!bot && !left)  suffix = "_bl";
        else if (!bot && !right) suffix = "_br";
        else if (!top)           suffix = "_t";
        else if (!bot)           suffix = "_b";
        else if (!left)          suffix = "_l";
        else if (!right)         suffix = "_r";
        else                     suffix = "_c";

        return getSprite(prefix + suffix, fallback);
    }

    private boolean isSameGroup(int col, int row, int targetType) {
        if (col < 0 || col >= mapCols || row < 0 || row >= mapRows) {
            return true;
        }
        return mapTileNum[col][row] == targetType;
    }

    private boolean isTallTreeTop(int col, int row) {
        return getTileType(col, row) == 3 && getTileType(col, row + 1) == 3 && getTileType(col, row - 1) != 3;
    }

    private boolean isTallTreeBot(int col, int row) {
        return getTileType(col, row) == 3 && isTallTreeTop(col, row - 1);
    }

    public boolean isTileBlocking(int col, int row) {
        if (col < 0 || row < 0 || col >= mapCols || row >= mapRows) {
            return true;
        }
        int type = mapTileNum[col][row];
        if (type == 3 && isTallTreeTop(col, row)) {
            return false;
        }
        return type == 1 || type == 2 || type == 3;
    }

    public int getTileType(int col, int row) {
        if (col < 0 || row < 0 || col >= mapCols || row >= mapRows) {
            return -1;
        }
        return mapTileNum[col][row];
    }

    public String getTileName(int type) {
        switch (type) {
            case 0:  return "Cỏ";
            case 1:  return "Tường";
            case 2:  return "Nước";
            case 3:  return "Cây";
            case 4:  return "Đường đất";
            case 5:  return "Cát";
            case 6:  return "Sàn hầm ngục";
            case 7:  return "Hoa";
            default: return "Ngoài biên";
        }
    }

    public Color getTileColor(int type) {
        switch (type) {
            case 0:  return new Color(70, 120, 70);
            case 1:  return new Color(100, 100, 110);
            case 2:  return new Color(50, 130, 210);
            case 3:  return new Color(30, 90, 40);
            case 4:  return new Color(150, 110, 70);
            case 5:  return new Color(220, 200, 130);
            case 6:  return new Color(80, 80, 90);
            case 7:  return new Color(220, 90, 130);
            default: return new Color(70, 120, 70);
        }
    }

    public int getMapCols() { return mapCols; }
    public int getMapRows() { return mapRows; }
    public int getMapWidthPx() { return mapCols * GamePanel.TILE_SIZE; }
    public int getMapHeightPx() { return mapRows * GamePanel.TILE_SIZE; }

    // ================= CÁC LỚP HỆ SINH THÁI SỐNG =================

    private static class KoiFish {
        double x, y, vx, vy;
        final Color bodyColor;

        KoiFish(double x, double y) {
            this.x = x;
            this.y = y;
            double angle = Math.random() * Math.PI * 2;
            this.vx = Math.cos(angle) * 0.45;
            this.vy = Math.sin(angle) * 0.45;
            this.bodyColor = (Math.random() < 0.5) ? new Color(235, 95, 55, 190) : new Color(245, 245, 245, 190);
        }

        void update(TileManager tm, int tileSize) {
            if (Math.random() < 0.02) {
                double angle = Math.atan2(vy, vx) + (Math.random() - 0.5) * 1.2;
                vx = Math.cos(angle) * 0.45;
                vy = Math.sin(angle) * 0.45;
            }
            double nx = x + vx;
            double ny = y + vy;
            int col = (int) (nx / tileSize);
            int row = (int) (ny / tileSize);
            // Chỉ bơi trong các ô nước (mã 2) và giữ khoảng cách an toàn với bờ
            if (tm.getTileType(col, row) == 2
                    && tm.getTileType((int) ((nx - 10) / tileSize), row) == 2
                    && tm.getTileType((int) ((nx + 10) / tileSize), row) == 2
                    && tm.getTileType(col, (int) ((ny - 10) / tileSize)) == 2
                    && tm.getTileType(col, (int) ((ny + 10) / tileSize)) == 2) {
                x = nx;
                y = ny;
            } else {
                vx = -vx;
                vy = -vy;
            }
        }

        void draw(Graphics2D g2, int camX, int camY, int tick) {
            int sx = (int) x - camX;
            int sy = (int) y - camY;
            if (sx < -20 || sx > GamePanel.SCREEN_WIDTH + 20 || sy < -20 || sy > GamePanel.SCREEN_HEIGHT + 20) return;

            int tailWag = (int) Math.round(Math.sin(tick * 0.25) * 2);
            g2.setColor(bodyColor);
            g2.fillOval(sx - 5, sy - 3, 10, 6);
            // Đuôi cá vẫy theo hướng bơi
            int tailX = (vx >= 0) ? sx - 8 : sx + 5;
            g2.fillOval(tailX, sy - 2 + tailWag, 4, 4);
        }
    }

    private static class Butterfly {
        double x, y, phase;
        final boolean isGold;

        Butterfly(double x, double y, boolean isGold) {
            this.x = x;
            this.y = y;
            this.phase = Math.random() * 10;
            this.isGold = isGold;
        }

        void update(int maxW, int maxH) {
            phase += 0.06;
            x += Math.cos(phase * 0.7) * 0.6;
            y += Math.sin(phase * 1.1) * 0.5;
            if (x < 20) x = 20;
            if (y < 20) y = 20;
            if (x > maxW - 20) x = maxW - 20;
            if (y > maxH - 20) y = maxH - 20;
        }

        void draw(Graphics2D g2, int camX, int camY, int tick, boolean isNight) {
            int sx = (int) x - camX;
            int sy = (int) y - camY;
            if (sx < -20 || sx > GamePanel.SCREEN_WIDTH + 20 || sy < -20 || sy > GamePanel.SCREEN_HEIGHT + 20) return;

            if (isNight) {
                // Ban đêm biến thành đom đóm phát sáng vàng xanh lập lòe
                int glow = (int) (130 + Math.sin(tick * 0.12 + phase) * 90);
                g2.setColor(new Color(220, 255, 110, Math.max(40, glow / 3)));
                g2.fillOval(sx - 6, sy - 6, 12, 12);
                g2.setColor(new Color(240, 255, 150, Math.max(80, glow)));
                g2.fillRect(sx - 1, sy - 1, 3, 3);
            } else {
                // Ban ngày là bướm vỗ cánh
                int wingSpan = (tick % 12 < 6) ? 4 : 2;
                g2.setColor(isGold ? new Color(255, 215, 70, 220) : new Color(255, 255, 255, 220));
                g2.fillRect(sx - wingSpan, sy - 2, wingSpan, 4);
                g2.fillRect(sx + 1, sy - 2, wingSpan, 4);
            }
        }
    }

    private static class Footprint {
        final double x, y;
        final boolean onSand;
        int life = 110;

        Footprint(double x, double y, boolean onSand) {
            this.x = x;
            this.y = y;
            this.onSand = onSand;
        }
    }
}