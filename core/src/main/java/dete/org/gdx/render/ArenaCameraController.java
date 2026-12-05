package dete.org.gdx.render;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Controls the elevated orthographic Stardew-like battle camera with subtle
 * trauma shake and world-to-stage coordinate projection for floating popups.
 */
public final class ArenaCameraController {

    private static final float BASE_WORLD_WIDTH = 15.6f;
    private static final float MIN_WORLD_HEIGHT = 8.2f;
    private static final Vector3 BASE_POSITION = new Vector3(0f, 10.5f, 12.6f);
    private static final Vector3 BASE_TARGET = new Vector3(0f, 0.35f, 0.25f);

    private final OrthographicCamera camera;
    private final Vector3 projectedTmp = new Vector3();

    private float shakeTrauma = 0f;
    private float shakeTime = 0f;
    private float focusOffsetX = 0f;
    private float targetFocusOffsetX = 0f;

    public ArenaCameraController() {
        this.camera = new OrthographicCamera(BASE_WORLD_WIDTH, BASE_WORLD_WIDTH * 9f / 16f);
        this.camera.near = 0.1f;
        this.camera.far = 80f;
        applyTransform(0f, 0f);
    }

    public OrthographicCamera getCamera() {
        return camera;
    }

    public void resize(int pixelWidth, int pixelHeight) {
        if (pixelWidth <= 0 || pixelHeight <= 0) {
            return;
        }
        float aspect = (float) pixelHeight / (float) pixelWidth;
        float worldWidth = Math.max(BASE_WORLD_WIDTH, MIN_WORLD_HEIGHT / aspect);
        camera.viewportWidth = worldWidth;
        camera.viewportHeight = worldWidth * aspect;
        camera.update();
    }

    public void addShake(float amount) {
        shakeTrauma = Math.min(1.0f, shakeTrauma + amount);
    }

    public void nudgeFocusX(float offsetX) {
        this.targetFocusOffsetX = MathUtils.clamp(offsetX, -0.65f, 0.65f);
    }

    public void update(float delta) {
        shakeTime += delta * 28f;
        shakeTrauma = Math.max(0f, shakeTrauma - delta * 2.4f);
        focusOffsetX = MathUtils.lerp(focusOffsetX, targetFocusOffsetX, Math.min(1f, delta * 6f));
        targetFocusOffsetX = MathUtils.lerp(targetFocusOffsetX, 0f, Math.min(1f, delta * 3.5f));

        float shake = shakeTrauma * shakeTrauma * 0.28f;
        float sx = MathUtils.sin(shakeTime * 1.3f) * shake;
        float sy = MathUtils.cos(shakeTime * 1.9f) * shake * 0.7f;
        applyTransform(sx, sy);
    }

    private void applyTransform(float shakeX, float shakeY) {
        camera.position.set(
                BASE_POSITION.x + focusOffsetX + shakeX,
                BASE_POSITION.y + shakeY,
                BASE_POSITION.z
        );
        camera.up.set(0f, 1f, 0f);
        camera.lookAt(
                BASE_TARGET.x + focusOffsetX * 0.6f + shakeX,
                BASE_TARGET.y + shakeY,
                BASE_TARGET.z
        );
        camera.update();
    }

    /**
     * Projects a 3D arena coordinate into Stage (logical UI) coordinates.
     */
    public Vector2 projectToStage(Vector3 worldPos, Viewport stageViewport, Vector2 out) {
        projectedTmp.set(worldPos);
        camera.project(projectedTmp);
        float screenYTopDown = com.badlogic.gdx.Gdx.graphics.getHeight() - projectedTmp.y;
        out.set(projectedTmp.x, screenYTopDown);
        stageViewport.unproject(out);
        return out;
    }
}
