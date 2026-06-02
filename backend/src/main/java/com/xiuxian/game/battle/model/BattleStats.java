package com.xiuxian.game.battle.model;

public record BattleStats(
        Integer damageDealt,
        Integer damageTaken,
        Integer healing,
        Integer mpCost,
        Integer keyRound,
        Integer maxRoundDamage
) {
    public static BattleStats empty() {
        return new BattleStats(0, 0, 0, 0, 1, 0);
    }

    public static BattleStats from(BattleStats stats) {
        return stats == null ? empty() : stats;
    }

    public BattleStats recordPlayerAction(int damage, int healed, int spentMp, int round) {
        int nextMaxRoundDamage = Math.max(maxRoundDamage(), damage);
        int nextKeyRound = damage > maxRoundDamage() ? round : keyRound();
        return new BattleStats(
                damageDealt() + Math.max(0, damage),
                damageTaken(),
                healing() + Math.max(0, healed),
                mpCost() + Math.max(0, spentMp),
                nextKeyRound,
                nextMaxRoundDamage
        );
    }

    public BattleStats recordNpcAction(int damage) {
        return new BattleStats(
                damageDealt(),
                damageTaken() + Math.max(0, damage),
                healing(),
                mpCost(),
                keyRound(),
                maxRoundDamage()
        );
    }

    @Override
    public Integer damageDealt() {
        return damageDealt == null ? 0 : damageDealt;
    }

    @Override
    public Integer damageTaken() {
        return damageTaken == null ? 0 : damageTaken;
    }

    @Override
    public Integer healing() {
        return healing == null ? 0 : healing;
    }

    @Override
    public Integer mpCost() {
        return mpCost == null ? 0 : mpCost;
    }

    @Override
    public Integer keyRound() {
        return keyRound == null ? 1 : keyRound;
    }

    @Override
    public Integer maxRoundDamage() {
        return maxRoundDamage == null ? 0 : maxRoundDamage;
    }
}
