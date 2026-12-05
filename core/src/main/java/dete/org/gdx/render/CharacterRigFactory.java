package dete.org.gdx.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.BoxShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.ConeShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import dete.org.core.entity.Classes;

/**
 * Builds distinct original 3D procedural character models for each {@link Classes}
 * value (Human, Wizard, Witch, Warrior, Berserk) with class-specific silhouettes,
 * weapons, and headgear.
 */
public final class CharacterRigFactory {

    private static final long ATTRS = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;

    private record Palette(Color primary, Color accent, Color skin, Color metal, Color glow) {}

    private CharacterRigFactory() {}

    public static CharacterRig create(Classes clazz, Vector3 homePos, boolean faceRight) {
        Palette palette = paletteFor(clazz, faceRight);
        Material bodyMat = new Material(
                ColorAttribute.createDiffuse(palette.primary),
                ColorAttribute.createEmissive(0f, 0f, 0f, 1f)
        );
        Material accentMat = new Material(ColorAttribute.createDiffuse(palette.accent));
        Material skinMat = new Material(ColorAttribute.createDiffuse(palette.skin));
        Material metalMat = new Material(ColorAttribute.createDiffuse(palette.metal));
        Material glowMat = new Material(
                ColorAttribute.createDiffuse(palette.glow),
                ColorAttribute.createEmissive(palette.glow)
        );
        Material shadowMat = new Material(ColorAttribute.createDiffuse(new Color(0x0c1118FF)));

        ModelBuilder mb = new ModelBuilder();
        Matrix4 xform = new Matrix4();
        mb.begin();

        buildTorsoAndLegs(mb, xform, clazz, bodyMat, accentMat, shadowMat);
        buildHeadAndHat(mb, xform, clazz, skinMat, accentMat, metalMat, glowMat);
        buildWeaponArm(mb, xform, clazz, bodyMat, metalMat, accentMat, glowMat);
        buildOffhandArm(mb, xform, clazz, bodyMat, metalMat, glowMat);

        Model model = mb.end();
        Model shieldRing = mb.createCylinder(
                1.55f, 0.08f, 1.55f, 8,
                new Material(
                        ColorAttribute.createDiffuse(new Color(0x4be3ffFF)),
                        ColorAttribute.createEmissive(new Color(0x1e88e5FF))
                ),
                ATTRS
        );
        return new CharacterRig(model, shieldRing, bodyMat, homePos, faceRight);
    }

    private static void buildTorsoAndLegs(
            ModelBuilder mb, Matrix4 xform, Classes clazz,
            Material bodyMat, Material accentMat, Material shadowMat
    ) {
        Node body = mb.node();
        body.id = "body";

        partBox(mb, xform, "shadow", shadowMat, 0f, 0.02f, 0f, 1.05f, 0.04f, 1.05f);
        partBox(mb, xform, "legL", accentMat, -0.18f, 0.24f, 0f, 0.20f, 0.44f, 0.22f);
        partBox(mb, xform, "legR", accentMat, 0.18f, 0.24f, 0f, 0.20f, 0.44f, 0.22f);

        float torsoWidth = (clazz == Classes.WARRIOR || clazz == Classes.BERSEKER) ? 0.68f : 0.56f;
        partBox(mb, xform, "torso", bodyMat, 0f, 0.76f, 0f, torsoWidth, 0.64f, 0.36f);
        partBox(mb, xform, "belt", accentMat, 0f, 0.54f, 0f, torsoWidth + 0.04f, 0.10f, 0.40f);

        if (clazz == Classes.WARRIOR || clazz == Classes.BERSEKER) {
            partBox(mb, xform, "pauldronL", accentMat, -0.44f, 1.00f, 0f, 0.26f, 0.22f, 0.36f);
            partBox(mb, xform, "pauldronR", accentMat, 0.44f, 1.00f, 0f, 0.26f, 0.22f, 0.36f);
        }
    }

