package dete.org.gdx.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

/**
 * Builds and renders the elevated orthographic 3D battle arena: stone platform,
 * mossy border, stylized foliage clusters, corner braziers, and duel pedestals.
 */
public final class ArenaScene implements Disposable {

    public static final Vector3 HERO_HOME = new Vector3(-3.0f, 0.16f, 0.35f);
    public static final Vector3 ENEMY_HOME = new Vector3(3.0f, 0.16f, 0.35f);

    private static final long ATTRS = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;

    private final Environment environment = new Environment();
    private final Array<Model> ownedModels = new Array<>();
    private final Array<ModelInstance> staticInstances = new Array<>();
    private final Array<ModelInstance> flameInstances = new Array<>();
    private final Array<Vector3> flameOrigins = new Array<>();

    private float animTime = 0f;

    public ArenaScene() {
        setupLighting();
        buildGeometry();
    }

    private void setupLighting() {
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.34f, 0.38f, 0.44f, 1f));
        environment.add(new DirectionalLight().set(0.95f, 0.90f, 0.80f, -0.55f, -0.85f, -0.45f));
        environment.add(new DirectionalLight().set(0.32f, 0.48f, 0.70f, 0.60f, -0.35f, 0.65f));
        environment.add(new PointLight().set(1.0f, 0.62f, 0.24f, -4.8f, 1.3f, -2.6f, 4.8f));
        environment.add(new PointLight().set(1.0f, 0.62f, 0.24f, 4.8f, 1.3f, -2.6f, 4.8f));
    }

    private void buildGeometry() {
        ModelBuilder mb = new ModelBuilder();

        addBox(mb, 22f, 0.4f, 16f, 0f, -0.22f, 0f, new Color(0x16241dFF));
        addBox(mb, 11.4f, 0.28f, 7.0f, 0f, 0.0f, 0f, new Color(0x4b5c66FF));
        addBox(mb, 10.6f, 0.10f, 6.2f, 0f, 0.12f, 0f, new Color(0x27323cFF));

        buildStoneTiles(mb);
        buildPedestal(mb, HERO_HOME.x, HERO_HOME.z, new Color(0x2f7f94FF), new Color(0x52bcd1FF));
        buildPedestal(mb, ENEMY_HOME.x, ENEMY_HOME.z, new Color(0x8e3b38FF), new Color(0xd66b52FF));
        buildPillars(mb);
        buildBraziers(mb);
        buildGrassClusters(mb);
    }

    private void buildStoneTiles(ModelBuilder mb) {
        Model lightTile = mb.createBox(1.22f, 0.04f, 1.10f, mat(new Color(0x364652FF)), ATTRS);
        Model darkTile = mb.createBox(1.22f, 0.04f, 1.10f, mat(new Color(0x2d3b46FF)), ATTRS);
        ownedModels.add(lightTile, darkTile);

        for (int gx = -3; gx <= 3; gx++) {
            for (int gz = -2; gz <= 2; gz++) {
                boolean even = ((gx + gz) & 1) == 0;
                ModelInstance tile = new ModelInstance(even ? lightTile : darkTile);
                tile.transform.setToTranslation(gx * 1.32f, 0.16f, gz * 1.15f);
                staticInstances.add(tile);
            }
        }
    }

    private void buildPedestal(ModelBuilder mb, float x, float z, Color baseCol, Color ringCol) {
        Model base = mb.createCylinder(2.15f, 0.08f, 2.15f, 18, mat(baseCol), ATTRS);
        Model inner = mb.createCylinder(1.70f, 0.10f, 1.70f, 18, mat(ringCol), ATTRS);
        ownedModels.add(base, inner);

        ModelInstance baseInst = new ModelInstance(base);
        baseInst.transform.setToTranslation(x, 0.17f, z);
        ModelInstance innerInst = new ModelInstance(inner);
        innerInst.transform.setToTranslation(x, 0.18f, z);
        staticInstances.add(baseInst, innerInst);
    }

    private void buildPillars(ModelBuilder mb) {
        Model shaft = mb.createBox(0.75f, 1.9f, 0.75f, mat(new Color(0x53646eFF)), ATTRS);
        Model cap = mb.createBox(0.95f, 0.24f, 0.95f, mat(new Color(0x6c7f8aFF)), ATTRS);
        ownedModels.add(shaft, cap);

        float[] xs = {-4.4f, -1.8f, 1.8f, 4.4f};
        for (float x : xs) {
            ModelInstance s = new ModelInstance(shaft);
            s.transform.setToTranslation(x, 1.05f, -3.55f);
            ModelInstance c = new ModelInstance(cap);
            c.transform.setToTranslation(x, 2.08f, -3.55f);
            staticInstances.add(s, c);
        }
    }

    private void buildBraziers(ModelBuilder mb) {
        Model stand = mb.createCylinder(0.62f, 0.65f, 0.62f, 8, mat(new Color(0x465159FF)), ATTRS);
        Model bowl = mb.createCylinder(0.78f, 0.20f, 0.78f, 8, mat(new Color(0x636e78FF)), ATTRS);
        Material flameMat = new Material(
                ColorAttribute.createDiffuse(new Color(0xff9e38FF)),
                ColorAttribute.createEmissive(new Color(0xff6b1aFF))
        );
        Model flame = mb.createCone(0.46f, 0.65f, 0.46f, 8, flameMat, ATTRS);
        ownedModels.add(stand, bowl, flame);

        float[][] corners = {{-4.8f, -2.6f}, {4.8f, -2.6f}, {-4.8f, 2.6f}, {4.8f, 2.6f}};
        for (float[] pos : corners) {
            ModelInstance s = new ModelInstance(stand);
            s.transform.setToTranslation(pos[0], 0.48f, pos[1]);
            ModelInstance b = new ModelInstance(bowl);
            b.transform.setToTranslation(pos[0], 0.85f, pos[1]);
            staticInstances.add(s, b);

            Vector3 origin = new Vector3(pos[0], 1.18f, pos[1]);
            ModelInstance f = new ModelInstance(flame);
            f.transform.setToTranslation(origin);
            flameInstances.add(f);
            flameOrigins.add(origin);
        }
    }

    private void buildGrassClusters(ModelBuilder mb) {
        Model bushMain = mb.createSphere(0.72f, 0.56f, 0.72f, 8, 6, mat(new Color(0x2e5e40FF)), ATTRS);
        Model bushTop = mb.createSphere(0.46f, 0.42f, 0.46f, 8, 6, mat(new Color(0x458555FF)), ATTRS);
        ownedModels.add(bushMain, bushTop);

        float[][] spots = {
                {-6.7f, -2.2f}, {-6.9f, 1.4f}, {-6.1f, 3.6f},
                {6.7f, -2.2f}, {6.9f, 1.4f}, {6.1f, 3.6f},
                {-2.9f, -4.4f}, {0.0f, -4.5f}, {2.9f, -4.4f}
        };
        for (float[] sp : spots) {
            ModelInstance m = new ModelInstance(bushMain);
            m.transform.setToTranslation(sp[0], 0.24f, sp[1]);
            ModelInstance t = new ModelInstance(bushTop);
            t.transform.setToTranslation(sp[0] + 0.14f, 0.42f, sp[1] - 0.10f);
            staticInstances.add(m, t);
        }
    }

    private void addBox(ModelBuilder mb, float w, float h, float d, float x, float y, float z, Color c) {
        Model model = mb.createBox(w, h, d, mat(c), ATTRS);
        ownedModels.add(model);
        ModelInstance inst = new ModelInstance(model);
        inst.transform.setToTranslation(x, y, z);
        staticInstances.add(inst);
    }

    private Material mat(Color c) {
        return new Material(ColorAttribute.createDiffuse(c));
    }

    public void update(float delta) {
        animTime += delta;
        for (int i = 0; i < flameInstances.size; i++) {
            Vector3 origin = flameOrigins.get(i);
            float flicker = 0.88f + 0.18f * MathUtils.sin(animTime * 9.0f + i * 1.7f);
            float sway = 0.04f * MathUtils.cos(animTime * 6.5f + i * 2.1f);
            flameInstances.get(i).transform
                    .idt()
                    .translate(origin.x + sway, origin.y + (flicker - 1f) * 0.12f, origin.z)
                    .scale(1f, flicker, 1f);
        }
    }

    public Environment getEnvironment() {
        return environment;
    }

    public void render(ModelBatch batch) {
        batch.render(staticInstances, environment);
        batch.render(flameInstances, environment);
    }

    @Override
    public void dispose() {
        for (Model model : ownedModels) {
            model.dispose();
        }
        ownedModels.clear();
    }
}
