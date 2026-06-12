package com.xiuxian.game.battle.dto;

import java.util.List;

/**
 * 结伴狩猎结果（自动推演版）。
 *
 * @param victory          是否取胜
 * @param rounds           战斗回合数
 * @param partySize        我方单位数（含借用傀儡）
 * @param targetName       野怪名
 * @param exp              队长获得修为
 * @param spiritStone      队长获得灵石
 * @param lendShare        被借玩家获得的灵石分成
 * @param borrowedNickname 被借玩家昵称（无则 null）
 * @param dailyUsed        今日已用次数
 * @param dailyLimit       每日上限
 * @param rewardMessages   奖励文案
 * @param battleLog        战斗日志
 */
public record HuntResultResponse(
        boolean victory,
        int rounds,
        int partySize,
        String targetName,
        long exp,
        long spiritStone,
        long lendShare,
        String borrowedNickname,
        int dailyUsed,
        int dailyLimit,
        List<String> rewardMessages,
        List<String> battleLog
) {
}
