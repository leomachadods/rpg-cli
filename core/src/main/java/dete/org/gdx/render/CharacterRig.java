package dete.org.gdx.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

/**
 * Animated procedural 3D character rig supporting idle breathing, attack lunges,
 * hit recoil flashes, guard stances, healing pulses, and defeat collapse.
 */
public final class CharacterRig implements Disposable {

    public enum AnimState {
        IDLE,
        ATTACK_LUNGE,
        HIT_RECOIL,
        HEAL_PULSE,
        DEFEATED
    }

    private final Model model;
    private final Model shieldRingModel;
    private final ModelInstance instance;
    private final ModelInstance shieldRingInstance;
    private final Material flashMaterial;

    private final Vector3 homePos = new Vector3();
    private final float facingYaw;
    private final float attackDirX;

    private final Node weaponArm;
    private final Node offhandArm;
    private final Node headNode;

    private AnimState animState = AnimState.IDLE;
    private float stateTime = 0f;
    private float stateDuration = 0.45f;
    private float idlePhase;
    private float flashTimer = 0f;
    private final Color flashColor = new Color(1f, 1f, 1f, 1f);
    private boolean defending = false;

    public CharacterRig(
            Model model,
            Model shieldRingModel,
            Material flashMaterial,
            Vector3 homePos,
            boolean faceRight
    ) {
        this.model = model;
        this.shieldRingModel = shieldRingModel;
        this.flashMaterial = flashMaterial;
        this.instance = new ModelInstance(model);
        this.shieldRingInstance = new ModelInstance(shieldRingModel);
        this.homePos.set(homePos);
        this.facingYaw = faceRight ? 90f : -90f;
        this.attackDirX = faceRight ? 1f : -1f;
        this.idlePhase = faceRight ? 0f : 1.7f;

        this.weaponArm = instance.getNode("weaponArm");
        this.offhandArm = instance.getNode("offhandArm");
        this.headNode = instance.getNode("head");
        update(0f);
    }

    public Vector3 getHomePos() {
        return homePos;
    }

    public void setDefending(boolean defending) {
        this.defending = defending;
    }

    public void playAttack(float duration) {
        animState = AnimState.ATTACK_LUNGE;
        stateTime = 0f;
        stateDuration = Math.max(0.25f, duration);
    }

    public void playHit(float duration, boolean critical) {
        animState = AnimState.HIT_RECOIL;
        stateTime = 0f;
        stateDuration = Math.max(0.25f, duration);
        flashTimer = critical ? 0.34f : 0.22f;
        flashColor.set(critical ? 1f : 0.95f, critical ? 0.85f : 0.35f, critical ? 0.25f : 0.25f, 1f);
    }

    public void playHeal(float duration) {
        animState = AnimState.HEAL_PULSE;
        stateTime = 0f;
        stateDuration = Math.max(0.35f, duration);
        flashTimer = 0.35f;
        flashColor.set(0.25f, 0.95f, 0.45f, 1f);
    }

    public void playDefeated() {
        animState = AnimState.DEFEATED;
        stateTime = 0f;
        stateDuration = 0.65f;
        defending = false;
    }

    public void resetIdle() {
        animState = AnimState.IDLE;
        stateTime = 0f;
        flashTimer = 0f;
        defending = false;
    }

