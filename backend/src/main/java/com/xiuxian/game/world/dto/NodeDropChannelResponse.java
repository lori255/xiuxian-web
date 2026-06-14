package com.xiuxian.game.world.dto;

import java.util.List;

/**
 * 地图节点某一获取渠道下的掉落物分组，用于前端按渠道分类展示。
 * channel: GATHER/SEARCH/DELVE/CORE/ENCOUNTER/SECRET_REALM
 */
public record NodeDropChannelResponse(
        String channel,
        String channelLabel,
        List<NodeDropResponse> items
) {
}
