package dete.org.core.battle;

/**
 * Fases do combate não bloqueante.
 *
 * <p>A sessão só aceita o comando correspondente à fase atual. Isso evita que
 * a interface gráfica precise bloquear a render thread enquanto espera uma
 * escolha do jogador.</p>
 */
public enum BattlePhase {
    /** Aguardando {@code submit(UserAction)}. */
    WAITING_FOR_PLAYER,
    /** Inventário aberto; aguardando {@code selectItem(int)}. */
    CHOOSING_ITEM,
    /** Aguardando {@code executeEnemyTurn()}. */
    WAITING_FOR_ENEMY,
    /** Combate encerrado. */
    FINISHED
}
