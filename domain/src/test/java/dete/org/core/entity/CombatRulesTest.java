package dete.org.core.entity;

import dete.org.core.controller.Effect;
import dete.org.core.entity.entities.Enemy;
import dete.org.core.entity.entities.Player;
import dete.org.core.inventory.items.HealthPotion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatRulesTest {
    @Test
    void normalAndCriticalHitsUseTheSameBaseDamage() {
        var target = new Enemy(Classes.HUMAN, "Alvo");
        var normal = playerWithCriticalRoll(false).attack(target);
        var critical = playerWithCriticalRoll(true).attack(target);

        double baseDamage = Classes.HUMAN.getPlayerStats().damage();
        double multiplier = Classes.HUMAN.getPlayerStats().multiplier();
        assertEquals(baseDamage, normal.damage(), 0.001);
        assertEquals(baseDamage * multiplier, critical.damage(), 0.001);
        assertEquals(1500 - normal.damage() - critical.damage(), target.getLife().getValue(), 0.001);
    }

    @Test
    void defenseIsConsumedByTheNextHit() {
        var attacker = playerWithCriticalRoll(false);
        var target = new Enemy(Classes.HUMAN, "Alvo");
        target.applyEffect(new Effect("Postura Defensiva", 0.85));

        assertEquals(attacker.getDamage().getValue() * 0.85, attacker.attack(target).damage(), 0.001);
        assertFalse(target.hasEffect());
        assertEquals(attacker.getDamage().getValue(), attacker.attack(target).damage(), 0.001);
    }

    @Test
    void healingIsClampedToTheLifeLimit() {
        var player = playerWithCriticalRoll(false);
        player.setLife(2150);

        player.regeneration(80);

        assertEquals(2200.0, player.getLife().getValue());
    }

    @Test
    void fullInventoryRejectsAnAdditionWithoutPartiallyFillingTheLastStack() {
        var player = playerWithCriticalRoll(false);
        var potion = new HealthPotion(80);
        assertTrue(player.addItemToInventory(potion, 79));

        assertFalse(player.addItemToInventory(potion, 2));

        var slots = player.getInventorySlots();
        assertEquals(8, slots.size());
        assertEquals(10, slots.getFirst().getQuantity());
        assertEquals(9, slots.getLast().getQuantity());
    }

    @Test
    void resettingThePlayerRestoresClassStatsAndPreservesTheBackpack() {
        var player = playerWithCriticalRoll(false);
        player.setLife(35);
        player.triggerRegenCooldown();
        player.applyEffect(new Effect("Postura Defensiva", 0.85));
        player.addItemToInventory(new HealthPotion(80), 3);

        player.resetToClassStats();

        assertEquals(Classes.HUMAN.getPlayerStats().life(), player.getLife().getValue());
        assertTrue(player.canRegenerate());
        assertFalse(player.hasEffect());
        assertEquals(3, player.getInventorySlots().getFirst().getQuantity());
    }

    private Player playerWithCriticalRoll(boolean critical) {
        return new Player(Classes.HUMAN, "Herói") {
            @Override
            public boolean rollChanceMultiplier(int chance) {
                return critical;
            }
        };
    }
}
