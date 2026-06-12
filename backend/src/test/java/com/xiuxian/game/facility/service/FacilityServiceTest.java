package com.xiuxian.game.facility.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.facility.dto.FacilityActionResponse;
import com.xiuxian.game.facility.entity.FacilitySlot;
import com.xiuxian.game.facility.entity.FacilityTask;
import com.xiuxian.game.facility.entity.FacilityTemplate;
import com.xiuxian.game.facility.entity.PlayerFacility;
import com.xiuxian.game.facility.mapper.FacilitySlotMapper;
import com.xiuxian.game.facility.mapper.FacilityTaskMapper;
import com.xiuxian.game.facility.mapper.FacilityTemplateMapper;
import com.xiuxian.game.facility.mapper.PlayerFacilityMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

@SuppressWarnings("unchecked")
class FacilityServiceTest {

    private static final long PLAYER_ID = 1L;

    private FacilityTemplateMapper templateMapper;
    private PlayerFacilityMapper playerFacilityMapper;
    private FacilitySlotMapper facilitySlotMapper;
    private FacilityTaskMapper facilityTaskMapper;
    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private FacilityService facilityService;

    @BeforeEach
    void setUp() {
        templateMapper = mock(FacilityTemplateMapper.class);
        playerFacilityMapper = mock(PlayerFacilityMapper.class);
        facilitySlotMapper = mock(FacilitySlotMapper.class);
        facilityTaskMapper = mock(FacilityTaskMapper.class);
        playerMapper = mock(PlayerMapper.class);
        playerService = mock(PlayerService.class);
        facilityService = new FacilityService(
                templateMapper,
                playerFacilityMapper,
                facilitySlotMapper,
                facilityTaskMapper,
                playerMapper,
                playerService,
                mock(RankingService.class),
                new FacilityConfigParser(new com.fasterxml.jackson.databind.ObjectMapper()),
                mock(com.xiuxian.game.realtime.service.RealtimeEventService.class)
        );
        Player player = new Player();
        player.setId(PLAYER_ID);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.lockPlayerForUpdate(PLAYER_ID)).thenReturn(player);
        when(playerService.profile(PLAYER_ID)).thenReturn(null);
    }

    @Test
    void unlockSpendsConfiguredCostAndCreatesFacility() {
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(playerFacilityMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 40L)).thenReturn(1);
        when(facilitySlotMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        FacilityActionResponse response = facilityService.unlock(PLAYER_ID, "CAVE_DWELLING");

        assertThat(response.facility().unlocked()).isTrue();
        assertThat(response.facility().level()).isEqualTo(1);
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 40L);
        verify(playerFacilityMapper).insert(any(PlayerFacility.class));
        verify(facilitySlotMapper).insert(any(FacilitySlot.class));
    }

    @Test
    void unlockLocksPlayerBeforeCheckingFacilityAndSpendingCost() {
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(playerFacilityMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 40L)).thenReturn(1);
        when(facilitySlotMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        facilityService.unlock(PLAYER_ID, "CAVE_DWELLING");

        InOrder inOrder = inOrder(playerService, playerFacilityMapper, playerMapper);
        inOrder.verify(playerService).lockPlayerForUpdate(PLAYER_ID);
        inOrder.verify(playerFacilityMapper).selectOne(any(LambdaQueryWrapper.class));
        inOrder.verify(playerMapper).spendSpiritStone(PLAYER_ID, 40L);
    }

    @Test
    void upgradeLocksPlayerBeforeCheckingFacilityAndSpendingCost() {
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(playerFacilityMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(facility(1));
        when(playerMapper.spendSpiritStone(PLAYER_ID, 120L)).thenReturn(1);
        when(facilitySlotMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        facilityService.upgrade(PLAYER_ID, "CAVE_DWELLING");

        InOrder inOrder = inOrder(playerService, playerFacilityMapper, playerMapper);
        inOrder.verify(playerService).lockPlayerForUpdate(PLAYER_ID);
        inOrder.verify(playerFacilityMapper).selectOne(any(LambdaQueryWrapper.class));
        inOrder.verify(playerMapper).spendSpiritStone(PLAYER_ID, 120L);
    }

    @Test
    void upgradeRejectsMaxLevel() {
        FacilityTemplate template = template();
        PlayerFacility facility = facility(5);
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template);
        when(playerFacilityMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(facility);

        assertThatThrownBy(() -> facilityService.upgrade(PLAYER_ID, "CAVE_DWELLING"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("设施已达到最高等级");
    }

    @Test
    void cultivationBonusReadsOwnedFacilityLevel() {
        when(playerFacilityMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(facility(2)));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template()));

        assertThat(facilityService.cultivationBonusPercent(PLAYER_ID)).isEqualTo(9);
    }

    @Test
    void taskAccessRequiresMatchingFacilityLevelWhenMappingExists() {
        FacilityTask task = new FacilityTask();
        task.setFacilityCode("CAVE_DWELLING");
        task.setLongTaskTemplateCode("DEEP_CULTIVATION_2H");
        task.setRequiredLevel(2);
        task.setEnabled(1);
        when(facilityTaskMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(task));
        when(playerFacilityMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(facility(1)));

        assertThat(facilityService.hasTaskAccess(PLAYER_ID, "DEEP_CULTIVATION_2H")).isFalse();
    }

    @Test
    void taskAccessAllowsTaskWithoutFacilityMapping() {
        when(facilityTaskMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        assertThat(facilityService.hasTaskAccess(PLAYER_ID, "UNMAPPED_TASK")).isTrue();
    }

    private FacilityTemplate template() {
        FacilityTemplate template = new FacilityTemplate();
        template.setId(11001L);
        template.setCode("CAVE_DWELLING");
        template.setName("洞府");
        template.setFacilityType("CULTIVATION");
        template.setMaxLevel(5);
        template.setBaseSlotCount(1);
        template.setUpgradeCostJson("{\"1\":{\"spiritStone\":40},\"2\":{\"spiritStone\":120}}");
        template.setEffectJson("{\"cultivationBonusPercent\":{\"1\":5,\"2\":9}}");
        template.setDescription("提升闭关收益");
        template.setEnabled(1);
        return template;
    }

    private PlayerFacility facility(int level) {
        PlayerFacility facility = new PlayerFacility();
        facility.setId(20001L);
        facility.setPlayerId(PLAYER_ID);
        facility.setFacilityCode("CAVE_DWELLING");
        facility.setLevel(level);
        facility.setSlotCount(level);
        return facility;
    }
}
