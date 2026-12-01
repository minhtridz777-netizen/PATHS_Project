package com.paths.quest;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import com.paths.core.World;

/** Dev 5. Nhiệm vụ đang làm và đã xong. World báo sự kiện (quái chết, mở rương) để cộng tiến độ. */
public class QuestManager {

    protected final World world;
    protected final List<Quest> activeQuests = new ArrayList<>();
    protected final List<Quest> completedQuests = new ArrayList<>();

    public QuestManager(World world) {
        this.world = world;
    }

    public void addQuest(Quest quest) {
        activeQuests.add(quest);
        world.getUIManager().showMessage("Nhiệm vụ mới: " + quest.getTitle());
    }

    public void onMonsterKilled(String kind) {
        progress("KILL_" + kind);
    }

    public void onChestOpened() {
        progress("OPEN_CHEST");
    }

    private void progress(String key) {
        for (Quest q : activeQuests) {
            if (q.getTargetKey().equals(key)) {
                q.addProgress(1);
            }
        }
    }

    /** Chuyển quest đã xong sang danh sách hoàn thành. Dùng Iterator để xóa an toàn khi đang duyệt */
    public void update() {
        Iterator<Quest> it = activeQuests.iterator();
        while (it.hasNext()) {
            Quest q = it.next();
            if (q.isCompleted()) {
                it.remove();
                completedQuests.add(q);
                world.getUIManager().showMessage("Hoàn thành nhiệm vụ: " + q.getTitle());
            }
        }
    }

    public List<Quest> getActiveQuests() {
        return activeQuests;
    }

    public List<Quest> getCompletedQuests() {
        return completedQuests;
    }

    /** Đã nhận ít nhất 1 nhiệm vụ và không còn nhiệm vụ nào đang làm */
    public boolean isAllCompleted() {
        return activeQuests.isEmpty() && !completedQuests.isEmpty();
    }
}