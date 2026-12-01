package com.paths.core.state;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Random;

import com.paths.core.GamePanel;
import com.paths.core.Sound;
import com.paths.core.World;

/** Dev 1. Màn hình thắng sau khi hạ Boss: thời gian chơi, vàng, số nhiệm vụ và đốm sáng ăn mừng. */
public class VictoryState implements GameState {

    private static final int SPARK_COUNT = 60;

    private final GameStateManager manager;
    private final PlayState finishedGame;
    private final double[][] sparks = new double[SPARK_COUNT][3]; // {x, y, tốc độ bay lên}
    private int tick = 0;

    public VictoryState(GameStateManager manager, PlayState finishedGame) {
        this.manager = manager;
        this.finishedGame = finishedGame;
        Random r = new Random();
        for (double[] s : sparks) {
            s[0] = r.nextInt(GamePanel.SCREEN_WIDTH);
            s[1] = r.nextInt(GamePanel.SCREEN_HEIGHT);
            s[2] = 0.5 + r.nextDouble() * 1.5;
        }
    }

    @Override
    public void onEnter() {
        Sound.stopMusic();
        Sound.play("victory");
    }

    @Override
    public void update() {
        tick++;
        for (double[] s : sparks) {
            s[1] -= s[2];
            if (s[1] < -10) {
                s[1] = GamePanel.SCREEN_HEIGHT + 10; // Bay hết lên trên thì quay lại từ dưới
            }
        }
        if (tick > 60 && manager.getGamePanel().getKeyHandler().consumePress(KeyEvent.VK_ENTER)) {
            manager.setState(new MenuState(manager));
        }
    }

    @Override
    public void render(Graphics2D g2) {
        finishedGame.render(g2);
        ScreenText.overlay(g2, new Color(20, 16, 4, Math.min(190, tick * 4)));

        for (double[] s : sparks) {
            int flicker = (int) (150 + 100 * Math.sin(tick * 0.1 + s[0]));
            g2.setColor(new Color(250, 214, 92, Math.max(0, Math.min(255, flicker))));
            g2.fillRect((int) s[0], (int) s[1], 3, 3);
        }

        World w = finishedGame.getWorld();
        int seconds = finishedGame.getPlayFrames() / GamePanel.FPS;
        ScreenText.centered(g2, "Chiến thắng!", ScreenText.TITLE, ScreenText.GOLD, 190);
        ScreenText.centered(g2, "Chúa tể Bóng tối đã bị đánh bại. Làng đã bình yên.", ScreenText.BODY, Color.WHITE, 235);
        ScreenText.centered(g2, String.format("Thời gian: %d phút %02d giây", seconds / 60, seconds % 60),
                ScreenText.OPTION, Color.WHITE, 310);
        ScreenText.centered(g2, "Vàng: " + w.getPlayer().getGold(), ScreenText.OPTION, Color.WHITE, 350);
        ScreenText.centered(g2, "Nhiệm vụ hoàn thành: " + w.getQuestManager().getCompletedQuests().size(),
                ScreenText.OPTION, Color.WHITE, 390);
        if (tick > 60) {
            ScreenText.centered(g2, "ENTER: về menu chính", ScreenText.BODY, new Color(160, 168, 180), 480);
        }
    }

    @Override
    public void onExit() {
    }
}