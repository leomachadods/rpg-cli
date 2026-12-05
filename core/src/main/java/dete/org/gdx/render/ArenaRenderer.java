package dete.org.gdx.render;

import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.utils.Disposable;
import dete.org.core.entity.Classes;

/** Owns the OpenGL resources and character rigs for the arena. */
public final class ArenaRenderer implements Disposable {
    private final ArenaCameraController camera;
    private final ArenaVfxSystem effects;
    private final ArenaScene scene = new ArenaScene();
    private final ModelBatch models = new ModelBatch();
    private final AsciiPostProcessor ascii = new AsciiPostProcessor(new AsciiShaderConfig());

    private CharacterRig hero;
    private CharacterRig enemy;

    public ArenaRenderer(ArenaCameraController camera, ArenaVfxSystem effects) {
        this.camera = camera;
        this.effects = effects;
    }

    public void setHeroClass(Classes heroClass) {
        if (hero != null) hero.dispose();
        hero = CharacterRigFactory.create(heroClass, ArenaScene.HERO_HOME, true);
    }

    public void setEnemyClass(Classes enemyClass) {
        if (enemy != null) enemy.dispose();
        enemy = CharacterRigFactory.create(enemyClass, ArenaScene.ENEMY_HOME, false);
    }

    public CharacterRig hero() {
        return hero;
    }

    public CharacterRig enemy() {
        return enemy;
    }

    public AsciiPostProcessor ascii() {
        return ascii;
    }

    public void resize(int width, int height) {
        camera.resize(width, height);
        ascii.resize(width, height);
    }

    public void render(float delta) {
        scene.update(delta);
        hero.update(delta);
        enemy.update(delta);
        effects.update(delta);
        camera.update(delta);

        if (ascii.beginSceneCapture()) {
            models.begin(camera.getCamera());
            scene.render(models);
            var lighting = scene.getEnvironment();
            hero.render(models, lighting);
            enemy.render(models, lighting);
            effects.render(models, lighting);
            models.end();
            ascii.endSceneAndPresent();
        }
    }

    @Override
    public void dispose() {
        if (hero != null) hero.dispose();
        if (enemy != null) enemy.dispose();
        scene.dispose();
        effects.dispose();
        models.dispose();
        ascii.dispose();
    }
}
