package dete.org.view.terminal;

import dete.org.core.battle.BattleSession;
import dete.org.core.input.PlayerInput;
import dete.org.core.presenters.CombatPresenter;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.input.UserAction;
import dete.org.core.presenters.InventoryPresenter;
import dete.org.core.presenters.MenuPresenter;

/**
 * Coordena o fluxo do combate no terminal.
 *
 * <p>Este controlador é apenas o adaptador bloqueante do terminal para a
 * {@link BattleSession} não bloqueante: ele lê a escolha do jogador e avança a
 * fase atual. As regras, o turno e a ordem dos presenters ficam na sessão.</p>
 */
public final class TerminalBattleController {

    private final PlayerInput input;
    private final CombatPresenter combatPresenter;
    private final MenuPresenter menuPresenter;
    private final InventoryPresenter inventoryPresenter;

    public TerminalBattleController(
            PlayerInput input,
            CombatPresenter combatPresenter,
            MenuPresenter menuPresenter,
            InventoryPresenter inventoryPresenter
    ) {
        this.input = input;
        this.combatPresenter = combatPresenter;
        this.menuPresenter = menuPresenter;
        this.inventoryPresenter = inventoryPresenter;
    }

    public void start(Player player, Enemy enemy) {
        BattleSession session = new BattleSession(
                player,
                enemy,
                combatPresenter,
                menuPresenter,
                inventoryPresenter
        );

        try {
            session.start();

            while (!session.isFinished()) {
                switch (session.getPhase()) {
                    case WAITING_FOR_PLAYER ->
                            session.submit(UserAction.getByCode(input.getCodeInt()));
                    case CHOOSING_ITEM ->
                            session.selectItem(input.getCodeInt());
                    case WAITING_FOR_ENEMY ->
                            session.executeEnemyTurn();
                    case FINISHED -> { }
                }
            }
        } finally {
            player.resetToClassStats();
        }
    }
}
