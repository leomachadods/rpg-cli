package dete.org.core.battle;

import dete.org.core.controller.Effect;
import dete.org.core.dto.AttackResult;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.inventory.Inventory.InventorySlot;
import dete.org.core.inventory.Item;
import dete.org.core.presenters.CombatPresenter;
import dete.org.core.presenters.InventoryPresenter;
import dete.org.core.presenters.MenuPresenter;

import java.util.List;

/**
 * Resolve as ações do turno do jogador, sem ler entrada.
 *
 * <p>As regras continuam nas entidades e no inventário. Esta classe apenas
 * escolhe o que apresentar e informa à {@link BattleSession} o que fazer em
 * seguida.</p>
 */
final class PlayerTurn {

    enum Result {
        /** Ação válida; o turno passa para o inimigo. */
        CONSUMED,
        /** Nada foi gasto; a sessão volta a esperar o jogador. */
        RETURNED,
        /** Inventário aberto; a sessão espera a escolha de um item. */
        ITEM_CHOICE,
        /** A batalha terminou durante a ação. */
        FINISHED
    }

    private final Player player;
    private final Enemy enemy;
    private final CombatPresenter combatPresenter;
    private final InventoryPresenter inventoryPresenter;
    private final MenuPresenter menuPresenter;

    PlayerTurn(Player player,
               Enemy enemy,
               CombatPresenter combatPresenter,
               InventoryPresenter inventoryPresenter,
               MenuPresenter menuPresenter) {
        this.player = player;
        this.enemy = enemy;
        this.combatPresenter = combatPresenter;
        this.inventoryPresenter = inventoryPresenter;
        this.menuPresenter = menuPresenter;
    }

    Result attack() {
        AttackResult result = player.attack(enemy);
        combatPresenter.presenterAttack(result, player);
        return finishTurnIfDefeated();
    }

    Result defend() {
        player.applyEffect(new Effect("Postura Defensiva", 0.85));
        combatPresenter.presenterDefense(player);
        return Result.CONSUMED;
    }

    Result openInventory() {
        List<InventorySlot> slots = player.getInventorySlots();

        if (slots.isEmpty()) {
            inventoryPresenter.presenterNoItemsToUse();
            return returnToPlayer();
        }

        inventoryPresenter.presenterInventoryScreen(player);
        inventoryPresenter.presenterAskItemNumber();
        return Result.ITEM_CHOICE;
    }

    Result selectItem(int number) {
        List<InventorySlot> slots = player.getInventorySlots();

        if (number == 0) {
            return returnToPlayer();
        }

        if (number < 1 || number > slots.size()) {
            inventoryPresenter.presenterInvalidItem();
            return returnToPlayer();
        }

        Item item = slots.get(number - 1).getItem();

        if (!player.useItem(item)) {
            inventoryPresenter.presenterInvalidItem();
            return returnToPlayer();
        }

        inventoryPresenter.presenterItemUsed(item);
        return finishTurnIfDefeated();
    }

    Result invalidAction() {
        combatPresenter.presenterInvalidMessage();
        return Result.CONSUMED;
    }

    private Result finishTurnIfDefeated() {
        if (!player.isAlive() || !enemy.isAlive()) {
            return Result.FINISHED;
        }
        return Result.CONSUMED;
    }

    private Result returnToPlayer() {
        menuPresenter.presenterHelpAction(player);
        return Result.RETURNED;
    }
}
