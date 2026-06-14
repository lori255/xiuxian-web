package com.xiuxian.game.world.service;

import com.xiuxian.game.world.dto.NodeDropChannelResponse;
import com.xiuxian.game.world.dto.NodeDropResponse;
import com.xiuxian.game.world.entity.MapNode;
import java.util.ArrayList;
import java.util.List;

/**
 * 聚合地图节点的所有真实可获取渠道掉落，供前端按渠道分类展示。
 * 所有渠道实时读取执行路径同源规则（enabled=1），不缓存；运营改规则下次查询即生效。
 * 渠道顺序固定：GATHER/SEARCH/DELVE/CORE/ENCOUNTER/SECRET_REALM。空渠道不返回。
 */
public class NodeDropChannelService {

    public interface GatherDropPort { List<PoolDrop> gatherDrops(Long nodeId); }
    public interface SkillManualDropPort { List<NodeDropResponse> skillManualDrops(Long nodeId); }
    public interface NpcBattleDropPort {
        /** 核心守关 NPC 掉落；若核心回退为普通敌踪 NPC（与 ENCOUNTER 同 NPC）应返回空表示合并到 ENCOUNTER。 */
        List<NodeDropResponse> coreDrops(Long nodeId);
        List<NodeDropResponse> encounterDrops(Long nodeId);
    }
    public interface SecretRealmDropPort { List<NodeDropResponse> secretRealmDrops(MapNode node); }

    /** 权重制渠道的单条掉落：itemCode/itemName/原始 weight。 */
    public record PoolDrop(String itemCode, String itemName, int weight) {}

    private final GatherDropPort gatherPort;
    private final SkillManualDropPort searchPort;
    private final NpcBattleDropPort npcPort;
    private final SecretRealmDropPort secretRealmPort;

    public NodeDropChannelService(GatherDropPort gatherPort, SkillManualDropPort searchPort,
                                  NpcBattleDropPort npcPort, SecretRealmDropPort secretRealmPort) {
        this.gatherPort = gatherPort;
        this.searchPort = searchPort;
        this.npcPort = npcPort;
        this.secretRealmPort = secretRealmPort;
    }

    public List<NodeDropChannelResponse> channelsFor(MapNode node) {
        List<NodeDropChannelResponse> channels = new ArrayList<>();
        if (node == null || node.getId() == null) {
            return channels;
        }
        Long nodeId = node.getId();

        List<NodeDropResponse> gatherItems = normalizeByWeight(gatherPort.gatherDrops(nodeId));
        if (!gatherItems.isEmpty()) {
            channels.add(new NodeDropChannelResponse("GATHER", "采集", gatherItems));
        }
        addIfNotEmpty(channels, "SEARCH", "搜寻", searchPort.skillManualDrops(nodeId));
        if (!gatherItems.isEmpty()) {
            // 探幽与采集同底池（拷贝一份，避免两个渠道共享同一可变 list）
            channels.add(new NodeDropChannelResponse("DELVE", "探幽", new ArrayList<>(gatherItems)));
        }
        addIfNotEmpty(channels, "CORE", "核心守关", npcPort.coreDrops(nodeId));
        addIfNotEmpty(channels, "ENCOUNTER", "敌踪", npcPort.encounterDrops(nodeId));
        addIfNotEmpty(channels, "SECRET_REALM", "秘境", secretRealmPort.secretRealmDrops(node));
        return channels;
    }

    private void addIfNotEmpty(List<NodeDropChannelResponse> channels, String channel, String label, List<NodeDropResponse> items) {
        if (items != null && !items.isEmpty()) {
            channels.add(new NodeDropChannelResponse(channel, label, items));
        }
    }

    /** 按渠道内 weight 归一化为相对百分比，最低 1%。weight<=0 视为未启用/不掉落，直接跳过。 */
    static List<NodeDropResponse> normalizeByWeight(List<PoolDrop> drops) {
        if (drops == null || drops.isEmpty()) {
            return List.of();
        }
        int total = drops.stream().mapToInt(PoolDrop::weight).filter(w -> w > 0).sum();
        List<NodeDropResponse> out = new ArrayList<>();
        for (PoolDrop drop : drops) {
            if (drop.weight() <= 0) {
                continue; // 权重<=0 表示未启用/不掉落，不展示
            }
            int chance = total <= 0 ? 1 : Math.max(1, Math.round(drop.weight() * 100.0f / total));
            out.add(new NodeDropResponse(drop.itemCode(), drop.itemName(), chance));
        }
        return out;
    }
}
