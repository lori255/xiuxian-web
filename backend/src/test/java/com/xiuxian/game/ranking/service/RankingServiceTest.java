package com.xiuxian.game.ranking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.dto.RankingMetricRow;
import com.xiuxian.game.ranking.dto.RankingResponse;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.tower.entity.PlayerTowerProgress;
import com.xiuxian.game.tower.mapper.PlayerTowerProgressMapper;
import com.xiuxian.game.world.mapper.PlayerNodeDiscoveryMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

class RankingServiceTest {

    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private SectMemberMapper sectMemberMapper;
    private PlayerTowerProgressMapper playerTowerProgressMapper;
    private RankingService service;

    @BeforeEach
    void setUp() {
        playerMapper = mock(PlayerMapper.class);
        playerService = mock(PlayerService.class);
        sectMemberMapper = mock(SectMemberMapper.class);
        playerTowerProgressMapper = mock(PlayerTowerProgressMapper.class);
        service = new RankingService(
                playerMapper,
                playerService,
                mock(BattleRecordMapper.class),
                mock(PlayerNodeDiscoveryMapper.class),
                sectMemberMapper,
                playerTowerProgressMapper,
                mock(StringRedisTemplate.class),
                new ObjectMapper(),
                GameConfigStub.create()
        );
        when(playerService.effectiveStats(any(Player.class)))
                .thenReturn(new EffectivePlayerStats(100, 100, 50, 50, 10, 5, 100));
    }

    @Test
    void realmRankingTreatsLegacyNascentSoulAsNaschantSoul() {
        Player goldenCore = player(1L, "金丹修士", "GOLDEN_CORE", 9, 10_000L);
        Player legacyNascentSoul = player(2L, "元婴修士", "NASCENT_SOUL", 1, 1L);
        when(playerMapper.selectList(any(Wrapper.class))).thenReturn(List.of(goldenCore, legacyNascentSoul));
        // 境界序号现由 RealmService 数据驱动（含 NASCENT_SOUL→元婴 别名）；单测桩出真实序号。
        when(playerService.realmIndex("GOLDEN_CORE")).thenReturn(2);
        when(playerService.realmIndex("NASCENT_SOUL")).thenReturn(3);

        RankingResponse response = service.ranking("realm");

        assertThat(response.entries())
                .extracting(entry -> entry.playerId())
                .containsExactly(2L, 1L);
    }

    @Test
    void metricRankingOmitsZeroMetricRows() {
        Player contributor = player(2L, "有贡献", "FOUNDATION", 1, 100L);
        Player idleMember = player(1L, "零贡献", "FOUNDATION", 1, 100L);
        when(sectMemberMapper.topContribution(anyInt())).thenReturn(List.of(
                new RankingMetricRow(2L, 100L, LocalDateTime.of(2026, 1, 1, 12, 0)),
                new RankingMetricRow(1L, 0L, LocalDateTime.of(2026, 1, 1, 13, 0))
        ));
        when(playerMapper.selectBatchIds(any())).thenReturn(List.of(contributor, idleMember));

        RankingResponse response = service.ranking("sect");

        assertThat(response.entries())
                .extracting(entry -> entry.playerId())
                .containsExactly(2L);
    }

    @Test
    void towerRankingUsesCurrentWeekProgressRows() {
        Player climber = player(2L, "登塔者", "FOUNDATION", 1, 100L);
        when(playerTowerProgressMapper.topByWeek(any(), anyInt())).thenReturn(List.of(towerProgress(2L, 18)));
        when(playerMapper.selectBatchIds(any())).thenReturn(List.of(climber));

        RankingResponse response = service.ranking("tower");

        assertThat(response.title()).isEqualTo("试炼塔榜");
        assertThat(response.entries())
                .extracting(entry -> entry.playerId())
                .containsExactly(2L);
        assertThat(response.entries().get(0).metricValue()).isEqualTo(18L);
        assertThat(response.entries().get(0).metricLabel()).isEqualTo("最高层");
    }

    private Player player(Long id, String nickname, String realm, int realmLevel, long exp) {
        Player player = new Player();
        player.setId(id);
        player.setNickname(nickname);
        player.setRealm(realm);
        player.setRealmLevel(realmLevel);
        player.setExp(exp);
        player.setSpiritStone(0L);
        player.setUpdatedAt(LocalDateTime.now());
        player.setDeleted(0);
        return player;
    }

    private PlayerTowerProgress towerProgress(Long playerId, int floor) {
        PlayerTowerProgress progress = new PlayerTowerProgress();
        progress.setPlayerId(playerId);
        progress.setHighestFloor(floor);
        progress.setUpdatedAt(LocalDateTime.of(2026, 6, 12, 8, 0));
        return progress;
    }
}
