package com.paths.core.state;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import com.paths.core.KeyHandler;
import com.paths.core.Sound;
import com.paths.core.World;

/** Dev 1. Màn hình thua: thống kê ván chơi, chọn chơi lại (PlayState mới) hoặc về menu. */
public class GameOverState implements GameState {

    private static final String[] OPTIONS = {"Chơi lại", "Về menu chính"};

    private final GameStateManager manager;
    private final PlayState lastGame;
    private int selected = 0;
    private int tick = 0;

    public GameOverState(GameStateManager manager, PlayState lastGame) {
        this.manager = manager;
        this.lastGame = lastGame;
    }

    @Override
    public void onEnter() {
        Sound.stopMusic();
        Sound.play("gameover");
    }

    @Override
    public void update() {
        tick++;
        KeyHandler keys = manager.getGamePanel().getKeyHandler();
        if (keys.consumePress(KeyEvent.VK_W) || keys.consumePress(KeyEvent.VK_UP)
                || keys.consumePress(KeyEvent.VK_S) || keys.consumePress(KeyEvent.VK_DOWN)) {
            selected = 1 - selected;
        }
        if (keys.consumePress(KeyEvent.VK_ENTER)) {
            manager.setState(selected == 0 ? new PlayState(manager) : new MenuState(manager));
        }
    }

    @Override
    public void render(Graphics2D g2) {
        lastGame.render(g2);
        int alpha = Math.min(200, tick * 5);
        ScreenText.overlay(g2, new Color(40, 0, 0, alpha));

        World w = lastGame.getWorld();
        ScreenText.centered(g2, "Bạn đã gục ngã", ScreenText.HEADING, new Color(235, 90, 80), 200);
        String stats = "Vàng: " + w.getPlayer().getGold()
                + "     Nhiệm vụ hoàn thành: " + w.getQuestManager().getCompletedQuests().size();
        ScreenText.centered(g2, stats, ScreenText.BODY, Color.WHITE, 245);
        ScreenText.options(g2, OPTIONS, selected, 330);
    }

    @Override
    public void onExit() {
    }
}