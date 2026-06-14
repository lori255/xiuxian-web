package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.xiuxian.game.world.dto.NodeDropChannelResponse;
import com.xiuxian.game.world.dto.NodeDropResponse;
import com.xiuxian.game.world.entity.MapNode;
import java.util.List;
import org.junit.jupiter.api.Test;

class NodeDropChannelServiceTest {

    // 默认所有渠道返回空表，单测内的 when(...) 具体桩自然优先（避免 anyLong() 宽桩覆盖具体桩的顺序坑）。
    private final NodeDropChannelService.GatherDropPort gatherPort =
            mock(NodeDropChannelService.GatherDropPort.class, withSettings().defaultAnswer(i -> List.of()));
    private final NodeDropChannelService.SkillManualDropPort searchPort =
            mock(NodeDropChannelService.SkillManualDropPort.class, withSettings().defaultAnswer(i -> List.of()));
    private final NodeDropChannelService.NpcBattleDropPort npcPort =
            mock(NodeDropChannelService.NpcBattleDropPort.class, withSettings().defaultAnswer(i -> List.of()));
    private final NodeDropChannelService.SecretRealmDropPort secretRealmPort =
            mock(NodeDropChannelService.SecretRealmDropPort.class, withSettings().defaultAnswer(i -> List.of()));

    private MapNode node(long id) {
        MapNode n = new MapNode();
        n.setId(id);
        return n;
    }

    private NodeDropChannelService service() {
        return new NodeDropChannelService(gatherPort, searchPort, npcPort, secretRealmPort);
    }

