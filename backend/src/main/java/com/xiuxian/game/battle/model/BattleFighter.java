package com.xiuxian.game.battle.model;

import java.util.List;

public record BattleFighter(
        String id,
        String name,
        String type,
        Long refId,
        String realm,
        Integer realmLevel,
        Integer hp,
        Integer maxHp,
        Integer mp,
        Integer maxMp,
        Integer attack,
        Integer defense,
        List<String> buffs
) {
    private static final int DEFAULT_BUFF_ROUNDS = 1;

    public BattleFighter withHpMp(int nextHp, int nextMp) {
        return new BattleFighter(id, name, type, refId, realm, realmLevel, nextHp, maxHp, nextMp, maxMp, attack, defense, buffs);
    }

    public BattleFighter withBuff(String buff) {
        return withBuff(buff, DEFAULT_BUFF_ROUNDS);
    }

    public BattleFighter withBuff(String buff, int rounds) {
        List<String> nextBuffs = new java.util.ArrayList<>(buffs);
        nextBuffs.removeIf(current -> current.equals(buff) || current.startsWith(buff + ":"));
        nextBuffs.add(buff + ":" + Math.max(1, rounds));
        return new BattleFighter(id, name, type, refId, realm, realmLevel, hp, maxHp, mp, maxMp, attack, defense, nextBuffs);
    }

    public boolean hasBuff(String buff) {
        return buffs.stream().anyMatch(current -> current.equals(buff) || current.startsWith(buff + ":"));
    }

    public BattleFighter withoutBuff(String buff) {
        List<String> nextBuffs = new java.util.ArrayList<>(buffs);
        nextBuffs.removeIf(current -> current.equals(buff) || current.startsWith(buff + ":"));
        return new BattleFighter(id, name, type, refId, realm, realmLevel, hp, maxHp, mp, maxMp, attack, defense, nextBuffs);
    }

    public BattleFighter tickBuffs() {
        List<String> nextBuffs = new java.util.ArrayList<>();
        for (String buff : buffs) {
            String[] parts = buff.split(":", 2);
            if (parts.length < 2) {
                continue;
            }
            int rounds;
            try {
                rounds = Integer.parseInt(parts[1]);
            } catch (NumberFormatException exception) {
                continue;
            }
            if (rounds > 1) {
                nextBuffs.add(parts[0] + ":" + (rounds - 1));
            }
        }
        return new BattleFighter(id, name, type, refId, realm, realmLevel, hp, maxHp, mp, maxMp, attack, defense, nextBuffs);
    }
}
