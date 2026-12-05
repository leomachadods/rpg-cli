package dete.org.gdx.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.Viewport;
import dete.org.gdx.render.ArenaCameraController;

/**
 * Displays world-projected floating combat numbers and status cues above the
 * Hero and Enemy rigs inside the crisp post-ASCII HUD stage.
 */
public final class FloatingTextLayer extends Group {

    private static final class Entry {
        final Label label;
        final Vector3 worldOrigin = new Vector3();
        float elapsed = 0f;
        final float duration;
        final float baseAlpha;

        Entry(Label label, Vector3 worldOrigin, float duration) {
            this.label = label;
            this.worldOrigin.set(worldOrigin);
            this.duration = duration;
            this.baseAlpha = label.getColor().a;
        }
    }

    private final Skin skin;
    private final ArenaCameraController cameraController;
    private final Viewport stageViewport;
    private final Array<Entry> entries = new Array<>();
    private final Vector2 tmpStagePos = new Vector2();

    public FloatingTextLayer(Skin skin, ArenaCameraController cameraController, Viewport stageViewport) {
        this.skin = skin;
        this.cameraController = cameraController;
        this.stageViewport = stageViewport;
    }

    public void spawn(Vector3 worldPos, String text, Color color, boolean large) {
        Label label = new Label(text, skin, large ? "title" : "default");
        label.setColor(color);
        label.pack();
        addActor(label);
        entries.add(new Entry(label, worldPos, large ? 1.15f : 0.90f));
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        for (int i = entries.size - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            e.elapsed += delta;
            if (e.elapsed >= e.duration) {
                e.label.remove();
                entries.removeIndex(i);
                continue;
            }
            float t = e.elapsed / e.duration;
            cameraController.projectToStage(e.worldOrigin, stageViewport, tmpStagePos);
            float rise = t * 54f;
            e.label.setPosition(
                    tmpStagePos.x - e.label.getWidth() * 0.5f,
                    tmpStagePos.y + 38f + rise
            );
            float alpha = t > 0.65f ? (1f - (t - 0.65f) / 0.35f) : 1f;
            e.label.getColor().a = e.baseAlpha * alpha;
        }
    }
}
