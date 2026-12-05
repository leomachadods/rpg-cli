package dete.org.gdx.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import dete.org.core.battle.BattlePhase;
import dete.org.core.battle.BattleSession;
import dete.org.core.entity.Classes;
import dete.org.core.entity.configEntities.ConfigureEnemy;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.input.UserAction;
import dete.org.gdx.RpgGame;
import dete.org.gdx.audio.SoundEffects;
import dete.org.gdx.battle.BattleCoordinator;
import dete.org.gdx.battle.BattlePresentationAdapter;
import dete.org.gdx.battle.BattleTimelinePlayer;
import dete.org.gdx.render.ArenaCameraController;
import dete.org.gdx.render.ArenaVfxSystem;
import dete.org.gdx.render.ArenaRenderer;
import dete.org.gdx.render.AsciiShaderConfig;
import dete.org.gdx.ui.ClassSelectModal;
import dete.org.gdx.ui.FloatingTextLayer;
import dete.org.gdx.ui.HudOverlay;
import dete.org.gdx.ui.InventoryModal;

/**
 * Main graphical screen hosting the elevated orthographic 3D ASCII battle
 * arena, Hero (left) vs Enemy (right) rigs, post-processed FBO pipeline,
 * and crisp Scene2D HUD overlays.
 */
public final class ArenaScreen extends ScreenAdapter implements
        BattlePresentationAdapter.InventoryListener,
        BattleTimelinePlayer.ResultListener,
        ArenaHotkeyHandler.Host {

    enum ScreenMode { CLASS_SELECT, BATTLE, RESULT }

    private final RpgGame game;
    private final Player player;

    private final ArenaRenderer renderer;

    private final Stage uiStage;
    private final HudOverlay hudOverlay;
    private final InventoryModal inventoryModal;
    private final ClassSelectModal classSelectModal;

    private final BattlePresentationAdapter presentationAdapter;
    private final BattleCoordinator battleCoordinator;

    private ScreenMode screenMode = ScreenMode.CLASS_SELECT;
    private Enemy currentEnemy;

    public ArenaScreen(RpgGame game) {
        this.game = game;
        this.player = game.getPlayer();
        var camera = new ArenaCameraController();
        var effects = new ArenaVfxSystem();
        this.renderer = new ArenaRenderer(camera, effects);

        this.uiStage = new Stage(new ExtendViewport(1280f, 720f));
        FloatingTextLayer floatingText = new FloatingTextLayer(
                game.getSkin(), camera, uiStage.getViewport());
        this.hudOverlay = new HudOverlay(
                game.getSkin(), this::submitAction, this::startNewBattle, this::openClassSelect);
        this.inventoryModal = new InventoryModal(game.getSkin(), this::submitItemChoice);
        this.classSelectModal = new ClassSelectModal(
                game.getSkin(), player, this::previewClass, this::startNewBattle, () -> Gdx.app.exit());

        uiStage.addActor(floatingText);
        uiStage.addActor(hudOverlay);
        uiStage.addActor(inventoryModal);
        uiStage.addActor(classSelectModal);

        BattleTimelinePlayer timeline = new BattleTimelinePlayer(
                hudOverlay, floatingText, camera, effects, game.getAudio(), this);
        this.presentationAdapter = new BattlePresentationAdapter(timeline, this);
        this.battleCoordinator = new BattleCoordinator(presentationAdapter);
        setupPreviewArena();
        refreshShaderBadge();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(new InputMultiplexer(uiStage, new ArenaHotkeyHandler(this)));
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private void setupPreviewArena() {
        currentEnemy = ConfigureEnemy.createRandomEnemy();
        renderer.setHeroClass(player.getClasses());
        renderer.setEnemyClass(currentEnemy.getClasses());
        hudOverlay.bindBattleStart(player, currentEnemy);
        hudOverlay.setVisible(false);
        classSelectModal.setVisible(true);
        screenMode = ScreenMode.CLASS_SELECT;
    }

    @Override
    public void previewClass(Classes clazz) {
        game.getAudio().play(SoundEffects.Cue.MOVE);
        player.changeClass(clazz);
        renderer.setHeroClass(clazz);
        classSelectModal.updatePreview(player);
    }

    @Override
    public void startNewBattle() {
        game.getAudio().play(SoundEffects.Cue.CONFIRM);
        player.resetToClassStats();
        currentEnemy = ConfigureEnemy.createRandomEnemy();
        renderer.setHeroClass(player.getClasses());
        renderer.setEnemyClass(currentEnemy.getClasses());

        classSelectModal.setVisible(false);
        inventoryModal.setVisible(false);
        hudOverlay.setVisible(true);
        hudOverlay.bindBattleStart(player, currentEnemy);
        screenMode = ScreenMode.BATTLE;

        presentationAdapter.bindBattle(player, currentEnemy, renderer.hero(), renderer.enemy());
        BattleSession session = new BattleSession(
                player, currentEnemy, presentationAdapter, presentationAdapter, presentationAdapter);
        battleCoordinator.startSession(session);
        game.getAudio().startBattleMusic();
    }

    @Override
    public void openClassSelect() {
        game.getAudio().play(SoundEffects.Cue.CANCEL);
        game.getAudio().stopBattleMusic();
        player.resetToClassStats();
        hudOverlay.setVisible(false);
        inventoryModal.setVisible(false);
        renderer.setHeroClass(player.getClasses());
        classSelectModal.updatePreview(player);
        classSelectModal.setVisible(true);
        screenMode = ScreenMode.CLASS_SELECT;
    }

    @Override
    public void submitAction(UserAction action) {
        if (screenMode != ScreenMode.BATTLE || !battleCoordinator.canAcceptPlayerInput()) {
            return;
        }
        if (battleCoordinator.enqueueAction(action)) {
            game.getAudio().play(SoundEffects.Cue.CONFIRM);
        }
    }

    @Override
    public void submitItemChoice(int number) {
        if (screenMode != ScreenMode.BATTLE || battleCoordinator.getPhase() != BattlePhase.CHOOSING_ITEM) {
            return;
        }
        if (!battleCoordinator.enqueueItemNumber(number)) return;
        game.getAudio().play(number == 0 ? SoundEffects.Cue.CANCEL : SoundEffects.Cue.CONFIRM);
        if (number == 0) {
            inventoryModal.setVisible(false);
        }
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 0.05f);
        if (screenMode == ScreenMode.BATTLE) {
            battleCoordinator.update(dt);
            hudOverlay.setActionsEnabled(battleCoordinator.canAcceptPlayerInput());
        } else {
            hudOverlay.setActionsEnabled(false);
        }

        renderer.render(dt);
        uiStage.act(dt);
        uiStage.getViewport().apply();
        uiStage.draw();
    }

    @Override
    public void resize(int width, int height) {
        int backW = Gdx.graphics.getBackBufferWidth();
        int backH = Gdx.graphics.getBackBufferHeight();
        renderer.resize(backW, backH);
        uiStage.getViewport().update(width, height, true);
    }

    @Override public void onOpenInventoryRequested() {
        inventoryModal.refresh(player.getInventorySlots(), null);
        inventoryModal.setVisible(true);
    }

    @Override public void onInventoryClosed() { inventoryModal.setVisible(false); }

    @Override public void onBattleResultPresented(boolean victory, int rounds, double heroHp) {
        screenMode = ScreenMode.RESULT;
        inventoryModal.setVisible(false);
        hudOverlay.showResult(victory, currentEnemy.getName(), rounds, heroHp);
    }

    @Override public ScreenMode getScreenMode() { return screenMode; }
    @Override public BattlePhase getBattlePhase() { return battleCoordinator.getPhase(); }
    @Override public void cycleDensity() { renderer.ascii().getConfig().cycleDensity(); refreshShaderBadge(); }
    @Override public void toggleAscii() { renderer.ascii().getConfig().toggleAscii(); refreshShaderBadge(); }
    @Override public void toggleEdges() { renderer.ascii().getConfig().toggleEdges(); refreshShaderBadge(); }

    @Override public void reloadShader() {
        boolean ok = renderer.ascii().reloadShader();
        hudOverlay.appendLog(ok ? "ASCII shader reloaded." : "Shader reload failed (kept previous).");
    }

    @Override public void toggleMute() {
        boolean muted = game.getAudio().toggleMute();
        hudOverlay.appendLog(muted ? "Audio muted." : "Audio unmuted.");
    }

    private void refreshShaderBadge() {
        AsciiShaderConfig cfg = renderer.ascii().getConfig();
        hudOverlay.setShaderStatus(!cfg.isAsciiEnabled()
                ? "MODE: Raw 3D (F3)"
                : String.format("ASCII: %s%s", cfg.getPreset().label, cfg.isEdgesEnabled() ? " +Edges" : ""));
    }

    @Override
    public void dispose() {
        renderer.dispose();
        uiStage.dispose();
    }
}