    @Test
    void gatherAndDelveShareSamePoolWithNormalizedChance() {
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of(
                new NodeDropChannelService.PoolDrop("SPIRIT_HERB", "灵草", 60),
                new NodeDropChannelService.PoolDrop("BLACK_IRON_ORE", "玄铁矿", 40)
        ));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));

        NodeDropChannelResponse gather = result.stream().filter(c -> c.channel().equals("GATHER")).findFirst().orElseThrow();
        NodeDropChannelResponse delve = result.stream().filter(c -> c.channel().equals("DELVE")).findFirst().orElseThrow();
        assertThat(gather.channelLabel()).isEqualTo("采集");
        assertThat(delve.channelLabel()).isEqualTo("探幽");
        assertThat(gather.items()).extracting(NodeDropResponse::itemCode).containsExactly("SPIRIT_HERB", "BLACK_IRON_ORE");
        assertThat(gather.items().get(0).chancePercent()).isEqualTo(60);
        assertThat(gather.items().get(1).chancePercent()).isEqualTo(40);
        assertThat(delve.items()).extracting(NodeDropResponse::itemCode).containsExactly("SPIRIT_HERB", "BLACK_IRON_ORE");
    }

    @Test
    void emptyGatherPoolReturnsNoGatherOrDelve() {
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        assertThat(result).noneMatch(c -> c.channel().equals("GATHER") || c.channel().equals("DELVE"));
    }

    @Test
    void searchChannelReturnedWhenSkillManualDropsExist() {
        when(searchPort.skillManualDrops(100L)).thenReturn(List.of(
                new NodeDropResponse("SWORD_MANUAL", "剑诀玉简", 30)));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        NodeDropChannelResponse search = result.stream().filter(c -> c.channel().equals("SEARCH")).findFirst().orElseThrow();
        assertThat(search.channelLabel()).isEqualTo("搜寻");
        assertThat(search.items()).extracting(NodeDropResponse::itemCode).containsExactly("SWORD_MANUAL");
    }

    @Test
    void coreAndEncounterAreSeparateChannelsWhenBothPresent() {
        when(npcPort.coreDrops(100L)).thenReturn(List.of(new NodeDropResponse("RUIN_SWORD_FRAGMENT", "残剑碎片", 25)));
        when(npcPort.encounterDrops(100L)).thenReturn(List.of(new NodeDropResponse("WOLF_PELT", "狼皮", 50)));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        assertThat(result).extracting(NodeDropChannelResponse::channel).contains("CORE", "ENCOUNTER");
        NodeDropChannelResponse core = result.stream().filter(c -> c.channel().equals("CORE")).findFirst().orElseThrow();
        assertThat(core.channelLabel()).isEqualTo("核心守关");
    }

    @Test
    void coreOmittedWhenCorePortEmptyButEncounterPresent() {
        // 核心回退到普通敌踪时 coreDrops 返回空，表示已合并到 ENCOUNTER
        when(npcPort.coreDrops(100L)).thenReturn(List.of());
        when(npcPort.encounterDrops(100L)).thenReturn(List.of(new NodeDropResponse("WOLF_PELT", "狼皮", 50)));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        assertThat(result).noneMatch(c -> c.channel().equals("CORE"));
        assertThat(result).anyMatch(c -> c.channel().equals("ENCOUNTER"));
    }

    @Test
    void secretRealmChannelReturnedWhenSecretDropsExist() {
        when(secretRealmPort.secretRealmDrops(any())).thenReturn(List.of(new NodeDropResponse("SPIRIT_HERB", "灵草", 100)));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        NodeDropChannelResponse sr = result.stream().filter(c -> c.channel().equals("SECRET_REALM")).findFirst().orElseThrow();
        assertThat(sr.channelLabel()).isEqualTo("秘境");
        assertThat(sr.items().get(0).chancePercent()).isEqualTo(100);
    }

    @Test
    void channelOrderIsFixed() {
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of(new NodeDropChannelService.PoolDrop("A", "a", 10)));
        when(searchPort.skillManualDrops(100L)).thenReturn(List.of(new NodeDropResponse("B", "b", 10)));
        when(npcPort.coreDrops(100L)).thenReturn(List.of(new NodeDropResponse("C", "c", 10)));
        when(npcPort.encounterDrops(100L)).thenReturn(List.of(new NodeDropResponse("D", "d", 10)));
        when(secretRealmPort.secretRealmDrops(any())).thenReturn(List.of(new NodeDropResponse("E", "e", 100)));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        assertThat(result).extracting(NodeDropChannelResponse::channel)
                .containsExactly("GATHER", "SEARCH", "DELVE", "CORE", "ENCOUNTER", "SECRET_REALM");
        NodeDropChannelResponse gather = result.stream().filter(c -> c.channel().equals("GATHER")).findFirst().orElseThrow();
        assertThat(gather.items().get(0).chancePercent()).isEqualTo(100);
    }

    @Test
    void zeroOrNegativeWeightDropsAreSkipped() {
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of(
                new NodeDropChannelService.PoolDrop("REAL", "真物", 50),
                new NodeDropChannelService.PoolDrop("DISABLED", "停用", 0),
                new NodeDropChannelService.PoolDrop("BADDATA", "脏数据", -5)
        ));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        NodeDropChannelResponse gather = result.stream().filter(c -> c.channel().equals("GATHER")).findFirst().orElseThrow();
        assertThat(gather.items()).extracting(NodeDropResponse::itemCode).containsExactly("REAL");
        assertThat(gather.items().get(0).chancePercent()).isEqualTo(100);
    }

    @Test
    void allZeroWeightPoolOmitsGatherAndDelve() {
        when(gatherPort.gatherDrops(100L)).thenReturn(List.of(
                new NodeDropChannelService.PoolDrop("X", "x", 0),
                new NodeDropChannelService.PoolDrop("Y", "y", 0)
        ));
        List<NodeDropChannelResponse> result = service().channelsFor(node(100L));
        assertThat(result).noneMatch(c -> c.channel().equals("GATHER") || c.channel().equals("DELVE"));
    }

    @Test
    void nullNodeReturnsEmpty() {
        assertThat(service().channelsFor(null)).isEmpty();
    }
}
