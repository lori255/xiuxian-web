package com.xiuxian.game.battle.model;

import java.util.List;
import java.util.OptionalInt;

public record BattleFighter(
        String id,
        String name,
        String type,
        Long refId,
        String spiritRoot,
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
        return new BattleFighter(id, name, type, refId, spiritRoot, realm, realmLevel, nextHp, maxHp, nextMp, maxMp, attack, defense, buffs);
    }

    public BattleFighter withBuff(String buff) {
        return withBuff(buff, DEFAULT_BUFF_ROUNDS);
    }

    public BattleFighter withBuff(String buff, int rounds) {
        return withBuff(buff, rounds, null);
    }

    public BattleFighter withBuff(String buff, int rounds, Integer magnitude) {
        List<String> nextBuffs = new java.util.ArrayList<>(buffs);
        nextBuffs.removeIf(current -> current.equals(buff) || current.startsWith(buff + ":"));
        String nextBuff = buff + ":" + Math.max(1, rounds);
        if (magnitude != null) {
            nextBuff += ":" + magnitude;
        }
        nextBuffs.add(nextBuff);
        return new BattleFighter(id, name, type, refId, spiritRoot, realm, realmLevel, hp, maxHp, mp, maxMp, attack, defense, nextBuffs);
    }

    public boolean hasBuff(String buff) {
        return buffs.stream().anyMatch(current -> current.equals(buff) || current.startsWith(buff + ":"));
    }

    public OptionalInt buffMagnitude(String buff) {
        for (String current : buffs) {
            if (!current.startsWith(buff + ":")) {
                continue;
            }
            String[] parts = current.split(":", 3);
            if (parts.length < 3) {
                return OptionalInt.empty();
            }
            try {
                return OptionalInt.of(Integer.parseInt(parts[2]));
            } catch (NumberFormatException exception) {
                return OptionalInt.empty();
            }
        }
        return OptionalInt.empty();
    }

    public BattleFighter withoutBuff(String buff) {
        List<String> nextBuffs = new java.util.ArrayList<>(buffs);
        nextBuffs.removeIf(current -> current.equals(buff) || current.startsWith(buff + ":"));
        return new BattleFighter(id, name, type, refId, spiritRoot, realm, realmLevel, hp, maxHp, mp, maxMp, attack, defense, nextBuffs);
    }

    public BattleFighter tickBuffs() {
        List<String> nextBuffs = new java.util.ArrayList<>();
        for (String buff : buffs) {
            String[] parts = buff.split(":", 3);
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
                String nextBuff = parts[0] + ":" + (rounds - 1);
                if (parts.length >= 3) {
                    nextBuff += ":" + parts[2];
                }
                nextBuffs.add(nextBuff);
            }
        }
        return new BattleFighter(id, name, type, refId, spiritRoot, realm, realmLevel, hp, maxHp, mp, maxMp, attack, defense, nextBuffs);
    }
}
