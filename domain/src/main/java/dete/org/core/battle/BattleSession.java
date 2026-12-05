package dete.org.core.battle;

import dete.org.core.controller.ActionEnemyController;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.input.EnemyInput;
import dete.org.core.input.UserAction;
import dete.org.core.inventory.Inventory.InventorySlot;
import dete.org.core.presenters.CombatPresenter;
import dete.org.core.presenters.InventoryPresenter;
import dete.org.core.presenters.MenuPresenter;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Sessão de combate Java pura, não bloqueante e dirigida por comandos.
 *
 * <p>Ela mantém o turno e o estado do combate, mas não lê entrada, não dorme e
 * não conhece terminal nem libGDX. A camada de apresentação chama
 * {@link #start()}, consulta {@link #getPhase()} e envia um comando quando
 * houver um. Os presenters existentes continuam sendo a saída de apresentação.</p>
 *
 * <p>Uso típico:</p>
 * <pre>{@code
 * session.start();
 * while (!session.isFinished()) {
 *     switch (session.getPhase()) {
 *         case WAITING_FOR_PLAYER -> {
 *             UserAction action = pollAction();
 *             if (action != null) session.submit(action);
 *         }
 *         case CHOOSING_ITEM -> {
 *             Integer number = pollItemNumber();
 *             if (number != null) session.selectItem(number);
 *         }
 *         case WAITING_FOR_ENEMY -> session.executeEnemyTurn();
 *         case FINISHED -> { }
 *     }
 * }
 * }</pre>
 *
 * <p>A sessão não restaura os atributos do jogador ao terminar. Quem fecha a
 * batalha deve capturar o resultado e então chamar
 * {@link Player#resetToClassStats()} no momento adequado.</p>
 */
public final class BattleSession {

    private final Player player;
    private final Enemy enemy;
    private final MenuPresenter menuPresenter;
    private final ActionEnemyController actionEnemyController;
    private final PlayerTurn playerTurn;
    private final Supplier<EnemyInput.Action> enemyActionSupplier;

    private BattlePhase phase = BattlePhase.WAITING_FOR_PLAYER;
    private boolean started;
    private boolean victory;
    private int round = 1;

    public BattleSession(Player player,
                         Enemy enemy,
                         CombatPresenter combatPresenter,
                         MenuPresenter menuPresenter,
                         InventoryPresenter inventoryPresenter) {
        this(player, enemy, combatPresenter, menuPresenter, inventoryPresenter,
                new EnemyInput()::getRandomAction);
    }

    public BattleSession(Player player,
                         Enemy enemy,
                         CombatPresenter combatPresenter,
                         MenuPresenter menuPresenter,
                         InventoryPresenter inventoryPresenter,
                         Supplier<EnemyInput.Action> enemyActionSupplier) {
        this.player = Objects.requireNonNull(player, "O jogador não pode ser nulo.");
        this.enemy = Objects.requireNonNull(enemy, "O inimigo não pode ser nulo.");
        this.menuPresenter = Objects.requireNonNull(menuPresenter, "O MenuPresenter não pode ser nulo.");
        this.enemyActionSupplier = Objects.requireNonNull(enemyActionSupplier,
                "O fornecedor de ações do inimigo não pode ser nulo.");

        CombatPresenter checkedCombat = Objects.requireNonNull(combatPresenter,
                "O CombatPresenter não pode ser nulo.");
        InventoryPresenter checkedInventory = Objects.requireNonNull(inventoryPresenter,
                "O InventoryPresenter não pode ser nulo.");

        this.actionEnemyController = new ActionEnemyController(checkedCombat);
        this.playerTurn = new PlayerTurn(player, enemy, checkedCombat, checkedInventory, this.menuPresenter);
    }

    /** Inicia a batalha e apresenta a primeira rodada. Deve ser chamado uma única vez. */
    public void start() {
        if (started) {
            throw new IllegalStateException("A sessão de combate já foi iniciada.");
        }
        started = true;

        menuPresenter.presenterStart(player, enemy);

        if (player.isAlive() && enemy.isAlive()) {
            beginRound();
        } else {
            finishBattle();
        }
    }

    /**
     * Envia a ação do jogador. Só é válido em {@link BattlePhase#WAITING_FOR_PLAYER}.
     *
     * @return {@code true} se o turno foi consumido; {@code false} se o jogador
     *         voltou a escolher (inventário aberto, cancelado ou vazio)
     */
    public boolean submit(UserAction action) {
        requireStarted();
        requirePhase(BattlePhase.WAITING_FOR_PLAYER);
        Objects.requireNonNull(action, "A ação do jogador não pode ser nula.");

        PlayerTurn.Result result = switch (action) {
            case ATTACK -> playerTurn.attack();
            case DEFENCE -> playerTurn.defend();
            case INVENTORY -> playerTurn.openInventory();
            case INVALID -> playerTurn.invalidAction();
        };

        return apply(result);
    }

    /**
     * Seleciona um item do inventário aberto. Só é válido em
     * {@link BattlePhase#CHOOSING_ITEM}.
     *
     * @param number número do slot começando em 1; zero cancela
     * @return {@code true} se um item foi usado e o turno foi consumido
     */
    public boolean selectItem(int number) {
        requireStarted();
        requirePhase(BattlePhase.CHOOSING_ITEM);
        return apply(playerTurn.selectItem(number));
    }

    /** Executa o turno do inimigo e fecha a rodada. */
    public void executeEnemyTurn() {
        requireStarted();
        requirePhase(BattlePhase.WAITING_FOR_ENEMY);

        EnemyInput.Action action = Objects.requireNonNull(enemyActionSupplier.get(),
                "A ação sorteada para o inimigo não pode ser nula.");

        menuPresenter.presenterEnemyTurnHeader();
        actionEnemyController.execute(action, enemy, player);

        // Mantém a regra do Controller: o cooldown só avança após uma ação do
        // inimigo que não esteja disponível para regenerar.
        if (!enemy.canRegenerate()) {
            enemy.updateCooldowns();
        }

        round++;
        menuPresenter.presenterRoundEnd();

        if (!player.isAlive() || !enemy.isAlive()) {
            finishBattle();
        } else {
            beginRound();
        }
    }

    private boolean apply(PlayerTurn.Result result) {
        switch (result) {
            case CONSUMED -> phase = BattlePhase.WAITING_FOR_ENEMY;
            case RETURNED -> phase = BattlePhase.WAITING_FOR_PLAYER;
            case ITEM_CHOICE -> phase = BattlePhase.CHOOSING_ITEM;
            case FINISHED -> finishBattle();
        }

        return result == PlayerTurn.Result.CONSUMED || result == PlayerTurn.Result.FINISHED;
    }

    private void beginRound() {
        menuPresenter.presenterRoundHeader(round, player, enemy);
        menuPresenter.presenterHelpAction(player);
        phase = BattlePhase.WAITING_FOR_PLAYER;
    }

    private void finishBattle() {
        phase = BattlePhase.FINISHED;
        victory = player.isAlive();

        if (victory) {
            menuPresenter.presenterWin(enemy, round);
        } else {
            menuPresenter.presenterDefeat(enemy);
        }
    }

    private void requireStarted() {
        if (!started) {
            throw new IllegalStateException("A sessão de combate ainda não foi iniciada.");
        }
    }

    private void requirePhase(BattlePhase expected) {
        if (phase != expected) {
            throw new IllegalStateException("Fase atual " + phase + "; esperada " + expected + ".");
        }
    }

    public BattlePhase getPhase() {
        return phase;
    }

    public boolean isWaitingForPlayer() {
        return phase == BattlePhase.WAITING_FOR_PLAYER;
    }

    public boolean isChoosingItem() {
        return phase == BattlePhase.CHOOSING_ITEM;
    }

    public boolean isWaitingForEnemy() {
        return phase == BattlePhase.WAITING_FOR_ENEMY;
    }

    public boolean isFinished() {
        return phase == BattlePhase.FINISHED;
    }

    public boolean isVictory() {
        return phase == BattlePhase.FINISHED && victory;
    }

    public Player getPlayer() {
        return player;
    }

    public Enemy getEnemy() {
        return enemy;
    }

    public int getRound() {
        return round;
    }

    public List<InventorySlot> getInventorySlots() {
        return player.getInventorySlots();
    }
}
