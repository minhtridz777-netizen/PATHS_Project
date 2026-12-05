package com.paths.inventory;

import java.util.ArrayList;
import java.util.List;

import com.paths.entity.object.Item;
import com.paths.entity.object.ItemType;
import com.paths.entity.player.Player;

/** Dev 5. Túi đồ có giới hạn số ô. Thêm đồ qua addItem(), dùng đồ qua useItemOfType(). */
public class Inventory {

    public static final int POTION_HEAL = 30;

    protected final List<Item> items = new ArrayList<>();
    protected final int capacity;

    public Inventory(int capacity) {
        this.capacity = capacity;
    }

    /** Thêm vật phẩm. Trả về false nếu túi đầy */
    public boolean addItem(Item item) {
        if (isFull()) {
            return false;
        }
        items.add(item);
        return true;
    }

    public void removeItem(Item item) {
        items.remove(item);
    }

    /**
     * Dùng 1 vật phẩm loại type. Hiện chỉ Bình máu là dùng được (hồi 30 máu).
     * Trả về false nếu: không có vật phẩm đó, máu đang đầy, hoặc loại này không dùng được.
     */
    public boolean useItemOfType(ItemType type, Player player) {
        if (type != ItemType.POTION) {
            return false;
        }
        if (player.getCurrentHp() >= player.getMaxHp()) {
            return false;
        }
        for (Item item : items) {
            if (item.getType() == type) {
                player.heal(POTION_HEAL);
                items.remove(item); // Xóa xong return ngay nên không lỗi khi đang duyệt danh sách
                return true;
            }
        }
        return false;
    }

    public int countOf(ItemType type) {
        int count = 0;
        for (Item item : items) {
            if (item.getType() == type) {
                count++;
            }
        }
        return count;
    }

    public boolean isFull() {
        return items.size() >= capacity;
    }

    public List<Item> getItems() {
        return items;
    }

    public int getCapacity() {
        return capacity;
    }
}