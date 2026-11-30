package com.paths.world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import javax.imageio.ImageIO;
import com.paths.core.GamePanel;

/** Dev 3. Đọc bản đồ từ res/maps/map01.txt (mỗi số là mã loại ô) và vẽ các ô đang nằm trong màn hình. */
public class TileManager {

    protected int mapCols = 40;
    protected int mapRows = 30;
    protected int[][] mapTileNum = new int[mapCols][mapRows]; // [cột][hàng] -> loại tile

    // Mảng lưu ảnh đại diện cho từng mã loại ô (0 -> 7)
    private final BufferedImage[] tileImages = new BufferedImage[10];

    // Bộ đếm frame cho hiệu ứng sóng nước động
    private int waterTick = 0;

    public TileManager() {
        loadTileImages();
        loadMap("/maps/map01.txt");
    }

    /** Nạp 1 ảnh đại diện cho mỗi loại địa hình cơ bản từ thư mục res/tiles/ */
    private void loadTileImages() {
        tileImages[0] = loadImage("grass_0"); // 0: Cỏ
        tileImages[1] = loadImage("wall_b");  // 1: Tường đá
        tileImages[2] = loadImage("water_c"); // 2: Nước
        tileImages[3] = loadImage("tree_0");  // 3: Cây
        tileImages[4] = loadImage("dirt_c");  // 4: Đường đất
        tileImages[5] = loadImage("sand_0");  // 5: Cát
        tileImages[6] = loadImage("floor_c"); // 6: Sàn hầm ngục
        tileImages[7] = loadImage("flower");  // 7: Hoa
    }

    /** Hàm đọc 1 file ảnh an toàn */
    private BufferedImage loadImage(String fileName) {
        try {
            InputStream is = getClass().getResourceAsStream("/tiles/" + fileName + ".png");
            if (is != null) {
                return ImageIO.read(is);
            }
            System.err.println("[TileManager] Khong tim thay anh: /tiles/" + fileName + ".png");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Đọc file bản đồ map01.txt vào mảng mapTileNum[col][row] */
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

    /** Gọi mỗi frame để cập nhật chuyển động sóng nước */
    public void update() {
        waterTick++;
    }

    /** Vẽ các ô địa hình đang nằm trong khung nhìn của Camera */
    public void draw(Graphics2D g2, Camera camera) {
        int tileSize = GamePanel.TILE_SIZE;
        int camX = (camera != null) ? camera.getX() : 0;
        int camY = (camera != null) ? camera.getY() : 0;

        // Tính giới hạn cột/hàng đang hiển thị (dư 1 ô ở 4 cạnh để tránh nháy viền khi trượt camera)
        int startCol = Math.max(0, camX / tileSize - 1);
        int endCol   = Math.min(mapCols - 1, (camX + GamePanel.SCREEN_WIDTH) / tileSize + 1);
        int startRow = Math.max(0, camY / tileSize - 1);
        int endRow   = Math.min(mapRows - 1, (camY + GamePanel.SCREEN_HEIGHT) / tileSize + 1);

        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                int type = mapTileNum[col][row];
                int screenX = col * tileSize - camX;
                int screenY = row * tileSize - camY;

                // Với Cây (3) và Hoa (7) có nền trong suốt: vẽ lớp nền cỏ (0) bên dưới trước
                if ((type == 3 || type == 7) && tileImages[0] != null) {
                    g2.drawImage(tileImages[0], screenX, screenY, tileSize, tileSize, null);
                }

                // Vẽ ảnh nếu có, ngược lại dùng ô màu đại diện
                if (type >= 0 && type < tileImages.length && tileImages[type] != null) {
                    g2.drawImage(tileImages[type], screenX, screenY, tileSize, tileSize, null);
                } else {
                    g2.setColor(getTileColor(type));
                    g2.fillRect(screenX, screenY, tileSize, tileSize);
                }

                // Nếu là ô Nước (2): phủ thêm hiệu ứng sóng gợn lệch pha và bọt trắng ven bờ
                if (type == 2) {
                    drawWaterEffects(g2, col, row, screenX, screenY, tileSize);
                }
            }
        }
    }

