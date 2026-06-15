package com.xiuxian.game.raid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.raid.dto.RaidPuppetCandidateResponse;
import com.xiuxian.game.raid.entity.RaidTeam;
import com.xiuxian.game.raid.entity.RaidTeamMember;
import com.xiuxian.game.raid.mapper.RaidRunMapper;
import com.xiuxian.game.raid.mapper.RaidTeamMapper;
import com.xiuxian.game.raid.mapper.RaidTeamMemberMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RaidTeamServiceTest {

    private RaidTeamMapper teamMapper;
    private RaidTeamMemberMapper memberMapper;
    private PlayerMapper playerMapper;
    private PlayerService playerService;
    private GameConfigService gameConfigService;
    private RaidTeamService service;

    @BeforeEach
    void setUp() {
        teamMapper = mock(RaidTeamMapper.class);
        memberMapper = mock(RaidTeamMemberMapper.class);
        playerMapper = mock(PlayerMapper.class);
        playerService = mock(PlayerService.class);
        gameConfigService = mock(GameConfigService.class);
        service = new RaidTeamService(
                teamMapper,
                memberMapper,
                mock(RaidRunMapper.class),
                playerService,
                playerMapper,
                gameConfigService
        );
    }

    @Test
    void puppetCandidatesReturnSelectablePlayersOutsideExistingTeams() {
        RaidTeam team = team(10L, 1L);
        when(memberMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(member(100L, 10L, 1L));
        when(teamMapper.selectById(10L)).thenReturn(team);
        when(memberMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                member(100L, 10L, 1L),
                member(101L, 10L, 2L)
        ));
        when(gameConfigService.intValue("raid.puppet_candidate_limit", 24)).thenReturn(2);

        Player occupied = player(2L, "已入队", 500);
        Player lowPower = player(3L, "可借甲", 400);
        Player highPower = player(4L, "可借乙", 900);
        when(playerMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(occupied, lowPower, highPower));
        when(playerService.effectiveStats(lowPower)).thenReturn(stats(400));
        when(playerService.effectiveStats(highPower)).thenReturn(stats(900));

        List<RaidPuppetCandidateResponse> candidates = service.puppetCandidates(1L);

        assertThat(candidates).extracting(RaidPuppetCandidateResponse::playerId)
                .containsExactly(4L, 3L);
        assertThat(candidates.get(0).nickname()).isEqualTo("可借乙");
        assertThat(candidates.get(0).realm()).isEqualTo("FOUNDATION");
        assertThat(candidates.get(0).powerScore()).isEqualTo(900);
    }

    private RaidTeam team(Long id, Long leaderId) {
        RaidTeam team = new RaidTeam();
        team.setId(id);
        team.setLeaderId(leaderId);
        return team;
    }

    private RaidTeamMember member(Long id, Long teamId, Long playerId) {
        RaidTeamMember member = new RaidTeamMember();
        member.setId(id);
        member.setTeamId(teamId);
        member.setPlayerId(playerId);
        member.setRole(RaidTeamService.ROLE_MAIN);
        member.setIsPuppet(0);
        return member;
    }

    private Player player(Long id, String nickname, int power) {
        Player player = new Player();
        player.setId(id);
        player.setNickname(nickname);
        player.setRealm("FOUNDATION");
        player.setRealmLevel(3);
        player.setLastOnlineAt(LocalDateTime.now().minusHours(power));
        return player;
    }

    private EffectivePlayerStats stats(int power) {
        return new EffectivePlayerStats(100, 100, 50, 50, 20, 10, power);
    }
}
