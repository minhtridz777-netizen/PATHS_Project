package com.paths.world;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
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
import com.paths.entity.Entity;

/** [OOP - Encapsulation] Đóng gói toàn bộ dữ liệu đa bản đồ, hệ sinh thái, va chạm và vật thể tương tác. */
public class TileManager {

    private static final Font STORY_FONT = new Font("SansSerif", Font.BOLD, 13);

    public static final int GRASS = 0;
    public static final int WALL = 1;
    public static final int WATER = 2;
    public static final int TREE = 3;
    public static final int PATH = 4;
    public static final int SAND = 5;
    public static final int FLOOR = 6;
    public static final int BRIDGE = 7;
    public static final int FLOWER = 8;

    protected int mapCols = 40;
    protected int mapRows = 30;
    protected int[][] mapTileNum = new int[mapCols][mapRows];

    private final Map<String, BufferedImage> sprites = new HashMap<>();
    private final Map<Long, BufferedImage> transitionCache = new HashMap<>();
    private int animTick = 0;

    private double timeOfDay = 0.28;
    private boolean autoDayNightCycle = true;

    private String currentMapPath = "/maps/map01.txt";
    // [OOP - Polymorphism] Lưu chung mọi loại công trình/bẫy/biển báo qua lớp trừu tượng WorldFeature
    private final List<WorldFeature> features = new ArrayList<>();

    private String storyBanner = "";
    private int storyTimer = 0;

    private final List<KoiFish> fishes = new ArrayList<>();
    private final List<Butterfly> butterflies = new ArrayList<>();
    private final List<Footprint> footprints = new ArrayList<>();

    /** Khởi tạo tài nguyên đồ họa và tải bản đồ xuất phát mặc định. */
    public TileManager() {
        loadAllSprites();
        switchMap("/maps/map01.txt");
    }

    /** Kích hoạt hộp thoại dẫn cốt truyện khi nhân vật chạm tới StorySign. */
    public void showStoryBanner(String text) {
        this.storyBanner = text;
        this.storyTimer = 240;
    }

