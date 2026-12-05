package dete.org.gdx.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.input.UserAction;

import java.util.function.Consumer;

/**
 * Clean Scene2D battle HUD overlaid after the ASCII pass: Hero and Enemy
 * status cards at top, turn banner in center, action buttons and combat log
 * anchored at bottom, plus Victory/Defeat result card.
 */
public final class HudOverlay extends Table {

    private static final int MAX_LOG_LINES = 36;

    private final Skin skin;
    private final Label heroNameLabel;
    private final Label heroHpLabel;
    private final Label heroStatusLabel;
    private final ProgressBar heroHpBar;

    private final Label roundLabel;
    private final Label turnLabel;
    private final Label shaderStatusLabel;

    private final Label enemyNameLabel;
    private final Label enemyHpLabel;
    private final Label enemyStatusLabel;
    private final ProgressBar enemyHpBar;

    private final TextButton attackBtn;
    private final TextButton defendBtn;
    private final TextButton inventoryBtn;
    private final Label logLabel;
    private final ScrollPane logScroll;

    private final Table resultCard;
    private final Label resultTitleLabel;
    private final Label resultSummaryLabel;

    private final Array<String> logLines = new Array<>();
    private double heroMaxHp = 1500.0;
    private double enemyMaxHp = 1500.0;

