package dete.org.gdx.battle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.gdx.audio.SoundEffects;
import dete.org.gdx.render.ArenaCameraController;
import dete.org.gdx.render.ArenaVfxSystem;
import dete.org.gdx.render.CharacterRig;
import dete.org.gdx.ui.FloatingTextLayer;
import dete.org.gdx.ui.HudOverlay;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Plays queued {@link BattleEvent} snapshots sequentially on the render thread,
 * driving character animations, 3D VFX bursts, camera shake, floating text,
 * audio cues, and HUD snapshots without blocking.
 */
public final class BattleTimelinePlayer {

    public interface ResultListener {
        void onBattleResultPresented(boolean victory, int rounds, double heroHp);
    }

    private final Queue<BattleEvent> eventQueue = new ArrayDeque<>();
    private final HudOverlay hud;
    private final FloatingTextLayer floatingText;
    private final ArenaCameraController camera;
    private final ArenaVfxSystem vfx;
    private final SoundEffects audio;
    private final ResultListener resultListener;

    private Player player;
    private Enemy enemy;
    private CharacterRig heroRig;
    private CharacterRig enemyRig;

    private BattleEvent activeEvent;
    private float eventTimer = 0f;
    private boolean impactTriggered = false;

    public BattleTimelinePlayer(
            HudOverlay hud,
            FloatingTextLayer floatingText,
            ArenaCameraController camera,
            ArenaVfxSystem vfx,
            SoundEffects audio,
            ResultListener resultListener
    ) {
        this.hud = hud;
        this.floatingText = floatingText;
        this.camera = camera;
        this.vfx = vfx;
        this.audio = audio;
        this.resultListener = resultListener;
    }

    public void bindBattle(Player player, Enemy enemy, CharacterRig heroRig, CharacterRig enemyRig) {
        this.player = player;
        this.enemy = enemy;
        this.heroRig = heroRig;
        this.enemyRig = enemyRig;
        this.eventQueue.clear();
        this.activeEvent = null;
        this.eventTimer = 0f;
        this.impactTriggered = false;
    }

    public void enqueue(BattleEvent event) {
        eventQueue.add(event);
    }

    public boolean isBusy() {
        return activeEvent != null || !eventQueue.isEmpty();
    }

    public void update(float delta, int currentRound) {
        if (activeEvent == null) {
            pollNextEvent(currentRound);
            return;
        }
        eventTimer += delta;
        if (activeEvent.type() == BattleEvent.Type.ATTACK && !impactTriggered && eventTimer >= 0.19f) {
            impactTriggered = true;
            triggerAttackImpact(activeEvent);
        }
        if (eventTimer >= activeEvent.duration()) {
            syncSnapshotToHud(activeEvent);
            activeEvent = null;
            pollNextEvent(currentRound);
        }
    }

    private void pollNextEvent(int currentRound) {
        boolean drainedLog = false;
        while (!eventQueue.isEmpty()) {
            BattleEvent next = eventQueue.poll();
            if (next.type() == BattleEvent.Type.LOG_ONLY) {
                hud.appendLog(next.logLine());
                drainedLog = true;
                continue;
            }
            activeEvent = next;
            eventTimer = 0f;
            impactTriggered = false;
            beginEventPlayback(next);
            return;
        }
        if (drainedLog && player != null && enemy != null) {
            hud.syncEntities(player, enemy, currentRound, "YOUR TURN");
        }
    }

    private void beginEventPlayback(BattleEvent e) {
        hud.appendLog(e.logLine());
        switch (e.type()) {
            case ATTACK -> {
                CharacterRig attacker = e.actorIsPlayer() ? heroRig : enemyRig;
                attacker.playAttack(e.duration());
                camera.nudgeFocusX(e.actorIsPlayer() ? 0.35f : -0.35f);
                hud.showTurn(e.roundSnapshot(), e.turnBanner());
            }
            case DEFEND -> {
                CharacterRig actor = e.actorIsPlayer() ? heroRig : enemyRig;
                actor.setDefending(true);
                vfx.spawnShieldBurst(actor.getHomePos());
                audio.play(SoundEffects.Cue.DEFEND);
                floatingText.spawn(topOf(actor), "GUARD -15%", new Color(0x6be8ffFF), false);
                syncSnapshotToHud(e);
            }
            case REGEN -> {
                enemyRig.playHeal(e.duration());
                vfx.spawnHealBurst(enemyRig.getHomePos());
                audio.play(SoundEffects.Cue.HEAL);
                String tag = String.format("+%.0f HP%s", e.amount(), e.critical() ? " CRIT!" : "");
                floatingText.spawn(topOf(enemyRig), tag, new Color(0x63f58cFF), e.critical());
                syncSnapshotToHud(e);
            }
            case ITEM_USE -> {
                heroRig.playHeal(e.duration());
                vfx.spawnHealBurst(heroRig.getHomePos());
                audio.play(SoundEffects.Cue.HEAL);
                floatingText.spawn(topOf(heroRig), String.format("+%.0f HP", e.amount()), new Color(0x63f58cFF), false);
                syncSnapshotToHud(e);
            }
            case VICTORY -> {
                enemyRig.playDefeated();
                audio.stopBattleMusic();
                audio.play(SoundEffects.Cue.VICTORY);
                syncSnapshotToHud(e);
                resultListener.onBattleResultPresented(true, e.roundSnapshot(), e.heroHpSnapshot());
            }
            case DEFEAT -> {
                heroRig.playDefeated();
                audio.stopBattleMusic();
                audio.play(SoundEffects.Cue.DEFEAT);
                syncSnapshotToHud(e);
                resultListener.onBattleResultPresented(false, e.roundSnapshot(), e.heroHpSnapshot());
            }
            case LOG_ONLY -> {}
        }
    }

    private void triggerAttackImpact(BattleEvent e) {
        CharacterRig target = e.actorIsPlayer() ? enemyRig : heroRig;
        target.playHit(0.32f, e.critical());
        target.setDefending(e.actorIsPlayer() ? e.enemyDefendingSnapshot() : e.heroDefendingSnapshot());
        vfx.spawnHitBurst(target.getHomePos(), e.critical());
        camera.addShake(e.critical() ? 0.85f : 0.42f);
        audio.play(e.critical() ? SoundEffects.Cue.CRIT : SoundEffects.Cue.HIT);

        String label = String.format("-%.0f%s", e.amount(), e.critical() ? " CRIT!" : "");
        Color color = e.critical() ? new Color(0xffd166FF) : new Color(0xff7864FF);
        floatingText.spawn(topOf(target), label, color, e.critical());
        syncSnapshotToHud(e);
    }

    private void syncSnapshotToHud(BattleEvent e) {
        if (heroRig != null) heroRig.setDefending(e.heroDefendingSnapshot());
        if (enemyRig != null) enemyRig.setDefending(e.enemyDefendingSnapshot());
        hud.syncEntities(player, enemy, e.roundSnapshot(), e.turnBanner());
    }

    private Vector3 topOf(CharacterRig rig) {
        Vector3 home = rig.getHomePos();
        return new Vector3(home.x, home.y + 1.85f, home.z);
    }
}