    private static void buildHeadAndHat(
            ModelBuilder mb, Matrix4 xform, Classes clazz,
            Material skinMat, Material accentMat, Material metalMat, Material glowMat
    ) {
        Node head = mb.node();
        head.id = "head";
        head.translation.set(0f, 1.28f, 0f);

        partBox(mb, xform, "skull", skinMat, 0f, 0f, 0f, 0.44f, 0.44f, 0.42f);
        partBox(mb, xform, "eyes", glowMat, 0f, 0.03f, 0.22f, 0.28f, 0.08f, 0.04f);

        switch (clazz) {
            case HUMAN -> partBox(mb, xform, "hair", accentMat, 0f, 0.24f, -0.02f, 0.48f, 0.14f, 0.46f);
            case WIZARD -> {
                partCylinder(mb, xform, "hatBrim", accentMat, 0f, 0.24f, 0f, 0.80f, 0.06f, 0.80f, 10);
                partCone(mb, xform, "hatCone", accentMat, 0f, 0.56f, 0f, 0.48f, 0.62f, 0.48f, 10);
            }
            case WITCH -> {
                partCylinder(mb, xform, "hatBrim", accentMat, 0f, 0.24f, 0f, 0.92f, 0.05f, 0.92f, 10);
                partCone(mb, xform, "hatCone", accentMat, 0f, 0.54f, -0.04f, 0.42f, 0.58f, 0.42f, 10);
            }
            case WARRIOR -> {
                partBox(mb, xform, "helm", metalMat, 0f, 0.12f, 0f, 0.50f, 0.34f, 0.48f);
                partBox(mb, xform, "crest", accentMat, 0f, 0.34f, -0.04f, 0.10f, 0.18f, 0.46f);
            }
            case BERSEKER -> {
                partBox(mb, xform, "helm", metalMat, 0f, 0.16f, 0f, 0.48f, 0.22f, 0.46f);
                partCone(mb, xform, "hornL", accentMat, -0.32f, 0.28f, 0f, 0.14f, 0.36f, 0.14f, 6);
                partCone(mb, xform, "hornR", accentMat, 0.32f, 0.28f, 0f, 0.14f, 0.36f, 0.14f, 6);
            }
        }
    }

    private static void buildWeaponArm(
            ModelBuilder mb, Matrix4 xform, Classes clazz,
            Material bodyMat, Material metalMat, Material accentMat, Material glowMat
    ) {
        Node arm = mb.node();
        arm.id = "weaponArm";
        arm.translation.set(-0.44f, 0.96f, 0f);

        partBox(mb, xform, "armR", bodyMat, 0f, -0.22f, 0.08f, 0.18f, 0.46f, 0.18f);

        switch (clazz) {
            case HUMAN -> {
                partBox(mb, xform, "hilt", accentMat, 0f, -0.42f, 0.24f, 0.08f, 0.08f, 0.26f);
                partBox(mb, xform, "blade", metalMat, 0f, -0.38f, 0.64f, 0.07f, 0.12f, 0.72f);
            }
            case WIZARD -> {
                partBox(mb, xform, "staff", accentMat, 0f, -0.10f, 0.36f, 0.09f, 1.35f, 0.09f);
                partBox(mb, xform, "gem", glowMat, 0f, 0.62f, 0.36f, 0.24f, 0.24f, 0.24f);
            }
            case WITCH -> {
                partBox(mb, xform, "wand", accentMat, 0f, -0.26f, 0.44f, 0.07f, 0.08f, 0.85f);
                partBox(mb, xform, "tip", glowMat, 0f, -0.26f, 0.88f, 0.18f, 0.18f, 0.18f);
            }
            case WARRIOR -> {
                partBox(mb, xform, "guard", accentMat, 0f, -0.40f, 0.26f, 0.26f, 0.08f, 0.08f);
                partBox(mb, xform, "broadsword", metalMat, 0f, -0.36f, 0.78f, 0.10f, 0.16f, 0.96f);
            }
            case BERSEKER -> {
                partBox(mb, xform, "haft", accentMat, 0f, -0.26f, 0.56f, 0.10f, 0.10f, 1.05f);
                partBox(mb, xform, "axeHead", metalMat, 0f, -0.26f, 0.92f, 0.42f, 0.34f, 0.18f);
            }
        }
    }

