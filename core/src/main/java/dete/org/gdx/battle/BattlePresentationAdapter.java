package dete.org.gdx.battle;

import dete.org.core.dto.AttackResult;
import dete.org.core.entity.Classes;
import dete.org.core.entity.Entity;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.inventory.Item;
import dete.org.core.presenters.CombatPresenter;
import dete.org.core.presenters.InventoryPresenter;
import dete.org.core.presenters.MenuPresenter;
import dete.org.gdx.render.CharacterRig;

/**
 * Implements the pure-domain presenter contracts without blocking the render
 * thread, capturing immutable snapshots for {@link BattleTimelinePlayer}.
 */
public final class BattlePresentationAdapter
        implements CombatPresenter, MenuPresenter, InventoryPresenter {

    public interface InventoryListener {
        void onOpenInventoryRequested();
        void onInventoryClosed();
    }

    private final BattleTimelinePlayer timeline;
    private final InventoryListener inventoryListener;

    private Player player;
    private Enemy enemy;
    private int currentRound = 1;
    private double lastHeroHp;
    private double lastEnemyHp;

    public BattlePresentationAdapter(BattleTimelinePlayer timeline, InventoryListener inventoryListener) {
        this.timeline = timeline;
        this.inventoryListener = inventoryListener;
    }

    public void bindBattle(Player player, Enemy enemy, CharacterRig heroRig, CharacterRig enemyRig) {
        this.player = player;
        this.enemy = enemy;
        this.currentRound = 1;
        this.timeline.bindBattle(player, enemy, heroRig, enemyRig);
    }

    public boolean isBusy() {
        return timeline.isBusy();
    }

    public void update(float delta) {
        timeline.update(delta, currentRound);
    }

    private BattleEvent snapshot(
            BattleEvent.Type type, boolean actorIsPlayer, double amount,
            boolean crit, float dur, String log, String banner
    ) {
        lastHeroHp = player.getLife().getValue();
        lastEnemyHp = enemy.getLife().getValue();
        return new BattleEvent(
                type, actorIsPlayer, amount, crit, dur, log, banner,
                lastHeroHp,
                player.hasEffect(),
                enemy.hasEffect(),
                currentRound
        );
    }

    @Override
    public void presenterAttack(AttackResult result, Entity entity) {
        boolean isHero = entity instanceof Player;
        String verb = result.critical() ? "CRITICAL HIT" : "attacks";
        String log = String.format("%s %s for %.1f dmg!", entity.getName(), verb, result.damage());
        String banner = isHero ? "HERO ATTACKS" : "ENEMY ATTACKS";
        timeline.enqueue(snapshot(
                BattleEvent.Type.ATTACK, isHero, result.damage(), result.critical(), 0.56f, log, banner));
    }

    @Override
    public void presenterDefense(Entity entity) {
        boolean isHero = entity instanceof Player;
        String log = entity.getName() + " raises guard (-15% next hit).";
        String banner = isHero ? "HERO DEFENDS" : "ENEMY DEFENDS";
        timeline.enqueue(snapshot(BattleEvent.Type.DEFEND, isHero, 0.0, false, 0.42f, log, banner));
    }

    @Override
    public void presenterEnemyRegeneration(Enemy enemy, double calculatedHealing, boolean critical) {
        double healed = enemy.getLife().getValue() - lastEnemyHp;
        String log = String.format("%s regenerates %.1f HP%s!",
                enemy.getName(), healed, critical ? " (CRITICAL!)" : "");
        timeline.enqueue(snapshot(
                BattleEvent.Type.REGEN, false, healed, critical, 0.52f, log, "ENEMY REGENERATES"));
    }

    @Override
    public void presenterInvalidMessage() {
        timeline.enqueue(snapshot(
                BattleEvent.Type.LOG_ONLY, true, 0.0, false, 0f, "Invalid action — turn lost!", "YOUR TURN"));
    }

    @Override
    public void presenterStart(Player player, Enemy enemy) {
        timeline.enqueue(snapshot(BattleEvent.Type.LOG_ONLY, true, 0, false, 0f,
                "Battle started: " + player.getName() + " vs " + enemy.getName() + " (" + enemy.getClasses().getName() + ")!",
                "YOUR TURN"));
    }

    @Override
    public void presenterRoundHeader(int rounds, Player player, Enemy enemy) {
        this.currentRound = rounds;
        timeline.enqueue(snapshot(BattleEvent.Type.LOG_ONLY, true, 0, false, 0f,
                "--- Round " + rounds + " ---", "YOUR TURN"));
    }

    @Override
    public void presenterRoundEnd() {}

    @Override
    public void presenterWin(Enemy enemy, int rounds) {
        timeline.enqueue(snapshot(BattleEvent.Type.VICTORY, true, 0, false, 0.70f,
                "Victory! " + enemy.getName() + " was defeated in " + rounds + " round(s)!",
                "VICTORY!"));
    }

    @Override
    public void presenterDefeat(Enemy enemy) {
        timeline.enqueue(snapshot(BattleEvent.Type.DEFEAT, false, 0, false, 0.70f,
                "Defeat! " + enemy.getName() + " overwhelmed you.",
                "DEFEAT"));
    }

    @Override
    public void presenterHelpAction(Player player) {}

    @Override
    public void presenterEnemyTurnHeader() {}

    @Override
    public void presenterShowProfile(Entity entity) {}

    @Override
    public void presenterShowClasses(Classes[] classes) {}

    @Override
    public void presenterBarDividerClasses() {}

    @Override
    public void presenterAskClassNumber() {}

    @Override
    public void presenterOptionNumberInvalidClasses() {}

    @Override
    public void presenterShowClassSelected(Classes classes) {}

    @Override
    public void presenterAskItemNumber() {
        inventoryListener.onOpenInventoryRequested();
    }

    @Override
    public void presenterInventoryScreen(Player player) {}

    @Override
    public void presenterInvalidItem() {
        inventoryListener.onInventoryClosed();
        timeline.enqueue(snapshot(BattleEvent.Type.LOG_ONLY, true, 0, false, 0f,
                "Invalid item slot selected.", "YOUR TURN"));
    }

    @Override
    public void presenterItemUsed(Item item) {
        inventoryListener.onInventoryClosed();
        double healed = player.getLife().getValue() - lastHeroHp;
        String log = String.format("Used %s (+%.0f HP).", item.getName(), healed);
        timeline.enqueue(snapshot(BattleEvent.Type.ITEM_USE, true, healed, false, 0.52f,
                log, "ITEM USED"));
    }

    @Override
    public void presenterNoItemsToUse() {
        inventoryListener.onInventoryClosed();
        timeline.enqueue(snapshot(BattleEvent.Type.LOG_ONLY, true, 0, false, 0f,
                "Backpack is empty! Choose another action.", "YOUR TURN"));
    }

    @Override
    public void presenterNotCanDropItem() {}
}
