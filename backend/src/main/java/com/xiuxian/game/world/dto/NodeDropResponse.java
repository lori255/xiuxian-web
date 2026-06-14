package com.xiuxian.game.world.dto;

/** 地标可采集掉落物（用于前端"掉落物"二级菜单展示）。chancePercent 为按权重折算的相对出现概率。 */
public record NodeDropResponse(String itemCode, String itemName, int chancePercent) {
}
