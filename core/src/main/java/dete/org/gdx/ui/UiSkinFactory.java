package dete.org.gdx.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;

/**
 * Builds an original dark-terminal RPG {@link Skin} backed by our pixel-crisp
 * {@code fonts/rpg_mono.fnt} bitmap font and programmatic bordered drawables.
 */
public final class UiSkinFactory {

    private UiSkinFactory() {}

    public static Skin create() {
        Skin skin = new Skin();

        BitmapFont fontNormal = new BitmapFont(Gdx.files.internal("fonts/rpg_mono.fnt"));
        fontNormal.getData().setScale(0.78f);
        fontNormal.setUseIntegerPositions(false);

        BitmapFont fontSmall = new BitmapFont(Gdx.files.internal("fonts/rpg_mono.fnt"));
        fontSmall.getData().setScale(0.62f);
        fontSmall.setUseIntegerPositions(false);

        BitmapFont fontTitle = new BitmapFont(Gdx.files.internal("fonts/rpg_mono.fnt"));
        fontTitle.getData().setScale(1.05f);
        fontTitle.setUseIntegerPositions(false);

        skin.add("font-normal", fontNormal);
        skin.add("font-small", fontSmall);
        skin.add("font-title", fontTitle);

        Drawable panelBg = borderedBox(skin, "tex-panel", 0x0b1018E6, 0x4b6478FF);
        Drawable modalBg = borderedBox(skin, "tex-modal", 0x090e16F2, 0x73b0c4FF);
        Drawable btnUp = borderedBox(skin, "tex-btn-up", 0x162230F0, 0x5c7d94FF);
        Drawable btnOver = borderedBox(skin, "tex-btn-over", 0x22384cF5, 0x8ad6ebFF);
        Drawable btnDown = borderedBox(skin, "tex-btn-down", 0x0f1a24FF, 0xffd166FF);
        Drawable btnDisabled = borderedBox(skin, "tex-btn-dis", 0x10151cB0, 0x33404dFF);
        Drawable barBg = borderedBox(skin, "tex-bar-bg", 0x0c121aFF, 0x3d4f5eFF);
        Drawable barHero = solidBox(skin, "tex-bar-hero", 0x35c97aFF);
        Drawable barEnemy = solidBox(skin, "tex-bar-enemy", 0xe05252FF);
        Drawable scrollKnob = solidBox(skin, "tex-scroll-knob", 0x5c7d94CC);

        skin.add("panel", panelBg, Drawable.class);
        skin.add("modal", modalBg, Drawable.class);
        skin.add("btn-up", btnUp, Drawable.class);
        skin.add("btn-over", btnOver, Drawable.class);
        skin.add("btn-down", btnDown, Drawable.class);

        registerLabelStyles(skin, fontNormal, fontSmall, fontTitle);
        registerButtonStyles(skin, fontNormal, fontSmall, btnUp, btnOver, btnDown, btnDisabled);
        registerBarStyles(skin, barBg, barHero, barEnemy, scrollKnob);
        return skin;
    }

    private static void registerLabelStyles(Skin skin, BitmapFont normal, BitmapFont small, BitmapFont title) {
        skin.add("default", new Label.LabelStyle(normal, new Color(0xe4edf2FF)));
        skin.add("small", new Label.LabelStyle(small, new Color(0xc7d6e0FF)));
        skin.add("muted", new Label.LabelStyle(small, new Color(0x889cabFF)));
        skin.add("title", new Label.LabelStyle(title, new Color(0xffe184FF)));
        skin.add("hero", new Label.LabelStyle(normal, new Color(0x74e8ffFF)));
        skin.add("enemy", new Label.LabelStyle(normal, new Color(0xff8474FF)));
        skin.add("crit", new Label.LabelStyle(title, new Color(0xffd166FF)));
        skin.add("heal", new Label.LabelStyle(normal, new Color(0x63f58cFF)));
        skin.add("guard", new Label.LabelStyle(small, new Color(0x6be8ffFF)));
    }

    private static void registerButtonStyles(
            Skin skin, BitmapFont normal, BitmapFont small,
            Drawable up, Drawable over, Drawable down, Drawable disabled
    ) {
        TextButton.TextButtonStyle primary = new TextButton.TextButtonStyle(up, down, over, normal);
        primary.over = over;
        primary.disabled = disabled;
        primary.fontColor = new Color(0xe9f3f8FF);
        primary.overFontColor = new Color(0xffe184FF);
        primary.disabledFontColor = new Color(0x556673FF);
        skin.add("default", primary);

        TextButton.TextButtonStyle compact = new TextButton.TextButtonStyle(up, down, over, small);
        compact.over = over;
        compact.disabled = disabled;
        compact.fontColor = new Color(0xd8e6edFF);
        compact.overFontColor = new Color(0xffe184FF);
        compact.disabledFontColor = new Color(0x556673FF);
        skin.add("compact", compact);
    }

    private static void registerBarStyles(
            Skin skin, Drawable barBg, Drawable barHero, Drawable barEnemy, Drawable scrollKnob
    ) {
        ProgressBar.ProgressBarStyle heroBar = new ProgressBar.ProgressBarStyle(barBg, null);
        heroBar.knobBefore = barHero;
        skin.add("hp-hero", heroBar);

        ProgressBar.ProgressBarStyle enemyBar = new ProgressBar.ProgressBarStyle(barBg, null);
        enemyBar.knobBefore = barEnemy;
        skin.add("hp-enemy", enemyBar);

        ScrollPane.ScrollPaneStyle scrollStyle = new ScrollPane.ScrollPaneStyle();
        scrollStyle.vScrollKnob = scrollKnob;
        skin.add("default", scrollStyle);
    }

    private static Drawable borderedBox(Skin skin, String texKey, int fillRgba, int borderRgba) {
        int size = 12;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setColor(new Color(fillRgba));
        pm.fill();
        pm.setColor(new Color(borderRgba));
        pm.drawRectangle(0, 0, size, size);
        pm.drawRectangle(1, 1, size - 2, size - 2);
        Texture tex = new Texture(pm);
        pm.dispose();
        skin.add(texKey, tex);
        return new NinePatchDrawable(new NinePatch(tex, 3, 3, 3, 3));
    }

    private static Drawable solidBox(Skin skin, String texKey, int rgba) {
        Pixmap pm = new Pixmap(4, 4, Pixmap.Format.RGBA8888);
        pm.setColor(new Color(rgba));
        pm.fill();
        Texture tex = new Texture(pm);
        pm.dispose();
        skin.add(texKey, tex);
        return new NinePatchDrawable(new NinePatch(tex, 1, 1, 1, 1));
    }
}
