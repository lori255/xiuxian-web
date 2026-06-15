package com.xiuxian.game.spiritroot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.mapper.BattleRoomStateMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.spiritroot.dto.SpiritRootChangeResponse;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeConfig;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeMaterial;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeRecord;
import com.xiuxian.game.spiritroot.mapper.SpiritRootChangeConfigMapper;
import com.xiuxian.game.spiritroot.mapper.SpiritRootChangeMaterialMapper;
import com.xiuxian.game.spiritroot.mapper.SpiritRootChangeRecordMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings("unchecked")
class SpiritRootChangeServiceTest {
    private static final Long PLAYER_ID = 1L;

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private PlayerItemMapper playerItemMapper;
    private SpiritRootChangeConfigMapper configMapper;
    private SpiritRootChangeMaterialMapper materialMapper;
    private SpiritRootChangeRecordMapper recordMapper;
    private GoalService goalService;
    private SpiritRootChangeService service;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        configMapper = mock(SpiritRootChangeConfigMapper.class);
        materialMapper = mock(SpiritRootChangeMaterialMapper.class);
        recordMapper = mock(SpiritRootChangeRecordMapper.class);
        goalService = mock(GoalService.class);
        service = new SpiritRootChangeService(
                playerService,
                playerMapper,
                itemTemplateMapper,
                playerItemMapper,
                configMapper,
                materialMapper,
                recordMapper,
                new ObjectMapper(),
                mock(RankingService.class),
                mock(RealtimeEventService.class),
                goalService,
                mock(ItemCatalogSourceService.class),
                mock(BattleRoomStateMapper.class),
                spiritRootRealmStub()
        );
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(playerService.realmIndex("FOUNDATION")).thenReturn(1);
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
    }

    @Test
    void changeConsumesMaterialsAndRecordsHistory() {
        Player player = player("WOOD", "FOUNDATION", 5, 5000L);
        when(configMapper.selectEnabledConfigs()).thenReturn(List.of(config(18301L, "THUNDER", "FOUNDATION", 5, 5000L, 168)));
        when(materialMapper.selectEnabledByConfigIds(List.of(18301L))).thenReturn(List.of(
                material(18401L, 18301L, "LIGHTNING_MARROW", 1),
                material(18402L, 18301L, "PURE_JADE_MARROW", 3),
                material(18403L, 18301L, "SPIRIT_SEAL_TALISMAN", 2)
        ));
        when(playerService.lockPlayerForUpdate(PLAYER_ID)).thenReturn(player);
        when(recordMapper.latestSuccess(PLAYER_ID)).thenReturn(null);
        when(itemTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                template(6030L, "LIGHTNING_MARROW", "雷劫髓"),
                template(6031L, "PURE_JADE_MARROW", "无垢玉髓"),
                template(6032L, "SPIRIT_SEAL_TALISMAN", "镇灵符")
        ));
        when(playerItemMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                item(11L, 6030L, 1),
                item(12L, 6031L, 3),
                item(13L, 6032L, 2)
        ));
        when(playerMapper.spendSpiritStone(PLAYER_ID, 5000L)).thenReturn(1);
        when(playerMapper.changeSpiritRoot(PLAYER_ID, "WOOD", "THUNDER")).thenReturn(1);
        when(playerService.unequipIncompatibleSkills(eq(PLAYER_ID), any(Player.class))).thenReturn(List.of("青木诀"));
        when(playerItemMapper.decrementQuantity(11L, PLAYER_ID, 1)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(12L, PLAYER_ID, 3)).thenReturn(1);
        when(playerItemMapper.decrementQuantity(13L, PLAYER_ID, 2)).thenReturn(1);
        when(playerService.profile(PLAYER_ID)).thenReturn(null);

        SpiritRootChangeResponse response = service.change(PLAYER_ID, "THUNDER");

        assertThat(response.fromRoot()).isEqualTo("WOOD");
        assertThat(response.toRoot()).isEqualTo("THUNDER");
        assertThat(response.message()).contains("青木诀", "已卸下");
        assertThat(response.consumed()).contains("雷劫髓 x1", "无垢玉髓 x3", "镇灵符 x2", "灵石 x5000");
        verify(playerItemMapper).decrementQuantity(11L, PLAYER_ID, 1);
        verify(playerItemMapper).decrementQuantity(12L, PLAYER_ID, 3);
        verify(playerItemMapper).decrementQuantity(13L, PLAYER_ID, 2);

        ArgumentCaptor<SpiritRootChangeRecord> recordCaptor = ArgumentCaptor.forClass(SpiritRootChangeRecord.class);
        verify(recordMapper).insert(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getFromRoot()).isEqualTo("WOOD");
        assertThat(recordCaptor.getValue().getToRoot()).isEqualTo("THUNDER");
        assertThat(recordCaptor.getValue().getStatus()).isEqualTo("SUCCESS");
        assertThat(recordCaptor.getValue().getCostJson()).contains("LIGHTNING_MARROW", "spiritStone");
        verify(goalService).recordAction(PLAYER_ID, "SPIRIT_ROOT_CHANGE", 1, "{\"fromRoot\":\"WOOD\",\"toRoot\":\"THUNDER\"}");
    }

    private Player player(String spiritRoot, String realm, int realmLevel, long spiritStone) {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setSpiritRoot(spiritRoot);
        player.setRealm(realm);
        player.setRealmLevel(realmLevel);
        player.setSpiritStone(spiritStone);
        player.setCultivationStatus("IDLE");
        return player;
    }

    private ItemTemplate template(Long id, String code, String name) {
        ItemTemplate template = new ItemTemplate();
        template.setId(id);
        template.setCode(code);
        template.setName(name);
        template.setEnabled(1);
        return template;
    }

    private SpiritRootChangeConfig config(Long id, String targetRoot, String minRealm, int minRealmLevel, long spiritStoneCost, int cooldownHours) {
        SpiritRootChangeConfig config = new SpiritRootChangeConfig();
        config.setId(id);
        config.setTargetRoot(targetRoot);
        config.setMinRealm(minRealm);
        config.setMinRealmLevel(minRealmLevel);
        config.setSpiritStoneCost(spiritStoneCost);
        config.setCooldownHours(cooldownHours);
        config.setEnabled(1);
        return config;
    }

    private SpiritRootChangeMaterial material(Long id, Long configId, String itemCode, int quantity) {
        SpiritRootChangeMaterial material = new SpiritRootChangeMaterial();
        material.setId(id);
        material.setChangeConfigId(configId);
        material.setItemCode(itemCode);
        material.setQuantity(quantity);
        material.setEnabled(1);
        return material;
    }

    private PlayerItem item(Long id, Long templateId, int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(id);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(templateId);
        item.setQuantity(quantity);
        return item;
    }

    private com.xiuxian.game.realm.service.RealmService spiritRootRealmStub() {
        com.xiuxian.game.realm.service.RealmService realm = mock(com.xiuxian.game.realm.service.RealmService.class);
        when(realm.getRealmName(any())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return switch (code == null ? "" : code) {
                case "QI_REFINING" -> "练气";
                case "FOUNDATION" -> "筑基";
                case "GOLDEN_CORE" -> "金丹";
                case "NASCHANT_SOUL", "NASCENT_SOUL" -> "元婴";
                default -> code;
            };
        });
        return realm;
    }
}
