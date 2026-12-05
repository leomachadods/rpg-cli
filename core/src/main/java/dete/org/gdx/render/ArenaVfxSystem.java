package dete.org.gdx.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

/**
 * Lightweight 3D particle bursts rendered inside the pre-ASCII 3D scene pass
 * so impacts, critical hits, guards, and heals turn into crisp ASCII particles.
 */
public final class ArenaVfxSystem implements Disposable {

    private static final class Particle {
        final ModelInstance instance;
        final Vector3 pos = new Vector3();
        final Vector3 vel = new Vector3();
        float life;
        float maxLife;
        float startScale;
        float gravity;

        Particle(Model model) {
            this.instance = new ModelInstance(model);
        }
    }

    private final Model hitSparkModel;
    private final Model critSparkModel;
    private final Model healMoteModel;
    private final Model shieldMoteModel;
    private final Array<Particle> active = new Array<>();

    public ArenaVfxSystem() {
        long attrs = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        ModelBuilder mb = new ModelBuilder();
        hitSparkModel = mb.createBox(0.22f, 0.22f, 0.22f, emissiveMat(0xff9248FF, 0xff5a22FF), attrs);
        critSparkModel = mb.createBox(0.30f, 0.30f, 0.30f, emissiveMat(0xffe066FF, 0xffb703FF), attrs);
        healMoteModel = mb.createSphere(0.24f, 0.24f, 0.24f, 6, 5, emissiveMat(0x63f58cFF, 0x2ec46bFF), attrs);
        shieldMoteModel = mb.createBox(0.20f, 0.20f, 0.20f, emissiveMat(0x6be8ffFF, 0x29b6f6FF), attrs);
    }

    private Material emissiveMat(int diffuseRgba, int emissiveRgba) {
        return new Material(
                ColorAttribute.createDiffuse(new Color(diffuseRgba)),
                ColorAttribute.createEmissive(new Color(emissiveRgba))
        );
    }

    public void spawnHitBurst(Vector3 origin, boolean critical) {
        int count = critical ? 18 : 11;
        Model model = critical ? critSparkModel : hitSparkModel;
        for (int i = 0; i < count; i++) {
            Particle p = new Particle(model);
            p.pos.set(origin.x, origin.y + 0.9f, origin.z);
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float speed = critical ? MathUtils.random(2.4f, 5.2f) : MathUtils.random(1.8f, 3.8f);
            p.vel.set(MathUtils.cos(angle) * speed, MathUtils.random(1.8f, 4.2f), MathUtils.sin(angle) * speed);
            p.maxLife = critical ? 0.52f : 0.38f;
            p.life = p.maxLife;
            p.startScale = critical ? 1.25f : 0.95f;
            p.gravity = 9.5f;
            active.add(p);
        }
    }

    public void spawnHealBurst(Vector3 origin) {
        for (int i = 0; i < 14; i++) {
            Particle p = new Particle(healMoteModel);
            float angle = (MathUtils.PI2 / 14f) * i;
            p.pos.set(origin.x + MathUtils.cos(angle) * 0.55f, origin.y + 0.3f, origin.z + MathUtils.sin(angle) * 0.55f);
            p.vel.set(MathUtils.cos(angle) * 0.35f, MathUtils.random(1.6f, 2.8f), MathUtils.sin(angle) * 0.35f);
            p.maxLife = 0.65f;
            p.life = p.maxLife;
            p.startScale = 1.0f;
            p.gravity = -0.4f;
            active.add(p);
        }
    }

    public void spawnShieldBurst(Vector3 origin) {
        for (int i = 0; i < 10; i++) {
            Particle p = new Particle(shieldMoteModel);
            float angle = (MathUtils.PI2 / 10f) * i;
            p.pos.set(origin.x + MathUtils.cos(angle) * 0.85f, origin.y + 0.85f, origin.z + MathUtils.sin(angle) * 0.85f);
            p.vel.set(MathUtils.cos(angle) * 0.6f, 0.8f, MathUtils.sin(angle) * 0.6f);
            p.maxLife = 0.45f;
            p.life = p.maxLife;
            p.startScale = 0.9f;
            p.gravity = 0.0f;
            active.add(p);
        }
    }

    public void update(float delta) {
        for (int i = active.size - 1; i >= 0; i--) {
            Particle p = active.get(i);
            p.life -= delta;
            if (p.life <= 0f) {
                active.removeIndex(i);
                continue;
            }
            p.vel.y -= p.gravity * delta;
            p.pos.mulAdd(p.vel, delta);
            float ratio = p.life / p.maxLife;
            float s = p.startScale * ratio;
            p.instance.transform
                    .idt()
                    .translate(p.pos)
                    .rotate(Vector3.Y, ratio * 220f)
                    .scale(s, s, s);
        }
    }

    public void render(ModelBatch batch, Environment env) {
        for (int i = 0; i < active.size; i++) {
            batch.render(active.get(i).instance, env);
        }
    }

    @Override
    public void dispose() {
        hitSparkModel.dispose();
        critSparkModel.dispose();
        healMoteModel.dispose();
        shieldMoteModel.dispose();
    }
}
