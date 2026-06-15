package com.xiuxian.game.tower.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.battle.event.TowerBattleFinishedEvent;
import com.xiuxian.game.battle.model.BattleRoom;
import com.xiuxian.game.battle.model.BattleSummary;
import com.xiuxian.game.battle.service.BattleService;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.material.service.MaterialCapResult;
import com.xiuxian.game.material.service.MaterialCapService;
import com.xiuxian.game.material.service.AuxiliaryMaterialRewardService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.reward.service.DirectRewardGrantService;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.tower.entity.PlayerTowerProgress;
import com.xiuxian.game.tower.entity.TowerModifierTemplate;
import com.xiuxian.game.tower.mapper.PlayerTowerProgressMapper;
import com.xiuxian.game.tower.mapper.TowerModifierTemplateMapper;
import com.xiuxian.game.tower.mapper.TowerWeekMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class TowerServiceTest {

    private PlayerTowerProgressMapper progressMapper;
    private MaterialCapService materialCapService;
    private AuxiliaryMaterialRewardService auxiliaryMaterialRewardService;
    private DirectRewardGrantService directRewardGrantService;
    private BattleService battleService;
    private TowerEncounterService towerEncounterService;
    private TowerService service;

    @BeforeEach
    void setUp() {
        progressMapper = mock(PlayerTowerProgressMapper.class);
        materialCapService = mock(MaterialCapService.class);
        auxiliaryMaterialRewardService = mock(AuxiliaryMaterialRewardService.class);
        directRewardGrantService = mock(DirectRewardGrantService.class);
        PlayerService playerService = mock(PlayerService.class);
        TowerModifierTemplateMapper modifierMapper = mock(TowerModifierTemplateMapper.class);
        TowerWeekMapper weekMapper = mock(TowerWeekMapper.class);
        battleService = mock(BattleService.class);
        towerEncounterService = mock(TowerEncounterService.class);
        when(playerService.requirePlayer(1L)).thenReturn(player());
        when(modifierMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(modifier()));
        when(directRewardGrantService.grant(any(), any(), any(), any(), any(Long.class), any(Long.class), any()))
                .thenReturn(new RewardSummary(0, 20, List.of(), List.of("获得灵石 20")));
        when(towerEncounterService.encounterFor(anyInt())).thenReturn(new NpcTemplate());
        when(towerEncounterService.encounterName(anyInt())).thenReturn("心魔塔·第 1 层");
        service = new TowerService(
                progressMapper,
                weekMapper,
                modifierMapper,
                playerService,
                directRewardGrantService,
                materialCapService,
                auxiliaryMaterialRewardService,
                GameConfigStub.create(),
                battleService,
                towerEncounterService,
                Clock.fixed(Instant.parse("2026-06-12T08:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void successfulChallengeReportsVictoryFromBattleEngine() {
        when(progressMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(progress(0, false, false));
        // 引擎判胜（winnerId = 玩家）；层数推进由监听器在事件中完成，这里只验证 challenge 的口径。
        when(battleService.autoResolveTowerBattle(eq(1L), any(NpcTemplate.class), eq("2026-W24:1"), any()))
                .thenReturn(towerRoom(1L));

        TowerChallengeResponse response = service.challenge(1L);

        assertThat(response.success()).isTrue();
        assertThat(response.messages()).contains("通过心魔塔第 1 层");
        verify(towerEncounterService).encounterFor(1);
    }

    @Test
    void failedChallengeReportsDefeatFromBattleEngine() {
        when(progressMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(progress(30, false, false));
        when(battleService.autoResolveTowerBattle(eq(1L), any(NpcTemplate.class), eq("2026-W24:31"), any()))
                .thenReturn(towerRoom(null));

        TowerChallengeResponse response = service.challenge(1L);

        assertThat(response.success()).isFalse();
        assertThat(response.messages()).contains("心魔塔第 31 层挑战失败，可继续重试。");
    }

    @Test
    void battleFinishedEventAdvancesFloorAndGrantsStonesOnlyForNextFloor() {
        when(progressMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(progress(0, false, false));

        service.onTowerBattleFinished(new TowerBattleFinishedEvent(1L, "2026-W24:1", "room-1", true));

        verify(progressMapper).updateById(any(PlayerTowerProgress.class));
        verify(directRewardGrantService).grant(eq(1L), eq("TOWER"), eq("2026-W24:1"), any(), eq(0L), eq(20L), any());
    }

    @Test
    void battleFinishedEventIgnoresNonNextFloorVictory() {
        when(progressMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(progress(0, false, false));

        // 跳层（第 5 层）胜利事件应被忽略，不推进也不发奖。
        service.onTowerBattleFinished(new TowerBattleFinishedEvent(1L, "2026-W24:5", "room-1", true));

        verify(progressMapper, org.mockito.Mockito.never()).updateById(any(PlayerTowerProgress.class));
        verify(directRewardGrantService, org.mockito.Mockito.never()).grant(any(), any(), any(), any(), any(Long.class), any(Long.class), any());
    }

    @Test
    void battleFinishedEventIgnoresDefeat() {
        service.onTowerBattleFinished(new TowerBattleFinishedEvent(1L, "2026-W24:1", "room-1", false));

        verify(progressMapper, org.mockito.Mockito.never()).updateById(any(PlayerTowerProgress.class));
    }

    @Test
    void weeklyClaimUsesMaterialCapAndMarksClaimed() {
        when(progressMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(progress(26, false, false));
        when(materialCapService.tryGrantAuxiliary(1L, 5)).thenReturn(new MaterialCapResult("2026-W24", 5, 0, 0, List.of("获得灵纹辅料 x5")));
        when(auxiliaryMaterialRewardService.grantAuxiliaryMaterials(1L, "TOWER_WEEKLY", "2026-W24", "Tower weekly auxiliary", 5))
                .thenReturn(new RewardSummary(0, 0, List.of("金纹石 x1", "木纹砂 x1", "水纹珠 x1", "火纹晶 x1", "土纹璞 x1"), List.of("获得物品 金纹石 x1")));

        TowerWeeklyRewardResponse response = service.claimWeekly(1L);

        assertThat(response.auxiliaryGranted()).isEqualTo(5);
        assertThat(response.messages()).contains("获得灵纹辅料 x5");
        verify(auxiliaryMaterialRewardService).grantAuxiliaryMaterials(1L, "TOWER_WEEKLY", "2026-W24", "Tower weekly auxiliary", 5);
        verify(progressMapper).updateById(any(PlayerTowerProgress.class));
    }

    @Test
    void weeklyClaimRejectsDuplicateClaim() {
        when(progressMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(progress(10, false, true));

        assertThatThrownBy(() -> service.claimWeekly(1L)).hasMessageContaining("本周试炼塔奖励已领取");
    }

    @Test
    void sweepDoesNotGenerateTowerEncounter() {
        when(progressMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(progress(0, false, false));

        TowerStatusResponse response = service.sweep(1L);

        assertThat(response.progress().highestFloor()).isEqualTo(16);
        verify(towerEncounterService, never()).encounterFor(anyInt());
        verify(battleService, never()).autoResolveTowerBattle(any(), any(), any(), any());
    }

    private PlayerTowerProgress progress(int floor, boolean sweepUsed, boolean rewardClaimed) {
        PlayerTowerProgress progress = new PlayerTowerProgress();
        progress.setId(1L);
        progress.setPlayerId(1L);
        progress.setWeekKey("2026-W24");
        progress.setHighestFloor(floor);
        progress.setPreviousHighestFloor(20);
        progress.setSweepUsed(sweepUsed ? 1 : 0);
        progress.setWeeklyRewardClaimed(rewardClaimed ? 1 : 0);
        return progress;
    }

    private Player player() {
        Player player = new Player();
        player.setId(1L);
        player.setNickname("测试修士");
        player.setRealm("FOUNDATION");
        player.setRealmLevel(5);
        player.setHp(500);
        player.setMaxHp(500);
        player.setMp(200);
        player.setMaxMp(200);
        player.setAttack(260);
        player.setDefense(80);
        player.setDeleted(0);
        return player;
    }

    private TowerModifierTemplate modifier() {
        TowerModifierTemplate modifier = new TowerModifierTemplate();
        modifier.setId(1L);
        modifier.setCode("MIND_FLAME");
        modifier.setName("心火上涌");
        modifier.setDescription("敌方攻击提高。");
        modifier.setEffectJson("{\"enemyAttackPercent\":10}");
        modifier.setWeight(100);
        modifier.setEnabled(1);
        return modifier;
    }

    private BattleRoom towerRoom(Long winnerId) {
        return BattleRoom.singleUnit(
                "tower-room-1",
                0,
                1L,
                3001L,
                null,
                false,
                false,
                null,
                "",
                null,
                "",
                "TOWER",
                "2026-W24:1",
                "心魔塔·第 1 层",
                "FINISHED",
                3,
                Instant.now(),
                null,
                null,
                List.of(),
                java.util.Map.of(),
                java.util.Map.of(),
                winnerId,
                null,
                new BattleSummary(0, 0, 0, 1, 1, List.of("自动推演结束"), List.of()),
                List.of()
        );
    }
}