    /** Vẽ vệt sóng nước gợn lệch pha và viền bọt trắng ở cạnh tiếp giáp đất liền */
    private void drawWaterEffects(Graphics2D g2, int col, int row, int screenX, int screenY, int tileSize) {
        double phase = waterTick * 0.10 + col * 0.9 + row * 0.6;
        int waveShift = (int) Math.round(Math.sin(phase) * 5);

        // Dùng màu xanh biển đậm (tương phản rõ trên nền ảnh water_c sáng)
        g2.setColor(new Color(25, 115, 185, 180));
        g2.fillRect(screenX + 8 + waveShift, screenY + tileSize / 3, tileSize / 3, 4);
        g2.fillRect(screenX + tileSize / 2 - waveShift, screenY + (tileSize * 2) / 3, tileSize / 3, 4);

        // Viền bọt trắng ở mép tiếp giáp với các ô khác Nước (2)
        g2.setColor(new Color(255, 255, 255, 210));
        if (isShoreEdge(col, row - 1)) g2.fillRect(screenX, screenY, tileSize, 3);
        if (isShoreEdge(col, row + 1)) g2.fillRect(screenX, screenY + tileSize - 3, tileSize, 3);
        if (isShoreEdge(col - 1, row)) g2.fillRect(screenX, screenY, 3, tileSize);
        if (isShoreEdge(col + 1, row)) g2.fillRect(screenX + tileSize - 3, screenY, 3, tileSize);
    }

    /** Kiểm tra ô hàng xóm có phải bờ đất liền (không phải Nước = 2) */
    private boolean isShoreEdge(int col, int row) {
        if (col < 0 || col >= mapCols || row < 0 || row >= mapRows) {
            return false;
        }
        return mapTileNum[col][row] != 2;
    }

    /** Ô (col, row) có chặn đường không. Ngoài biên bản đồ luôn coi là chặn */
    public boolean isTileBlocking(int col, int row) {
        if (col < 0 || row < 0 || col >= mapCols || row >= mapRows) {
            return true;
        }
        int type = mapTileNum[col][row];
        // Tường (1), Nước (2) và Cây (3) sẽ chặn nhân vật đi qua
        return type == 1 || type == 2 || type == 3;
    }

    /** Loại tile tại ô (col, row). Ngoài biên trả về -1 */
    public int getTileType(int col, int row) {
        if (col < 0 || row < 0 || col >= mapCols || row >= mapRows) {
            return -1;
        }
        return mapTileNum[col][row];
    }

    /** Tên hiển thị của loại tile (dùng cho thanh trạng thái debug) */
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

    /** Màu đại diện của 1 loại tile (để vẽ mini-map hoặc dùng khi thiếu ảnh) */
    public Color getTileColor(int type) {
        switch (type) {
            case 0:  return new Color(70, 120, 70);   // Cỏ
            case 1:  return new Color(100, 100, 110); // Tường
            case 2:  return new Color(50, 130, 210);  // Nước
            case 3:  return new Color(30, 90, 40);    // Cây
            case 4:  return new Color(150, 110, 70);  // Đường đất
            case 5:  return new Color(220, 200, 130); // Cát
            case 6:  return new Color(80, 80, 90);    // Sàn
            case 7:  return new Color(220, 90, 130);  // Hoa
            default: return new Color(70, 120, 70);
        }
    }

    public int getMapCols() { return mapCols; }
    public int getMapRows() { return mapRows; }
    public int getMapWidthPx() { return mapCols * GamePanel.TILE_SIZE; }
    public int getMapHeightPx() { return mapRows * GamePanel.TILE_SIZE; }
}