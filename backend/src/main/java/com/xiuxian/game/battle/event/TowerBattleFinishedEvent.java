package com.xiuxian.game.battle.event;

/**
 * 心魔塔守关战结束事件。胜利时由 TowerService 监听并推进最高层、发首通灵石；
 * 战败不掉层。sourceId 形如 "{weekKey}:{floor}"，与 BattleRoom.sourceId() 一致。
 *
 * <p>解耦 BattleService → TowerService 的直接依赖（照搬秘境 SecretRealmBattleFinishedEvent 范式）。
 */
public record TowerBattleFinishedEvent(
        Long playerId,
        String sourceId,
        String roomId,
        boolean victory
) {
}
