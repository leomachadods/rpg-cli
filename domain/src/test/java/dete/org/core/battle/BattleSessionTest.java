package dete.org.core.battle;

import dete.org.core.entity.Classes;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.inventory.items.HealthPotion;
import dete.org.core.input.EnemyInput;
import dete.org.core.input.UserAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleSessionTest {

    private Player player;
    private Enemy enemy;
    private RecordingPresenters ui;
    private BattleSession session;

    @BeforeEach
    void setUp() {
        player = new Player(Classes.HUMAN, "Hero");
        enemy = new Enemy(Classes.HUMAN, "Foe");
        ui = new RecordingPresenters();
        session = new BattleSession(
                player,
                enemy,
                ui,
                ui,
                ui,
                () -> EnemyInput.Action.ATTACK
        );
    }

    @Test
    void startPresentsFirstRoundAndWaitsForPlayer() {
        session.start();

        assertEquals(BattlePhase.WAITING_FOR_PLAYER, session.getPhase());
        assertEquals(1, session.getRound());
        assertOrder(ui.events, "start", "round:1", "help");
    }

    @Test
    void attackThatKillsEnemyFinishesWithVictory() {
        enemy.setLife(1);
        session.start();

        assertTrue(session.submit(UserAction.ATTACK));
        assertTrue(session.isFinished());
        assertTrue(session.isVictory());
        assertOrder(ui.events, "attack:Hero", "win:1");
        assertFalse(ui.events.contains("enemyTurn"),
                "O inimigo não deve agir depois de derrotado.");
    }

    @Test
    void invalidActionConsumesTurnAndMovesToEnemy() {
        session.start();

        assertTrue(session.submit(UserAction.INVALID));
        assertEquals(BattlePhase.WAITING_FOR_ENEMY, session.getPhase());
        assertTrue(ui.events.contains("invalid"));
    }

    @Test
    void defenceCreatesEffectAndEnemyTurnAdvancesRound() {
        enemy.setDamage(100);
        session.start();

        assertTrue(session.submit(UserAction.DEFENCE));
        assertTrue(player.hasEffect());

        session.executeEnemyTurn();

        assertFalse(player.hasEffect());
        assertEquals(BattlePhase.WAITING_FOR_PLAYER, session.getPhase());
        assertEquals(2, session.getRound());
        assertOrder(ui.events, "defense", "enemyTurn", "attack:Foe",
                "roundEnd", "round:2", "help");
    }

    @Test
    void inventoryWithoutItemsStaysWaitingForPlayer() {
        session.start();

        assertFalse(session.submit(UserAction.INVENTORY));
        assertEquals(BattlePhase.WAITING_FOR_PLAYER, session.getPhase());
        assertOrder(ui.events, "noItems", "help");
    }

    @Test
    void inventorySelectionUsesItemAndConsumesTurn() {
        player.setLife(100);
        player.addItemToInventory(new HealthPotion(200), 2);
        session.start();
        session.submit(UserAction.INVENTORY);

        assertEquals(BattlePhase.CHOOSING_ITEM, session.getPhase());
        assertOrder(ui.events, "inventory", "askItem");

        assertTrue(session.selectItem(1));

        assertEquals(BattlePhase.WAITING_FOR_ENEMY, session.getPhase());
        assertEquals(1, player.getInventorySlots().getFirst().getQuantity());
        assertTrue(ui.events.contains("itemUsed"));
    }

    @Test
    void inventoryCancelReturnsToPlayerWithoutConsuming() {
        player.addItemToInventory(new HealthPotion(200), 2);
        session.start();
        session.submit(UserAction.INVENTORY);

        assertFalse(session.selectItem(0));

        assertEquals(BattlePhase.WAITING_FOR_PLAYER, session.getPhase());
        assertEquals(2, player.getInventorySlots().getFirst().getQuantity());
        assertTrue(ui.events.contains("help"));
        assertFalse(ui.events.contains("enemyTurn"),
                "Cancelar a mochila não pode consumir o turno.");
    }

    @Test
    void inventoryInvalidNumberReturnsToPlayer() {
        player.addItemToInventory(new HealthPotion(200), 2);
        session.start();
        session.submit(UserAction.INVENTORY);

        assertFalse(session.selectItem(9));

        assertEquals(BattlePhase.WAITING_FOR_PLAYER, session.getPhase());
        assertOrder(ui.events, "invalidItem", "help");
        assertEquals(2, player.getInventorySlots().getFirst().getQuantity());
    }

    @Test
    void enemyRegenerationStartsCooldownAndEndsRound() {
        session = sessionWithEnemyAction(EnemyInput.Action.REGENERATION);
        enemy.setLife(100);
        session.start();
        session.submit(UserAction.DEFENCE);

        session.executeEnemyTurn();

        assertTrue(enemy.getLife().getValue() > 100);
        assertEquals(3, enemy.getRegenCooldown());
        assertEquals(BattlePhase.WAITING_FOR_PLAYER, session.getPhase());
        assertTrue(ui.events.contains("regen"));
    }

    @Test
    void enemyRegenerationOnCooldownFallsBackToAttack() {
        session = sessionWithEnemyAction(EnemyInput.Action.REGENERATION);
        enemy.triggerRegenCooldown();
        session.start();
        session.submit(UserAction.DEFENCE);

        session.executeEnemyTurn();

        assertTrue(ui.events.contains("attack:Foe"));
        assertFalse(ui.events.contains("regen"));
    }

    @Test
    void playerDeathEndsWithDefeatAfterRoundEnd() {
        session = sessionWithEnemyAction(EnemyInput.Action.ATTACK);
        player.setLife(1);
        enemy.setDamage(10_000);
        session.start();
        session.submit(UserAction.DEFENCE);

        session.executeEnemyTurn();

        assertTrue(session.isFinished());
        assertFalse(session.isVictory());
        assertOrder(ui.events, "enemyTurn", "attack:Foe", "roundEnd", "defeat");
    }

    @Test
    void sessionDoesNotResetPlayerAutomatically() {
        enemy.setLife(1);
        player.setLife(500);
        session.start();

        session.submit(UserAction.ATTACK);

        assertEquals(500, player.getLife().getValue());
    }

    @Test
    void commandsInWrongPhaseAreRejected() {
        session.start();

        assertThrows(IllegalStateException.class, () -> session.executeEnemyTurn());
        assertThrows(IllegalStateException.class, () -> session.selectItem(1));
    }

    @Test
    void commandsBeforeStartAreRejected() {
        assertThrows(IllegalStateException.class, () -> session.submit(UserAction.ATTACK));
    }

    private BattleSession sessionWithEnemyAction(EnemyInput.Action action) {
        return new BattleSession(player, enemy, ui, ui, ui, () -> action);
    }

    private static void assertOrder(List<String> events, String... expected) {
        int position = -1;
        for (String event : expected) {
            int found = events.subList(position + 1, events.size()).indexOf(event);
            int next = found < 0 ? -1 : position + 1 + found;
            assertTrue(next > position,
                    "Evento '" + event + "' fora de ordem em " + events);
            position = next;
        }
    }
}