    /** Nạp toàn bộ sprite gạch địa hình vào bộ nhớ đệm (Cache) để tránh đọc ổ đĩa lặp lại. */
    private void loadAllSprites() {
        String[] names = {
                "grass_0", "grass_1", "grass_2",
                "sand_0", "sand_1",
                "tree_0", "tree_1",
                "tree_tall_0_top", "tree_tall_0_bot",
                "bridge", "flower", "flower_1", "flower_2",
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

    /** Đọc an toàn một file ảnh tile từ thư mục resources. */
    private BufferedImage loadImageSafe(String fileName) {
        try (InputStream is = getClass().getResourceAsStream("/tiles/" + fileName + ".png")) {
            if (is != null) {
                return ImageIO.read(is);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Lấy sprite từ cache kèm cơ chế dự phòng (fallback) nếu thiếu biến thể. */
    private BufferedImage getSprite(String primary, String fallback) {
        BufferedImage img = sprites.get(primary);
        return (img != null) ? img : sprites.get(fallback);
    }

    /** Đọc ma trận bản đồ từ file văn bản vào mảng 2 chiều. */
    public void loadMap(String filePath) {
        try (InputStream is = getClass().getResourceAsStream(filePath)) {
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
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Chuyển đổi bản đồ và tái tạo hệ sinh thái cùng danh sách vật thể tương tác. */
    public void switchMap(String filePath) {
        this.currentMapPath = filePath;
        this.transitionCache.clear();
        loadMap(filePath);
        footprints.clear();
        initEcosystem();
        initFeaturesForCurrentMap();
    }

    /** Kiểm tra bản đồ hiện tại có phải tầng hầm ngục tối (map02) hay không. */
    public boolean isDungeonMap() {
        return currentMapPath != null && currentMapPath.contains("map02");
    }

    /** Trả về tên hiển thị của bản đồ hiện tại. */
    public String getCurrentMapName() {
        return isDungeonMap() ? "Tầng Sâu Hầm Ngục (Map 02)" : "Thung Lũng Khởi Đầu (Map 01)";
    }

    /** Trả về danh sách vật thể tương tác để LightingEffect duyệt đa hình nguồn sáng. */
    public List<WorldFeature> getFeatures() {
        return features;
    }

    /** [OOP - Polymorphism] Cập nhật và xử lý va chạm đa hình cho mọi công trình mà không cần phân nhánh if/else. */
    public void updateFeatures(Entity entity, Camera camera) {
        List<WorldFeature> snapshot = new ArrayList<>(features);
        for (WorldFeature f : snapshot) {
            f.update(this, camera);
            if (entity != null) {
                f.onEntityStep(entity, this, camera);
            }
        }
    }

    /** [OOP - Inheritance] Khởi tạo các đối tượng con của WorldFeature tương ứng với từng bản đồ. */
    private void initFeaturesForCurrentMap() {
        features.clear();
        if (isDungeonMap()) {
            // Map 02: Tầng Sâu Hầm Ngục — cổng quay về Map 01, trạm suối hồi sức giữa mê cung, đuốc và bẫy canh cửa
            features.add(new MapPortal(2, 2, "/maps/map01.txt", 28, 27));
            features.add(new WallTorch(5, 1));
            features.add(new WallTorch(15, 7));
            features.add(new WallTorch(17, 14));
            features.add(new WallTorch(23, 14));
            features.add(new WallTorch(15, 25));
            features.add(new WallTorch(26, 25));
            features.add(new HealingFountain(20, 14));

            features.add(new SpikeTrap(7, 6, 0));
            features.add(new SpikeTrap(7, 7, 90));
            features.add(new SpikeTrap(12, 13, 30));
            features.add(new SpikeTrap(25, 13, 120));
            features.add(new SpikeTrap(16, 24, 0));
            features.add(new SpikeTrap(24, 24, 90));
        } else {
            // Map 01 (bản gốc): Suối hồi phục trước cửa hầm + Đuốc tường + Bẫy chông + Cổng xuống Tầng Sâu (Map 02)
            features.add(new HealingFountain(29, 15));
            features.add(new WallTorch(29, 18));
            features.add(new WallTorch(34, 18));
            features.add(new WallTorch(26, 23));
            features.add(new WallTorch(36, 23));
            features.add(new SpikeTrap(31, 18, 0));
            features.add(new SpikeTrap(32, 18, 90));
            features.add(new SpikeTrap(28, 26, 45));
            features.add(new MapPortal(26, 27, "/maps/map02.txt", 4, 2));
        }
    }

    /** Sinh đàn cá Koi dưới hồ và bướm/đom đóm tại các khóm hoa trên bản đồ. */
    private void initEcosystem() {
        fishes.clear();
        butterflies.clear();
        int tileSize = GamePanel.TILE_SIZE;

        for (int col = 0; col < mapCols; col++) {
            for (int row = 0; row < mapRows; row++) {
                int type = mapTileNum[col][row];
                if (type == 2 && getTileType(col - 1, row) == 2 && getTileType(col + 1, row) == 2
                        && getTileType(col, row - 1) == 2 && getTileType(col, row + 1) == 2) {
                    if ((col + row) % 2 == 0) {
                        fishes.add(new KoiFish(col * tileSize + 24, row * tileSize + 24));
                    }
                }
                if (type == FLOWER && butterflies.size() < 12) {
                    butterflies.add(new Butterfly(col * tileSize + 24, row * tileSize + 24, (col + row) % 2 == 0));
                }
            }
        }
    }

    /** Tạo dấu chân mờ dần trên cát và cỏ khi thực thể di chuyển. */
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

    /** Tua nhanh thời gian trong ngày (dùng khi kiểm thử hoặc sự kiện cốt truyện). */
    public void advanceTime(double delta) {
        timeOfDay = (timeOfDay + delta) % 1.0;
    }

    /** Trả về tên buổi hiện tại trong chu kỳ ngày/đêm. */
    public String getTimePeriodName() {
        if (timeOfDay < 0.20 || timeOfDay >= 0.80) return "Ban đêm (Đom đóm)";
        if (timeOfDay < 0.30) return "Bình minh";
        if (timeOfDay < 0.60) return "Ban ngày";
        return "Hoàng hôn";
    }

    /** Cập nhật nhịp hoạt ảnh, chu kỳ ngày/đêm và chuyển động của hệ sinh thái. */
    public void update() {
        animTick++;

        if (autoDayNightCycle) {
            timeOfDay = (timeOfDay + 0.00018) % 1.0;
        }

        int tileSize = GamePanel.TILE_SIZE;
        for (KoiFish fish : fishes) {
            fish.update(this, tileSize);
        }

        for (Butterfly b : butterflies) {
            b.update(getMapWidthPx(), getMapHeightPx());
        }

        Iterator<Footprint> it = footprints.iterator();
        while (it.hasNext()) {
            Footprint fp = it.next();
            fp.life--;
            if (fp.life <= 0) {
                it.remove();
            }
        }
    }

    /** [OOP - Polymorphism & Frustum Culling] Chỉ vẽ các ô và vật thể nằm trong khung nhìn Camera để đạt 60 FPS. */
    public void draw(Graphics2D g2, Camera camera) {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int tileSize = GamePanel.TILE_SIZE;
        int camX = (camera != null) ? camera.getX() : 0;
        int camY = (camera != null) ? camera.getY() : 0;

        int startCol = Math.max(0, camX / tileSize - 1);
        int endCol   = Math.min(mapCols - 1, (camX + GamePanel.SCREEN_WIDTH) / tileSize + 1);
        int startRow = Math.max(0, camY / tileSize - 1);
        int endRow   = Math.min(mapRows - 1, (camY + GamePanel.SCREEN_HEIGHT) / tileSize + 1);

        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                int type = mapTileNum[col][row];
                int screenX = col * tileSize - camX;
                int screenY = row * tileSize - camY;
                drawTileAt(g2, type, col, row, screenX, screenY, tileSize);
            }
        }

        // Vẽ đa hình các công trình nằm trong tầm nhìn Camera
        for (WorldFeature f : features) {
            if (f.worldX + tileSize >= camX && f.worldX <= camX + GamePanel.SCREEN_WIDTH
                    && f.worldY + tileSize >= camY && f.worldY <= camY + GamePanel.SCREEN_HEIGHT) {
                f.draw(g2, camera);
            }
        }

        for (Footprint fp : footprints) {
            int sx = (int) fp.x - camX;
            int sy = (int) fp.y - camY;
            if (sx < -10 || sx > GamePanel.SCREEN_WIDTH + 10 || sy < -10 || sy > GamePanel.SCREEN_HEIGHT + 10) continue;
            int alpha = Math.min(110, fp.life);
            g2.setColor(fp.onSand ? new Color(165, 118, 68, alpha) : new Color(75, 130, 48, alpha));
            g2.fillOval(sx - 4, sy - 2, 8, 5);
        }

        for (KoiFish fish : fishes) {
            fish.draw(g2, camX, camY, animTick);
        }

        boolean isNight = (timeOfDay < 0.22 || timeOfDay > 0.72);
        for (Butterfly b : butterflies) {
            b.draw(g2, camX, camY, animTick, isNight);
        }

        if (!isDungeonMap()) {
            drawAtmosphereTint(g2);
        }

        drawStoryBannerOverlay(g2);
    }

    /** Vẽ hộp thoại cốt truyện ở cạnh dưới màn hình khi người chơi đọc StorySign. */
    private void drawStoryBannerOverlay(Graphics2D g2) {
        if (storyTimer <= 0) return;

        storyTimer--;
        int alpha = Math.min(220, storyTimer * 4);
        g2.setFont(STORY_FONT);
        FontMetrics fm = g2.getFontMetrics();

        int textW = fm.stringWidth(storyBanner);
        int boxW = Math.min(GamePanel.SCREEN_WIDTH - 40, Math.max(360, textW + 36));
        int boxH = 38;
        int bx = (GamePanel.SCREEN_WIDTH - boxW) / 2;
        int by = GamePanel.SCREEN_HEIGHT - boxH - 16;

        g2.setColor(new Color(12, 16, 26, alpha));
        g2.fillRoundRect(bx, by, boxW, boxH, 10, 10);
        g2.setColor(new Color(235, 195, 105, alpha));
        g2.drawRoundRect(bx, by, boxW, boxH, 10, 10);

        g2.setColor(new Color(245, 240, 225, alpha));
        int tx = bx + (boxW - textW) / 2;
        g2.drawString(storyBanner, Math.max(bx + 14, tx), by + 24);
    }

    /** Vẽ chi tiết từng ô địa hình theo mã tile và hiệu ứng chuyển tiếp. */
    private void drawTileAt(Graphics2D g2, int type, int col, int row, int screenX, int screenY, int tileSize) {
        if (type == 1) {
            if (isDungeonMap() || isAdjacentToFloor(col, row)) {
                BufferedImage floorBase = getSprite("floor_c", null);
                if (floorBase != null) {
                    g2.drawImage(floorBase, screenX, screenY, tileSize, tileSize, null);
                } else {
                    g2.setColor(getTileColor(6));
                    g2.fillRect(screenX, screenY, tileSize, tileSize);
                }
            } else {
                drawGrassBase(g2, col, row, screenX, screenY, tileSize);
            }
        } else if (type == 3 || type == FLOWER) {
            drawGrassBase(g2, col, row, screenX, screenY, tileSize);
        }

        int hash = Math.abs((col * 73856093) ^ (row * 19349663));

        switch (type) {
            case 0:
                drawGrassBase(g2, col, row, screenX, screenY, tileSize);
                return;

            case 1: {
                BufferedImage img = getWallSprite(col, row);
                if (img != null) {
                    g2.drawImage(img, screenX, screenY, tileSize, tileSize, null);
                    int below = getTileType(col, row + 1);
                    if (row < mapRows - 1 && below != 1 && below != 2 && below != 3) {
                        g2.setColor(new Color(0, 0, 0, 55));
                        g2.fillRect(screenX, screenY + tileSize, tileSize, 7);
                    }
                    return;
                }
                break;
            }

            case 2: {
                drawSeamlessWater(g2, col, row, screenX, screenY, tileSize);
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
                drawSeamlessEarth(g2, col, row, screenX, screenY, tileSize, true, hash);
                return;

            case 5:
                drawSeamlessEarth(g2, col, row, screenX, screenY, tileSize, false, hash);
                return;

            case 6: {
                BufferedImage img = getAutoTileSprite("floor", 6, col, row, "floor_c");
                if (img != null) {
                    g2.drawImage(img, screenX, screenY, tileSize, tileSize, null);
                    return;
                }
                break;
            }

            case BRIDGE:
                drawBridgeTile(g2, col, row, screenX, screenY, tileSize);
                return;

            case FLOWER: {
                String flowerKey = switch (hash % 3) {
                    case 1 -> "flower_1";
                    case 2 -> "flower_2";
                    default -> "flower";
                };
                BufferedImage img = getSprite(flowerKey, "flower");
                if (img != null) {
                    int sway = (int) Math.round(Math.sin(animTick * 0.05 + col + row) * 1.0);
                    g2.setColor(new Color(0, 0, 0, 28));
                    g2.fillOval(screenX + 16, screenY + tileSize - 13, 16, 4);
                    g2.drawImage(img, screenX + sway, screenY, tileSize, tileSize, null);
                    return;
                }
                break;
            }
        }

        g2.setColor(getTileColor(type));
        g2.fillRect(screenX, screenY, tileSize, tileSize);
    }

    private boolean isAdjacentToFloor(int col, int row) {
        return getTileType(col - 1, row) == FLOOR || getTileType(col + 1, row) == FLOOR
                || getTileType(col, row - 1) == FLOOR || getTileType(col, row + 1) == FLOOR;
    }

    private void drawBridgeTile(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        // Lót dòng sông bên dưới để nước vẫn chảy liền mạch dưới gầm cầu
        drawSeamlessWater(g2, col, row, screenX, screenY, tileSize);
        drawWaterRipples(g2, col, row, screenX, screenY, tileSize);

        BufferedImage bridgeImg = sprites.get("bridge");
        if (bridgeImg != null) {
            g2.drawImage(bridgeImg, screenX, screenY, tileSize, tileSize, null);
            return;
        }

        boolean topEdge = getTileType(col, row - 1) != BRIDGE;
        boolean botEdge = getTileType(col, row + 1) != BRIDGE;
        int topPad = topEdge ? 5 : 0;
        int botPad = botEdge ? 5 : 0;

        // Bóng gầm cầu xuống mặt nước
        if (botEdge) {
            g2.setColor(new Color(0, 0, 0, 65));
            g2.fillRect(screenX, screenY + tileSize - 5, tileSize, 5);
        }

        // Mặt cầu lát ván gỗ dọc
        g2.setColor(new Color(162, 114, 64));
        g2.fillRect(screenX, screenY + topPad, tileSize, tileSize - topPad - botPad);

        g2.setColor(new Color(116, 78, 42));
        for (int px = 10; px < tileSize; px += 12) {
            g2.fillRect(screenX + px, screenY + topPad, 2, tileSize - topPad - botPad);
        }

        // Tay vịn lan can và cọc gỗ ở mép trên / mép dưới cầu
        if (topEdge) {
            g2.setColor(new Color(102, 66, 36));
            g2.fillRect(screenX, screenY + 2, tileSize, 4);
            g2.setColor(new Color(192, 142, 86));
            g2.fillRect(screenX, screenY + 1, tileSize, 2);
            g2.setColor(new Color(86, 54, 28));
            g2.fillRect(screenX + 3, screenY, 5, 7);
            g2.fillRect(screenX + tileSize - 8, screenY, 5, 7);
        }
        if (botEdge) {
            g2.setColor(new Color(102, 66, 36));
            g2.fillRect(screenX, screenY + tileSize - 7, tileSize, 4);
            g2.setColor(new Color(192, 142, 86));
            g2.fillRect(screenX, screenY + tileSize - 8, tileSize, 2);
            g2.setColor(new Color(86, 54, 28));
            g2.fillRect(screenX + 3, screenY + tileSize - 9, 5, 7);
            g2.fillRect(screenX + tileSize - 8, screenY + tileSize - 9, 5, 7);
        }
    }

    /** Chọn sprite tường phù hợp theo vị trí biên hoặc auto-tiling. */
    private BufferedImage getWallSprite(int col, int row) {
        if (col == 0 || col == mapCols - 1) {
            return getSprite("wall_b", "wall_c");
        }
        return getAutoTileSprite("wall", 1, col, row, "wall_b");
    }

    private static final int C_GRASS       = 0xFF84C669;
    private static final int C_GRASS_LIP   = 0xFF65A556;
    private static final int C_EARTH       = 0xFFEAA56C;
    private static final int C_PATH_WEAR   = 0xFFE0965C;
    private static final int C_PEBBLE_DARK = 0xFFCF8254;
    private static final int C_PEBBLE_LITE = 0xFFFEC99C;
    private static final int C_WATER       = 0xFF75E3FF;
    private static final int C_WATER_DEEP  = 0xFF46C4E4;
    private static final int C_FOAM        = 0xFFD9F7FF;

    private boolean isGrassGroup(int col, int row) {
        int t = getTileType(col, row);
        return t == GRASS || t == TREE || t == FLOWER;
    }

    private boolean isWaterGroup(int col, int row) {
        int t = getTileType(col, row);
        return t == -1 || t == WATER || t == BRIDGE;
    }

    /**
     * Ghép gạch 8 hướng chuẩn pixel-art 16x16 cho Đường đất (PATH) và Cát (SAND):
     * - Đường đất đi qua Cát không bị viền cỏ xanh chặn ngang.
     * - Đường rộng 1 ô có đủ viền cỏ tự nhiên ở cả hai bên (trái+phải hoặc trên+dưới).
     * - Mọi góc lồi và góc lõm đều khớp liền mạch đúng mã màu #84C669 / #65A556 của grass_0.png.
     */
    private void drawSeamlessEarth(Graphics2D g2, int col, int row, int screenX, int screenY,
                                   int tileSize, boolean isPath, int hash) {
        long key = 1_000_000L + (isPath ? 500_000L : 0L) + col * 1000L + row;
        BufferedImage tile = transitionCache.computeIfAbsent(key, k -> buildEarthTile16(col, row, isPath, hash));
        g2.drawImage(tile, screenX, screenY, tileSize, tileSize, null);
    }

    private BufferedImage buildEarthTile16(int col, int row, boolean isPath, int hash) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);

        boolean gT  = isGrassGroup(col, row - 1);
        boolean gB  = isGrassGroup(col, row + 1);
        boolean gL  = isGrassGroup(col - 1, row);
        boolean gR  = isGrassGroup(col + 1, row);
        boolean gTL = isGrassGroup(col - 1, row - 1);
        boolean gTR = isGrassGroup(col + 1, row - 1);
        boolean gBL = isGrassGroup(col - 1, row + 1);
        boolean gBR = isGrassGroup(col + 1, row + 1);

        boolean sT = getTileType(col, row - 1) == SAND;
        boolean sB = getTileType(col, row + 1) == SAND;
        boolean sL = getTileType(col - 1, row) == SAND;
        boolean sR = getTileType(col + 1, row) == SAND;
        boolean inSand = isPath && (sT || sB || sL || sR);

        // 1. Nền đất / cát đồng nhất #EAA56C
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, C_EARTH);
            }
        }

        // Nếu đường đất đi xuyên qua bãi cát làng -> vẽ vệt lối mòn ấm nhẹ có sỏi lát, KHÔNG vẽ cỏ xanh
        if (inSand) {
            boolean pT = getTileType(col, row - 1) == PATH || getTileType(col, row - 1) == BRIDGE;
            boolean pB = getTileType(col, row + 1) == PATH || getTileType(col, row + 1) == BRIDGE;
            boolean pL = getTileType(col - 1, row) == PATH || getTileType(col - 1, row) == BRIDGE;
            boolean pR = getTileType(col + 1, row) == PATH || getTileType(col + 1, row) == BRIDGE;

            int x0 = pL ? 0 : 3, x1 = pR ? 15 : 12;
            int y0 = pT ? 0 : 3, y1 = pB ? 15 : 12;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    boolean inH = (pL || pR) && y >= 4 && y <= 11 && x >= x0 && x <= x1;
                    boolean inV = (pT || pB) && x >= 4 && x <= 11 && y >= y0 && y <= y1;
                    boolean inCenter = x >= 4 && x <= 11 && y >= 4 && y <= 11;
                    if (inH || inV || inCenter) {
                        img.setRGB(x, y, C_PATH_WEAR);
                    }
                }
            }
            // Vài viên đá cuội lát đường dọc hai mép lối đi trong làng
            img.setRGB(5, 5, C_PEBBLE_DARK);
            img.setRGB(10, 10, C_PEBBLE_DARK);
            img.setRGB(6, 9, C_PEBBLE_LITE);
            img.setRGB(9, 6, C_PEBBLE_LITE);
        } else if (isPath) {
            // Sỏi tự nhiên trên đường mòn ngoài đồng cỏ
            int px1 = 4 + (hash % 7), py1 = 4 + ((hash >> 3) % 7);
            int px2 = 4 + ((hash >> 6) % 7), py2 = 4 + ((hash >> 9) % 7);
            img.setRGB(px1, py1, C_PEBBLE_DARK);
            if (px1 + 1 < 13) img.setRGB(px1 + 1, py1, C_PEBBLE_DARK);
            img.setRGB(px2, py2, C_PEBBLE_LITE);
        } else if (hash % 3 == 0) {
            // Hạt cát mịn trên bãi cát (tương tự sand_1.png)
            int sx1 = 3 + (hash % 9), sy1 = 3 + ((hash >> 4) % 9);
            int sx2 = 3 + ((hash >> 8) % 9), sy2 = 3 + ((hash >> 12) % 9);
            img.setRGB(sx1, sy1, C_PEBBLE_LITE);
            img.setRGB(sx2, sy2, C_PEBBLE_DARK);
        }

