package dete.org.gdx.battle;

/**
 * Immutable snapshot of a domain combat/menu event queued for timed visual,
 * particle, camera, and audio playback on the render thread.
 */
public record BattleEvent(
        Type type,
        boolean actorIsPlayer,
        double amount,
        boolean critical,
        float duration,
        String logLine,
        String turnBanner,
        double heroHpSnapshot,
        boolean heroDefendingSnapshot,
        boolean enemyDefendingSnapshot,
        int roundSnapshot
) {
    public enum Type {
        LOG_ONLY,
        ATTACK,
        DEFEND,
        REGEN,
        ITEM_USE,
        VICTORY,
        DEFEAT
    }
}
