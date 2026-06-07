package com.xiuxian.game.records.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.exploration.mapper.PlayerExplorationSessionMapper;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemUseLogMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.entity.PlayerActionLog;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.progression.mapper.PlayerActionLogMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RecordsServiceTest {

    private static final long PLAYER_ID = 1L;

    private RewardRecordMapper rewardRecordMapper;
    private BattleRecordMapper battleRecordMapper;
    private PlayerExplorationSessionMapper explorationSessionMapper;
    private PlayerItemUseLogMapper itemUseLogMapper;
    private PlayerActionLogMapper actionLogMapper;
    private RecordsService recordsService;

    @BeforeEach
    void setUp() {
        PlayerService playerService = mock(PlayerService.class);
        rewardRecordMapper = mock(RewardRecordMapper.class);
        battleRecordMapper = mock(BattleRecordMapper.class);
        explorationSessionMapper = mock(PlayerExplorationSessionMapper.class);
        itemUseLogMapper = mock(PlayerItemUseLogMapper.class);
        actionLogMapper = mock(PlayerActionLogMapper.class);

        recordsService = new RecordsService(
                playerService,
                rewardRecordMapper,
                battleRecordMapper,
                explorationSessionMapper,
                itemUseLogMapper,
                actionLogMapper,
                mock(ItemTemplateMapper.class),
                displayNameService(),
                GameConfigStub.create()
        );
        when(rewardRecordMapper.selectPage(any(), any())).thenReturn(Page.of(1, 20));
        when(battleRecordMapper.selectPage(any(), any())).thenReturn(Page.of(1, 20));
        when(explorationSessionMapper.selectPage(any(), any())).thenReturn(Page.of(1, 20));
        when(itemUseLogMapper.selectPage(any(), any())).thenReturn(Page.of(1, 20));
    }

    @Test
    void sectShopPurchaseActionRoutesBackToSect() {
        PlayerActionLog log = actionLog("SECT_SHOP_PURCHASE", "{\"shopItemId\":\"703\",\"itemCode\":\"CORE_PATTERN_TALISMAN\",\"costContribution\":\"240\"}");
        Page<PlayerActionLog> page = Page.of(1, 20);
        page.setRecords(java.util.List.of(log));
        when(actionLogMapper.selectPage(any(), any())).thenReturn(page);

        var records = recordsService.timeline(PLAYER_ID);

        assertThat(records).hasSize(1);
        assertThat(records.get(0).summary()).contains("x1");
        assertThat(records.get(0).resultCard().title()).isEqualTo("宗门兑换");
        assertThat(records.get(0).resultCard().routeTarget()).isEqualTo("/sect");
        assertThat(records.get(0).resultCard().nextRoutes()).containsExactly("/sect");
    }

    private PlayerActionLog actionLog(String actionType, String detailJson) {
        PlayerActionLog log = new PlayerActionLog();
        log.setId(900L);
        log.setPlayerId(PLAYER_ID);
        log.setActionType(actionType);
        log.setActionValue(1);
        log.setDetailJson(detailJson);
        log.setCreatedAt(LocalDateTime.now());
        return log;
    }

    private DisplayNameService displayNameService() {
        DisplayNameService displayNameService = mock(DisplayNameService.class);
        when(displayNameService.actionTypeLabel("SECT_SHOP_PURCHASE")).thenReturn("宗门兑换");
        return displayNameService;
    }
}