        // 2. Tính mặt nạ cỏ lấn vào từ 4 cạnh & 4 góc (khớp khít 100% tại rìa x=0,15 và y=0,15)
        boolean[][] grassMask = new boolean[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean g = false;
                if (gT) {
                    int depth = (x == 3 || x == 4 || x == 8 || x == 9 || x == 12) ? 3 : 2;
                    if (y < depth) g = true;
                }
                if (gB) {
                    int depth = (x == 2 || x == 6 || x == 7 || x == 11 || x == 12) ? 3 : 2;
                    if (y >= 16 - depth) g = true;
                }
                if (gL) {
                    int depth = (y == 3 || y == 4 || y == 8 || y == 9 || y == 12) ? 3 : 2;
                    if (x < depth) g = true;
                }
                if (gR) {
                    int depth = (y == 2 || y == 6 || y == 7 || y == 11 || y == 12) ? 3 : 2;
                    if (x >= 16 - depth) g = true;
                }
                // Bo tròn góc lồi khi 2 cạnh kề nhau cùng giáp cỏ
                if (gT && gL && (x + y < 5)) g = true;
                if (gT && gR && ((15 - x) + y < 5)) g = true;
                if (gB && gL && (x + (15 - y) < 5)) g = true;
                if (gB && gR && ((15 - x) + (15 - y) < 5)) g = true;

                // Bo góc lõm khi 2 cạnh kề là đất/cát nhưng ô chéo là cỏ
                if (!gT && !gL && gTL && (x + y < 2)) g = true;
                if (!gT && !gR && gTR && ((15 - x) + y < 2)) g = true;
                if (!gB && !gL && gBL && (x + (15 - y) < 2)) g = true;
                if (!gB && !gR && gBR && ((15 - x) + (15 - y) < 2)) g = true;

                grassMask[x][y] = g;
            }
        }

        // 3. Vẽ viền bóng cỏ đậm (#65A556) sát mép cỏ rồi phủ cỏ chính (#84C669)
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (grassMask[x][y]) {
                    img.setRGB(x, y, C_GRASS);
                } else if ((y > 0 && grassMask[x][y - 1])
                        || (y < 15 && grassMask[x][y + 1])
                        || (x > 0 && grassMask[x - 1][y])
                        || (x < 15 && grassMask[x + 1][y])) {
                    img.setRGB(x, y, C_GRASS_LIP);
                }
            }
        }
        return img;
    }

    /**
     * Vẽ mặt nước và bờ nước liền mạch trên lưới 16x16 cho cả Sông và Hồ:
     * - Cạnh giáp Cỏ thì bờ có mép cỏ xanh + đất + bọt trắng.
     * - Cạnh giáp Cát / Đường đất thì bờ là cát ướt + bọt trắng (không bị dính cỏ xanh hay ô vuông lệch màu).
     */
    private void drawSeamlessWater(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        int foamPhase = ((animTick / 18) + (col + row) % 2) % 2;
        long key = 2_000_000L + foamPhase * 100_000L + col * 1000L + row;
        BufferedImage tile = transitionCache.computeIfAbsent(key, k -> buildWaterTile16(col, row, foamPhase));
        g2.drawImage(tile, screenX, screenY, tileSize, tileSize, null);
    }

    private BufferedImage buildWaterTile16(int col, int row, int foamPhase) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage waterBase = getSprite("water_c", null);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, waterBase != null ? waterBase.getRGB(x, y) : C_WATER);
            }
        }

        boolean lT  = !isWaterGroup(col, row - 1);
        boolean lB  = !isWaterGroup(col, row + 1);
        boolean lL  = !isWaterGroup(col - 1, row);
        boolean lR  = !isWaterGroup(col + 1, row);
        boolean lTL = !isWaterGroup(col - 1, row - 1);
        boolean lTR = !isWaterGroup(col + 1, row - 1);
        boolean lBL = !isWaterGroup(col - 1, row + 1);
        boolean lBR = !isWaterGroup(col + 1, row + 1);

        if (!lT && !lB && !lL && !lR && !lTL && !lTR && !lBL && !lBR) {
            return img;
        }

        boolean gT  = isGrassGroup(col, row - 1);
        boolean gB  = isGrassGroup(col, row + 1);
        boolean gL  = isGrassGroup(col - 1, row);
        boolean gR  = isGrassGroup(col + 1, row);
        boolean gTL = isGrassGroup(col - 1, row - 1);
        boolean gTR = isGrassGroup(col + 1, row - 1);
        boolean gBL = isGrassGroup(col - 1, row + 1);
        boolean gBR = isGrassGroup(col + 1, row + 1);

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int bestDist = 99;
                boolean grassyBank = false;

                if (lT && y < bestDist) { bestDist = y; grassyBank = gT; }
                if (lB && (15 - y) < bestDist) { bestDist = 15 - y; grassyBank = gB; }
                if (lL && x < bestDist) { bestDist = x; grassyBank = gL; }
                if (lR && (15 - x) < bestDist) { bestDist = 15 - x; grassyBank = gR; }

                // Bo tròn góc lồi của hồ/sông
                if (lT && lL) {
                    int cd = (x + y) / 2;
                    if (cd < bestDist) { bestDist = cd; grassyBank = gT && gL; }
                }
                if (lT && lR) {
                    int cd = ((15 - x) + y) / 2;
                    if (cd < bestDist) { bestDist = cd; grassyBank = gT && gR; }
                }
                if (lB && lL) {
                    int cd = (x + (15 - y)) / 2;
                    if (cd < bestDist) { bestDist = cd; grassyBank = gB && gL; }
                }
                if (lB && lR) {
                    int cd = ((15 - x) + (15 - y)) / 2;
                    if (cd < bestDist) { bestDist = cd; grassyBank = gB && gR; }
                }

                // Bo góc lõm của bờ hồ
                if (!lT && !lL && lTL) {
                    int cd = x + y;
                    if (cd <= 4 && cd < bestDist + 1) {
                        bestDist = cd <= 1 ? 0 : (cd == 2 ? 2 : (cd == 3 ? 3 : 4));
                        grassyBank = gTL;
                    }
                }
                if (!lT && !lR && lTR) {
                    int cd = (15 - x) + y;
                    if (cd <= 4 && cd < bestDist + 1) {
                        bestDist = cd <= 1 ? 0 : (cd == 2 ? 2 : (cd == 3 ? 3 : 4));
                        grassyBank = gTR;
                    }
                }
                if (!lB && !lL && lBL) {
                    int cd = x + (15 - y);
                    if (cd <= 4 && cd < bestDist + 1) {
                        bestDist = cd <= 1 ? 0 : (cd == 2 ? 2 : (cd == 3 ? 3 : 4));
                        grassyBank = gBL;
                    }
                }
                if (!lB && !lR && lBR) {
                    int cd = (15 - x) + (15 - y);
                    if (cd <= 4 && cd < bestDist + 1) {
                        bestDist = cd <= 1 ? 0 : (cd == 2 ? 2 : (cd == 3 ? 3 : 4));
                        grassyBank = gBR;
                    }
                }

                int rippleShift = ((x + y + foamPhase) % 3 == 0) ? 1 : 0;
                if (bestDist <= 1) {
                    img.setRGB(x, y, grassyBank ? (bestDist == 0 ? C_GRASS : C_GRASS_LIP) : C_EARTH);
                } else if (bestDist == 2) {
                    img.setRGB(x, y, grassyBank ? C_EARTH : C_PEBBLE_DARK);
                } else if (bestDist == 3 || (bestDist == 4 && rippleShift == 1)) {
                    img.setRGB(x, y, C_FOAM);
                } else if (bestDist <= 5) {
                    img.setRGB(x, y, C_WATER_DEEP);
                }
            }
        }
        return img;
    }

    /** Vẽ gợn sóng lan tròn ngẫu nhiên trên mặt nước. */
    private void drawWaterRipples(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        int cycle = (animTick + col * 17 + row * 29) % 90;
        if (cycle < 45) {
            int radius = 4 + cycle / 4;
            int alpha = Math.max(0, 140 - cycle * 3);
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.drawOval(screenX + tileSize / 2 - radius, screenY + tileSize / 2 - radius / 2, radius * 2, radius);
        }
    }

    /** Vẽ nền cỏ với biến thể ngẫu nhiên theo tọa độ để tránh lặp họa tiết. */
    private void drawGrassBase(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        int hash = Math.abs((col * 73856093) ^ (row * 19349663)) % 24;
        String key = "grass_0";
        if (hash >= 18 && hash <= 22) key = "grass_1";
        else if (hash == 23) key = "grass_2";

        BufferedImage grass = getSprite(key, "grass_0");
        if (grass != null) {
            g2.drawImage(grass, screenX, screenY, tileSize, tileSize, null);
        } else {
            g2.setColor(getTileColor(0));
            g2.fillRect(screenX, screenY, tileSize, tileSize);
        }
    }

    /** Phủ lớp màu khí quyển hoàng hôn hoặc ban đêm lên khung hình. */
    private void drawAtmosphereTint(Graphics2D g2) {
        Color tint = null;
        if (timeOfDay >= 0.60 && timeOfDay < 0.76) {
            tint = new Color(255, 130, 50, 38);
        } else if (timeOfDay >= 0.76 || timeOfDay < 0.20) {
            tint = new Color(15, 25, 65, 85);
        }
        if (tint != null) {
            g2.setColor(tint);
            g2.fillRect(0, 0, GamePanel.SCREEN_WIDTH, GamePanel.SCREEN_HEIGHT);
        }
    }

    /** Tự động chọn mảnh ghép biên/góc dựa trên 4 ô liền kề (Auto-Tiling 9 hướng). */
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

    /** Kiểm tra ô lân cận có cùng nhóm loại địa hình hay không. */
    private boolean isSameGroup(int col, int row, int targetType) {
        if (col < 0 || col >= mapCols || row < 0 || row >= mapRows) {
            return true;
        }
        int t = mapTileNum[col][row];
        if (targetType == WATER && t == BRIDGE) {
            return true;
        }
        if (targetType == PATH && t == BRIDGE) {
            return true;
        }
        return t == targetType;
    }

    /** Xác định phần ngọn của cây cao 2 tầng (không chặn va chạm để tạo chiều sâu). */
    private boolean isTallTreeTop(int col, int row) {
        if (col <= 0 || col >= mapCols - 1 || row <= 0 || row >= mapRows - 2) {
            return false;
        }
        return getTileType(col, row) == 3 && getTileType(col, row + 1) == 3 && getTileType(col, row - 1) != 3;
    }

    /** Xác định phần gốc của cây cao 2 tầng. */
    private boolean isTallTreeBot(int col, int row) {
        if (col <= 0 || col >= mapCols - 1 || row <= 1 || row >= mapRows - 1) {
            return false;
        }
        return getTileType(col, row) == 3 && isTallTreeTop(col, row - 1);
    }

    /** Truy vấn va chạm O(1) theo chỉ số lưới cho CollisionChecker. */
    public boolean isTileBlocking(int col, int row) {
        if (col < 0 || row < 0 || col >= mapCols || row >= mapRows) {
            return true;
        }
        int type = mapTileNum[col][row];
        return type == WALL || type == WATER || type == TREE;
    }

    /** Trả về mã loại địa hình tại tọa độ lưới (col, row). */
    public int getTileType(int col, int row) {
        if (col < 0 || row < 0 || col >= mapCols || row >= mapRows) {
            return -1;
        }
        return mapTileNum[col][row];
    }

    /** Quy đổi mã loại địa hình sang tên tiếng Việt. */
    public String getTileName(int type) {
        switch (type) {
            case 0:  return "Cỏ";
            case 1:  return "Tường";
            case 2:  return "Nước";
            case 3:  return "Cây";
            case 4:  return "Đường đất";
            case 5:  return "Cát";
            case 6:  return "Sàn hầm ngục";
            case 7:  return "Cầu gỗ";
            case 8:  return "Hoa";
            default: return "Ngoài biên";
        }
    }

    /** Trả về màu đại diện của từng loại địa hình (dùng cho Minimap hoặc dự phòng). */
    public Color getTileColor(int type) {
        switch (type) {
            case 0, 8: return new Color(90, 154, 74);
            case 1:    return new Color(100, 100, 110);
            case 2:    return new Color(50, 130, 210);
            case 3:    return new Color(36, 92, 48);
            case 4:    return new Color(176, 138, 90);
            case 5:    return new Color(226, 207, 143);
            case 6:    return new Color(80, 80, 90);
            case 7:    return new Color(154, 107, 60);
            default:   return new Color(90, 154, 74);
        }
    }

    public int getMapCols() { return mapCols; }
    public int getMapRows() { return mapRows; }
    public int getMapWidthPx() { return mapCols * GamePanel.TILE_SIZE; }
    public int getMapHeightPx() { return mapRows * GamePanel.TILE_SIZE; }

    /** [OOP - Encapsulation] Thực thể cá Koi nội bộ tự quản lý quỹ đạo bơi trong phạm vi hồ nước. */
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
            int tailX = (vx >= 0) ? sx - 8 : sx + 5;
            g2.fillOval(tailX, sy - 2 + tailWag, 4, 4);
        }
    }

    /** [OOP - Encapsulation] Thực thể bướm (ban ngày) và đom đóm phát sáng (ban đêm). */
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
                int glow = (int) (130 + Math.sin(tick * 0.12 + phase) * 90);
                g2.setColor(new Color(220, 255, 110, Math.max(40, glow / 3)));
                g2.fillOval(sx - 6, sy - 6, 12, 12);
                g2.setColor(new Color(240, 255, 150, Math.max(80, glow)));
                g2.fillRect(sx - 1, sy - 1, 3, 3);
            } else {
                int wingSpan = (tick % 12 < 6) ? 4 : 2;
                g2.setColor(isGold ? new Color(255, 215, 70, 220) : new Color(255, 255, 255, 220));
                g2.fillRect(sx - wingSpan, sy - 2, wingSpan, 4);
                g2.fillRect(sx + 1, sy - 2, wingSpan, 4);
            }
        }
    }

    /** [OOP - Encapsulation] Dữ liệu vết chân tạm thời trên nền cát và cỏ. */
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