    private static void buildOffhandArm(
            ModelBuilder mb, Matrix4 xform, Classes clazz,
            Material bodyMat, Material metalMat, Material glowMat
    ) {
        Node arm = mb.node();
        arm.id = "offhandArm";
        arm.translation.set(0.44f, 0.96f, 0f);

        partBox(mb, xform, "armL", bodyMat, 0f, -0.22f, 0.08f, 0.18f, 0.46f, 0.18f);

        if (clazz == Classes.WARRIOR || clazz == Classes.HUMAN) {
            float size = (clazz == Classes.WARRIOR) ? 0.54f : 0.40f;
            partBox(mb, xform, "shield", metalMat, 0.10f, -0.24f, 0.26f, 0.10f, size, size * 0.85f);
        } else if (clazz == Classes.WIZARD || clazz == Classes.WITCH) {
            partBox(mb, xform, "orb", glowMat, 0.06f, -0.36f, 0.32f, 0.20f, 0.20f, 0.20f);
        }
    }

    private static void partBox(
            ModelBuilder mb, Matrix4 xform, String name, Material mat,
            float x, float y, float z, float w, float h, float d
    ) {
        MeshPartBuilder mpb = mb.part(name, GL20.GL_TRIANGLES, ATTRS, mat);
        mpb.setVertexTransform(xform.setToTranslation(x, y, z));
        BoxShapeBuilder.build(mpb, w, h, d);
    }

    private static void partCone(
            ModelBuilder mb, Matrix4 xform, String name, Material mat,
            float x, float y, float z, float w, float h, float d, int div
    ) {
        MeshPartBuilder mpb = mb.part(name, GL20.GL_TRIANGLES, ATTRS, mat);
        mpb.setVertexTransform(xform.setToTranslation(x, y, z));
        ConeShapeBuilder.build(mpb, w, h, d, div);
    }

    private static void partCylinder(
            ModelBuilder mb, Matrix4 xform, String name, Material mat,
            float x, float y, float z, float w, float h, float d, int div
    ) {
        MeshPartBuilder mpb = mb.part(name, GL20.GL_TRIANGLES, ATTRS, mat);
        mpb.setVertexTransform(xform.setToTranslation(x, y, z));
        CylinderShapeBuilder.build(mpb, w, h, d, div);
    }

    private static Palette paletteFor(Classes clazz, boolean isHero) {
        Color skin = isHero ? new Color(0xf0c9a0FF) : new Color(0xc9b4a8FF);
        Color metal = new Color(0xc7d5e0FF);
        return switch (clazz) {
            case HUMAN -> isHero
                    ? new Palette(new Color(0x3a9bd5FF), new Color(0x7c5032FF), skin, metal, new Color(0x88f0ffFF))
                    : new Palette(new Color(0xb55347FF), new Color(0x5a3a2eFF), skin, metal, new Color(0xff8070FF));
            case WIZARD -> isHero
                    ? new Palette(new Color(0x4b5be0FF), new Color(0x2e3588FF), skin, metal, new Color(0x74e8ffFF))
                    : new Palette(new Color(0x8a3ab9FF), new Color(0x4a1d6bFF), skin, metal, new Color(0xff6ee6FF));
            case WITCH -> isHero
                    ? new Palette(new Color(0x389c78FF), new Color(0x5e347aFF), skin, metal, new Color(0x84ff9eFF))
                    : new Palette(new Color(0x7d3c68FF), new Color(0x36203aFF), skin, metal, new Color(0xc6ff6bFF));
            case WARRIOR -> isHero
                    ? new Palette(new Color(0x5282adFF), new Color(0xd6a642FF), skin, metal, new Color(0xffe484FF))
                    : new Palette(new Color(0x9c3232FF), new Color(0x474f59FF), skin, metal, new Color(0xff6b4aFF));
            case BERSEKER -> isHero
                    ? new Palette(new Color(0xd16136FF), new Color(0x733a27FF), skin, new Color(0xe0b26bFF), new Color(0xffae42FF))
                    : new Palette(new Color(0xa82828FF), new Color(0x472323FF), skin, new Color(0xd6895eFF), new Color(0xff4a36FF));
        };
    }
}
