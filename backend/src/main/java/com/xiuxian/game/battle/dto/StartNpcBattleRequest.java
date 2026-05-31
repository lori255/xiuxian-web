package com.xiuxian.game.battle.dto;

public record StartNpcBattleRequest(
        Long npcTemplateId,
        String sourceType,
        String sourceId,
        String sourceName,
        java.util.List<String> supplyCodes
) {
    public StartNpcBattleRequest(Long npcTemplateId) {
        this(npcTemplateId, null, null, null, null);
    }

    public StartNpcBattleRequest(Long npcTemplateId, String sourceType, String sourceId, String sourceName) {
        this(npcTemplateId, sourceType, sourceId, sourceName, null);
    }
}
