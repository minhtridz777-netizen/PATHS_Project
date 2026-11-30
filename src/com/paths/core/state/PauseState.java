package com.paths.core.state;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

import com.paths.core.KeyHandler;

/** Dev 1. Màn hình tạm dừng: vẽ lại PlayState đứng yên rồi phủ mờ. Tiếp tục thì quay về đúng PlayState cũ. */
public class PauseState implements GameState {

    private static final String[] OPTIONS = {"Tiếp tục", "Về menu chính"};

    private final GameStateManager manager;
    private final PlayState playState;
    private int selected = 0;

    public PauseState(GameStateManager manager, PlayState playState) {
        this.manager = manager;
        this.playState = playState;
    }

    @Override
    public void onEnter() {
    }

    @Override
    public void update() {
        KeyHandler keys = manager.getGamePanel().getKeyHandler();
        if (keys.consumePress(KeyEvent.VK_P) || keys.consumePress(KeyEvent.VK_ESCAPE)) {
            manager.setState(playState);
            return;
        }
        if (keys.consumePress(KeyEvent.VK_W) || keys.consumePress(KeyEvent.VK_UP)
                || keys.consumePress(KeyEvent.VK_S) || keys.consumePress(KeyEvent.VK_DOWN)) {
            selected = 1 - selected; // Chỉ có 2 lựa chọn nên đảo qua lại
        }
        if (keys.consumePress(KeyEvent.VK_ENTER)) {
            manager.setState(selected == 0 ? playState : new MenuState(manager));
        }
    }

    @Override
    public void render(Graphics2D g2) {
        playState.render(g2);
        ScreenText.overlay(g2, new Color(10, 12, 20, 170));
        ScreenText.centered(g2, "Tạm dừng", ScreenText.HEADING, ScreenText.GOLD, 230);
        ScreenText.options(g2, OPTIONS, selected, 310);
        ScreenText.centered(g2, "P / ESC: chơi tiếp", ScreenText.BODY, new Color(160, 168, 180), 430);
    }

    @Override
    public void onExit() {
    }
}