package dete.org.gdx.battle;

import dete.org.core.battle.BattlePhase;
import dete.org.core.battle.BattleSession;
import dete.org.core.input.UserAction;

/**
 * Coordinates the non-blocking {@link BattleSession} with queued UI commands
 * and the timed {@link BattlePresentationAdapter} on the render thread.
 */
public final class BattleCoordinator {

    private UserAction pendingAction;
    private Integer pendingItemNumber;

    private BattleSession session;
    private final BattlePresentationAdapter presentation;

    public BattleCoordinator(BattlePresentationAdapter presentation) {
        this.presentation = presentation;
    }

    public void startSession(BattleSession session) {
        this.session = session;
        this.pendingAction = null;
        this.pendingItemNumber = null;
        this.session.start();
    }

    public boolean enqueueAction(UserAction action) {
        if (!canAcceptPlayerInput() || pendingAction != null) return false;
        pendingAction = action;
        return true;
    }

    public boolean enqueueItemNumber(int number) {
        if (getPhase() != BattlePhase.CHOOSING_ITEM || presentation.isBusy() || pendingItemNumber != null) {
            return false;
        }
        pendingItemNumber = number;
        return true;
    }

    public void update(float delta) {
        presentation.update(delta);
        if (session == null || presentation.isBusy()) {
            return;
        }

        switch (session.getPhase()) {
            case WAITING_FOR_PLAYER -> {
                UserAction action = pendingAction;
                pendingAction = null;
                if (action != null) {
                    session.submit(action);
                }
            }
            case CHOOSING_ITEM -> {
                Integer slot = pendingItemNumber;
                pendingItemNumber = null;
                if (slot != null) {
                    session.selectItem(slot);
                }
            }
            case WAITING_FOR_ENEMY -> session.executeEnemyTurn();
            case FINISHED -> {
                // Result card stays displayed until player starts next battle or changes class.
            }
        }
    }

    public boolean canAcceptPlayerInput() {
        return session != null
                && !presentation.isBusy()
                && session.getPhase() == BattlePhase.WAITING_FOR_PLAYER;
    }

    public BattlePhase getPhase() {
        return session != null ? session.getPhase() : BattlePhase.FINISHED;
    }
}
