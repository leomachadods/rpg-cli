package dete.org.gdx;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import dete.org.core.entity.Classes;
import dete.org.core.entity.entities.Player;
import dete.org.core.inventory.items.HealthPotion;
import dete.org.gdx.audio.SoundEffects;
import dete.org.gdx.screen.ArenaScreen;
import dete.org.gdx.ui.UiSkinFactory;

/**
 * Main libGDX application entry point for RPG-CLI's elevated orthographic
 * 3D ASCII battle arena.
 */
public final class RpgGame extends Game {

    private Skin skin;
    private SoundEffects audio;
    private Player player;

    @Override
    public void create() {
        this.skin = UiSkinFactory.create();
        this.audio = new SoundEffects();
        this.player = new Player(Classes.HUMAN, "Dete");
        this.player.addItemToInventory(new HealthPotion(80), 10);

        setScreen(new ArenaScreen(this));
    }

    public Skin getSkin() {
        return skin;
    }

    public SoundEffects getAudio() {
        return audio;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
        super.dispose();
        if (skin != null) {
            skin.dispose();
        }
        if (audio != null) {
            audio.dispose();
        }
    }
}
