package dete.org.core.battle;

import dete.org.core.dto.AttackResult;
import dete.org.core.entity.Classes;
import dete.org.core.entity.Entity;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.inventory.Item;
import dete.org.core.presenters.CombatPresenter;
import dete.org.core.presenters.InventoryPresenter;
import dete.org.core.presenters.MenuPresenter;

import java.util.ArrayList;
import java.util.List;

/** Presenters de teste que só gravam a ordem dos eventos. */
final class RecordingPresenters implements CombatPresenter, MenuPresenter, InventoryPresenter {

    final List<String> events = new ArrayList<>();

    @Override
    public void presenterAttack(AttackResult result, Entity entity) {
        events.add("attack:" + entity.getName());
    }

    @Override
    public void presenterDefense(Entity entity) {
        events.add("defense");
    }

    @Override
    public void presenterEnemyRegeneration(Enemy enemy, double healed, boolean critical) {
        events.add("regen");
    }

    @Override
    public void presenterInvalidMessage() {
        events.add("invalid");
    }

    @Override
    public void presenterStart(Player player, Enemy enemy) {
        events.add("start");
    }

    @Override
    public void presenterRoundHeader(int rounds, Player player, Enemy enemy) {
        events.add("round:" + rounds);
    }

    @Override
    public void presenterRoundEnd() {
        events.add("roundEnd");
    }

    @Override
    public void presenterWin(Enemy enemy, int rounds) {
        events.add("win:" + rounds);
    }

    @Override
    public void presenterDefeat(Enemy enemy) {
        events.add("defeat");
    }

    @Override
    public void presenterHelpAction(Player player) {
        events.add("help");
    }

    @Override
    public void presenterEnemyTurnHeader() {
        events.add("enemyTurn");
    }

    @Override
    public void presenterShowProfile(Entity entity) {
        events.add("profile");
    }

    @Override
    public void presenterShowClasses(Classes[] classes) {
        events.add("classes");
    }

    @Override
    public void presenterBarDividerClasses() {
        events.add("classDivider");
    }

    @Override
    public void presenterAskClassNumber() {
        events.add("askClass");
    }

    @Override
    public void presenterOptionNumberInvalidClasses() {
        events.add("invalidClass");
    }

    @Override
    public void presenterShowClassSelected(Classes classes) {
        events.add("classSelected");
    }

    @Override
    public void presenterAskItemNumber() {
        events.add("askItem");
    }

    @Override
    public void presenterInventoryScreen(Player player) {
        events.add("inventory");
    }

    @Override
    public void presenterInvalidItem() {
        events.add("invalidItem");
    }

    @Override
    public void presenterItemUsed(Item item) {
        events.add("itemUsed");
    }

    @Override
    public void presenterNoItemsToUse() {
        events.add("noItems");
    }

    @Override
    public void presenterNotCanDropItem() {
        events.add("notCanDrop");
    }
}