    public HudOverlay(
            Skin skin,
            Consumer<UserAction> onAction,
            Runnable onNextBattle,
            Runnable onBackToClasses
    ) {
        super(skin);
        this.skin = skin;
        setFillParent(true);
        pad(12f);

        Table heroCard = createUnitCard("panel");
        heroNameLabel = new Label("HERO", skin, "hero");
        heroHpBar = new ProgressBar(0f, 100f, 1f, false, skin, "hp-hero");
        heroHpLabel = new Label("HP: 0 / 0", skin, "small");
        heroStatusLabel = new Label("", skin, "guard");
        heroCard.add(heroNameLabel).left().row();
        heroCard.add(heroHpBar).growX().height(16f).padTop(4f).padBottom(4f).row();
        heroCard.add(heroHpLabel).left().row();
        heroCard.add(heroStatusLabel).left();

        Table centerCard = createUnitCard("panel");
        roundLabel = new Label("ROUND 1", skin, "title");
        turnLabel = new Label("PREPARE", skin, "small");
        shaderStatusLabel = new Label("ASCII: Classic", skin, "muted");
        centerCard.add(roundLabel).center().row();
        centerCard.add(turnLabel).center().padTop(2f).row();
        centerCard.add(shaderStatusLabel).center().padTop(2f);

        Table enemyCard = createUnitCard("panel");
        enemyNameLabel = new Label("ENEMY", skin, "enemy");
        enemyHpBar = new ProgressBar(0f, 100f, 1f, false, skin, "hp-enemy");
        enemyHpLabel = new Label("HP: 0 / 0", skin, "small");
        enemyStatusLabel = new Label("", skin, "guard");
        enemyCard.add(enemyNameLabel).right().row();
        enemyCard.add(enemyHpBar).growX().height(16f).padTop(4f).padBottom(4f).row();
        enemyCard.add(enemyHpLabel).right().row();
        enemyCard.add(enemyStatusLabel).right();

        Table topBar = new Table(skin);
        topBar.add(heroCard).width(350f).left();
        topBar.add(centerCard).expandX().minWidth(240f).center();
        topBar.add(enemyCard).width(350f).right();
        add(topBar).growX().top().row();

        resultCard = new Table(skin);
        resultCard.setBackground(skin.getDrawable("modal"));
        resultCard.pad(18f);
        resultCard.setVisible(false);
        resultTitleLabel = new Label("VICTORY!", skin, "title");
        resultSummaryLabel = new Label("", skin, "small");
        resultSummaryLabel.setWrap(true);
        TextButton nextBtn = new TextButton("[Enter] Next Fight", skin);
        nextBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onNextBattle.run();
            }
        });
        TextButton classBtn = new TextButton("[C] Change Class", skin, "compact");
        classBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onBackToClasses.run();
            }
        });
        resultCard.add(resultTitleLabel).colspan(2).center().padBottom(8f).row();
        resultCard.add(resultSummaryLabel).width(480f).colspan(2).center().padBottom(14f).row();
        resultCard.add(nextBtn).width(270f).height(42f).padRight(10f);
        resultCard.add(classBtn).width(200f).height(42f);
        add(resultCard).expand().center().row();

        Table bottomBar = new Table(skin);

        Table actionsPanel = createUnitCard("panel");
        attackBtn = actionButton("[1] Attack", UserAction.ATTACK, onAction);
        defendBtn = actionButton("[2] Defend", UserAction.DEFENCE, onAction);
        inventoryBtn = actionButton("[3] Items", UserAction.INVENTORY, onAction);
        actionsPanel.add(attackBtn).width(165f).height(46f).padRight(8f);
        actionsPanel.add(defendBtn).width(165f).height(46f).padRight(8f);
        actionsPanel.add(inventoryBtn).width(175f).height(46f);

        Table logPanel = createUnitCard("panel");
        logLabel = new Label("", skin, "small");
        logLabel.setWrap(true);
        logScroll = new ScrollPane(logLabel, skin);
        logScroll.setFadeScrollBars(false);
        logPanel.add(logScroll).grow().height(76f);

        bottomBar.add(actionsPanel).left().padRight(10f);
        bottomBar.add(logPanel).growX().height(98f);
        add(bottomBar).growX().bottom().row();

        Label hints = new Label(
                "[1-3] Action  [F2] Density  [F3] Raw/ASCII  [F4] Edges  [F5] Reload Shader  [M] Mute",
                skin, "muted"
        );
        add(hints).left().padTop(4f);
    }

    private Table createUnitCard(String bgKey) {
        Table t = new Table(skin);
        t.setBackground(skin.getDrawable(bgKey));
        t.pad(10f);
        return t;
    }

    private TextButton actionButton(String text, UserAction action, Consumer<UserAction> onAction) {
        TextButton btn = new TextButton(text, skin);
        btn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onAction.accept(action);
            }
        });
        return btn;
    }

    public void bindBattleStart(Player player, Enemy enemy) {
        this.heroMaxHp = player.getClasses().getPlayerStats().life();
        this.enemyMaxHp = enemy.getClasses().getEnemyStats().life();
        resultCard.setVisible(false);
        logLines.clear();
        logLabel.setText("");
        syncEntities(player, enemy, 1, "YOUR TURN");
    }

    public void syncEntities(Player player, Enemy enemy, int round, String turnText) {
        double pHp = player.getLife().getValue();
        double pScaleMax = Math.max(heroMaxHp, pHp);
        heroNameLabel.setText(player.getName() + " · " + player.getClasses().getName());
        heroHpBar.setRange(0f, (float) pScaleMax);
        heroHpBar.setValue((float) pHp);
        heroHpLabel.setText(String.format("HP: %.0f / %.0f  |  ATK %.0f",
                pHp, pScaleMax, player.getDamage().getValue()));
        heroStatusLabel.setText(player.hasEffect() ? "[GUARD -15%]" : " ");

        double eHp = enemy.getLife().getValue();
        double eScaleMax = Math.max(enemyMaxHp, eHp);
        enemyNameLabel.setText(enemy.getName() + " · " + enemy.getClasses().getName());
        enemyHpBar.setRange(0f, (float) eScaleMax);
        enemyHpBar.setValue((float) eHp);
        enemyHpLabel.setText(String.format("HP: %.0f / %.0f  |  ATK %.0f",
                eHp, eScaleMax, enemy.getDamage().getValue()));
        String regenTag = enemy.canRegenerate() ? "REGEN READY" : "REGEN CD:" + enemy.getRegenCooldown();
        String guardTag = enemy.hasEffect() ? "GUARD -15% | " : "";
        enemyStatusLabel.setText(guardTag + regenTag);

        showTurn(round, turnText);
    }

    public void showTurn(int round, String turnText) {
        roundLabel.setText("ROUND " + round);
        turnLabel.setText(turnText);
    }

    public void setActionsEnabled(boolean enabled) {
        attackBtn.setDisabled(!enabled);
        defendBtn.setDisabled(!enabled);
        inventoryBtn.setDisabled(!enabled);
    }

    public void setShaderStatus(String statusText) {
        shaderStatusLabel.setText(statusText);
    }

    public void appendLog(String line) {
        if (line == null || line.isBlank()) {
            return;
        }
        logLines.add(line);
        while (logLines.size > MAX_LOG_LINES) {
            logLines.removeIndex(0);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < logLines.size; i++) {
            if (i > 0) sb.append('\n');
            sb.append(logLines.get(i));
        }
        logLabel.setText(sb.toString());
        logScroll.layout();
        logScroll.setScrollPercentY(1f);
    }

    public void showResult(boolean victory, String enemyName, int rounds, double remainingHeroHp) {
        resultTitleLabel.setText(victory ? "VICTORY!" : "DEFEAT...");
        resultSummaryLabel.setText(victory
                ? String.format("Defeated %s in %d round(s). Remaining HP: %.0f", enemyName, rounds, remainingHeroHp)
                : String.format("%s defeated you on round %d.", enemyName, rounds));
        resultCard.setVisible(true);
    }
}