    public void update(float delta) {
        idlePhase += delta * 2.6f;
        stateTime += delta;

        float offsetX = 0f;
        float offsetY = MathUtils.sin(idlePhase) * 0.035f;
        float tiltZ = 0f;
        float pitchX = 0f;
        float weaponSwing = MathUtils.sin(idlePhase * 0.8f) * 6f;
        float offhandRaise = defending ? -42f : MathUtils.cos(idlePhase * 0.8f) * 4f;

        if (animState == AnimState.ATTACK_LUNGE) {
            float p = MathUtils.clamp(stateTime / stateDuration, 0f, 1f);
            if (p < 0.25f) {
                float wind = p / 0.25f;
                offsetX = -attackDirX * 0.35f * wind;
                weaponSwing = 55f * wind;
            } else if (p < 0.60f) {
                float strike = (p - 0.25f) / 0.35f;
                offsetX = attackDirX * MathUtils.lerp(-0.35f, 2.35f, strike);
                offsetY += MathUtils.sin(strike * MathUtils.PI) * 0.32f;
                weaponSwing = MathUtils.lerp(55f, -95f, strike);
            } else {
                float ret = (p - 0.60f) / 0.40f;
                offsetX = attackDirX * MathUtils.lerp(2.35f, 0f, ret);
                weaponSwing = MathUtils.lerp(-95f, 0f, ret);
            }
            if (p >= 1f) {
                animState = AnimState.IDLE;
            }
        } else if (animState == AnimState.HIT_RECOIL) {
            float p = MathUtils.clamp(stateTime / stateDuration, 0f, 1f);
            float impulse = MathUtils.sin(p * MathUtils.PI);
            offsetX = -attackDirX * 0.45f * impulse;
            offsetY += 0.10f * impulse;
            pitchX = -22f * impulse;
            if (p >= 1f) {
                animState = AnimState.IDLE;
            }
        } else if (animState == AnimState.HEAL_PULSE) {
            float p = MathUtils.clamp(stateTime / stateDuration, 0f, 1f);
            offsetY += MathUtils.sin(p * MathUtils.PI) * 0.28f;
            offhandRaise = -65f * MathUtils.sin(p * MathUtils.PI);
            if (p >= 1f) {
                animState = AnimState.IDLE;
            }
        } else if (animState == AnimState.DEFEATED) {
            float p = MathUtils.clamp(stateTime / stateDuration, 0f, 1f);
            float ease = 1f - (1f - p) * (1f - p);
            tiltZ = 84f * ease;
            offsetY = -0.35f * ease;
        }

        instance.transform
                .idt()
                .translate(homePos.x + offsetX, homePos.y + offsetY, homePos.z)
                .rotate(Vector3.Y, facingYaw)
                .rotate(Vector3.X, pitchX)
                .rotate(Vector3.Z, tiltZ);

        if (weaponArm != null) {
            weaponArm.rotation.set(Vector3.X, weaponSwing);
        }
        if (offhandArm != null) {
            offhandArm.rotation.set(Vector3.X, offhandRaise);
        }
        if (headNode != null && animState != AnimState.DEFEATED) {
            headNode.rotation.set(Vector3.X, MathUtils.sin(idlePhase * 0.5f) * 3f);
        }
        instance.calculateTransforms();

        updateFlash(delta);
        updateShieldRing(offsetX);
    }

    private void updateFlash(float delta) {
        ColorAttribute emissive = (ColorAttribute) flashMaterial.get(ColorAttribute.Emissive);
        if (emissive == null) {
            return;
        }
        if (flashTimer > 0f) {
            flashTimer = Math.max(0f, flashTimer - delta);
            float intensity = MathUtils.clamp(flashTimer * 3.5f, 0f, 1f);
            emissive.color.set(
                    flashColor.r * intensity,
                    flashColor.g * intensity,
                    flashColor.b * intensity,
                    1f
            );
        } else {
            emissive.color.set(0f, 0f, 0f, 1f);
        }
    }

    private void updateShieldRing(float offsetX) {
        if (!defending) {
            return;
        }
        float pulse = 1.0f + 0.06f * MathUtils.sin(idlePhase * 2.2f);
        shieldRingInstance.transform
                .idt()
                .translate(homePos.x + offsetX, homePos.y + 0.72f, homePos.z)
                .rotate(Vector3.Y, idlePhase * 35f)
                .scale(pulse, 1f, pulse);
    }

    public void render(ModelBatch batch, Environment env) {
        batch.render(instance, env);
        if (defending) {
            batch.render(shieldRingInstance, env);
        }
    }

    @Override
    public void dispose() {
        model.dispose();
        shieldRingModel.dispose();
    }
}
