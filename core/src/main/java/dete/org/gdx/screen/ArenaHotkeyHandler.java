package dete.org.gdx.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import dete.org.core.battle.BattlePhase;
import dete.org.core.entity.Classes;
import dete.org.core.input.UserAction;

/**
 * Handles keyboard shortcuts for ASCII shader toggles, class selection,
 * turn combat actions, inventory slots, and result navigation.
 */
final class ArenaHotkeyHandler extends InputAdapter {

    interface Host {
        ArenaScreen.ScreenMode getScreenMode();
        BattlePhase getBattlePhase();
        void cycleDensity();
        void toggleAscii();
        void toggleEdges();
        void reloadShader();
        void toggleMute();
        void previewClass(Classes clazz);
        void startNewBattle();
        void openClassSelect();
        void submitAction(UserAction action);
        void submitItemChoice(int number);
    }

    private final Host host;

    ArenaHotkeyHandler(Host host) {
        this.host = host;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (handleGlobal(keycode)) {
            return true;
        }
        return switch (host.getScreenMode()) {
            case CLASS_SELECT -> handleClassSelect(keycode);
            case RESULT -> handleResult(keycode);
            case BATTLE -> handleBattle(keycode);
        };
    }

    private boolean handleGlobal(int keycode) {
        return switch (keycode) {
            case Input.Keys.F2 -> { host.cycleDensity(); yield true; }
            case Input.Keys.F3 -> { host.toggleAscii(); yield true; }
            case Input.Keys.F4 -> { host.toggleEdges(); yield true; }
            case Input.Keys.F5 -> { host.reloadShader(); yield true; }
            case Input.Keys.M -> { host.toggleMute(); yield true; }
            default -> false;
        };
    }

    private boolean handleClassSelect(int keycode) {
        Classes[] all = Classes.values();
        if (keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_5) {
            int idx = keycode - Input.Keys.NUM_1;
            if (idx < all.length) {
                host.previewClass(all[idx]);
                return true;
            }
        }
        if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
            host.startNewBattle();
            return true;
        }
        if (keycode == Input.Keys.ESCAPE) {
            Gdx.app.exit();
            return true;
        }
        return false;
    }

    private boolean handleResult(int keycode) {
        if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
            host.startNewBattle();
            return true;
        }
        if (keycode == Input.Keys.C || keycode == Input.Keys.ESCAPE) {
            host.openClassSelect();
            return true;
        }
        return false;
    }

    private boolean handleBattle(int keycode) {
        if (host.getBattlePhase() == BattlePhase.CHOOSING_ITEM) {
            if (keycode == Input.Keys.NUM_0 || keycode == Input.Keys.ESCAPE) {
                host.submitItemChoice(0);
                return true;
            }
            if (keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_8) {
                host.submitItemChoice(keycode - Input.Keys.NUM_0);
                return true;
            }
            return false;
        }
        return switch (keycode) {
            case Input.Keys.NUM_1, Input.Keys.A -> { host.submitAction(UserAction.ATTACK); yield true; }
            case Input.Keys.NUM_2, Input.Keys.D -> { host.submitAction(UserAction.DEFENCE); yield true; }
            case Input.Keys.NUM_3, Input.Keys.I -> { host.submitAction(UserAction.INVENTORY); yield true; }
            default -> false;
        };
    }
}
