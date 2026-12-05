package dete.org.gdx.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import dete.org.core.entity.ClassStats;
import dete.org.core.entity.Classes;
import dete.org.core.entity.entities.Player;

import java.util.function.Consumer;

/**
 * Clean title & class-selection overlay positioned so the live ASCII 3D arena
 * and Hero model preview remain clearly visible behind/above the card.
 */
public final class ClassSelectModal extends Table {

    private final Skin skin;
    private final Label statsPreviewLabel;
    private final Label activeClassLabel;

    public ClassSelectModal(
            Skin skin,
            Player player,
            Consumer<Classes> onPreviewClass,
            Runnable onStartBattle,
            Runnable onQuit
    ) {
        super(skin);
        this.skin = skin;

        setFillParent(true);
        bottom().pad(18f);

        Table panel = new Table(skin);
        panel.setBackground(skin.getDrawable("modal"));
        panel.pad(16f);

        Label title = new Label("RPG-CLI  //  3D ASCII ARENA", skin, "title");
        panel.add(title).left().colspan(2).padBottom(6f).row();

        activeClassLabel = new Label("", skin, "hero");
        statsPreviewLabel = new Label("", skin, "small");
        panel.add(activeClassLabel).left().colspan(2).padBottom(4f).row();
        panel.add(statsPreviewLabel).left().colspan(2).padBottom(12f).row();

        Table classRow = new Table(skin);
        for (Classes clazz : Classes.values()) {
            TextButton btn = new TextButton("[" + clazz.getId() + "] " + clazz.getName(), skin, "compact");
            btn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    onPreviewClass.accept(clazz);
                }
            });
            classRow.add(btn).padRight(8f).height(38f).minWidth(138f);
        }
        panel.add(classRow).colspan(2).left().padBottom(14f).row();

        Table actionRow = new Table(skin);
        TextButton startBtn = new TextButton("[Enter] Fight", skin);
        startBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onStartBattle.run();
            }
        });
        TextButton quitBtn = new TextButton("[ESC] Exit", skin, "compact");
        quitBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onQuit.run();
            }
        });

        actionRow.add(startBtn).width(270f).height(44f).padRight(12f);
        actionRow.add(quitBtn).width(140f).height(44f);
        panel.add(actionRow).left().colspan(2);

        add(panel).growX().maxWidth(920f);
        updatePreview(player);
    }

    public void updatePreview(Player player) {
        Classes clazz = player.getClasses();
        ClassStats stats = clazz.getPlayerStats();
        activeClassLabel.setText("Hero: " + player.getName() + "  |  Class: " + clazz.getName().toUpperCase());
        statsPreviewLabel.setText(String.format(
                "HP: %.0f   |   ATK: %.1f   |   CRIT: x%.1f   |   Backpack: %d/8 slots",
                stats.life(), stats.damage(), stats.multiplier(), player.getInventorySlots().size()
        ));
    }
}
