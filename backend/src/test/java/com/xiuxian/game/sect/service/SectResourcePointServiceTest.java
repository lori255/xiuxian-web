package com.xiuxian.game.sect.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sect.entity.SectMember;
import com.xiuxian.game.sect.entity.SectResourcePoint;
import com.xiuxian.game.sect.mapper.SectMapper;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.sect.mapper.SectResourcePointMapper;
import com.xiuxian.game.support.GameConfigStub;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class SectResourcePointServiceTest {

    private SectResourcePointMapper resourcePointMapper;
    private SectMemberMapper sectMemberMapper;
    private SectMapper sectMapper;
    private GoalService goalService;
    private SectResourcePointService service;

    @BeforeEach
    void setUp() {
        resourcePointMapper = mock(SectResourcePointMapper.class);
        sectMemberMapper = mock(SectMemberMapper.class);
        sectMapper = mock(SectMapper.class);
        goalService = mock(GoalService.class);
        service = new SectResourcePointService(
                resourcePointMapper,
                sectMemberMapper,
                sectMapper,
                mock(PlayerMapper.class),
                goalService,
                mock(RankingService.class),
                mock(RealtimeEventService.class),
                mock(MapNodeMapper.class),
                GameConfigStub.create()
        );
    }

    @Test
    void registerFromWorldActionCreatesPointAndAddsContributionForSectMember() {
        when(sectMemberMapper.selectOne(any())).thenReturn(member());
        when(resourcePointMapper.selectOne(any())).thenReturn(null);

        List<String> messages = service.registerFromWorldAction(1L, node(), "GATHER", List.of("灵草", "木系材料"));

        assertThat(messages).containsExactly("宗门资源点：灵草已登记，贡献 +3");
        verify(resourcePointMapper).insert(any(SectResourcePoint.class));
        verify(sectMemberMapper).addContribution(100L, 3);
        verify(sectMapper).addFund(500L, 3);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(3), any(String.class));
    }

    @Test
    void registerFromWorldActionTreatsDuplicateInsertAsReportContribution() {
        SectResourcePoint existing = point();
        when(sectMemberMapper.selectOne(any())).thenReturn(member());
        when(resourcePointMapper.selectOne(any())).thenReturn(null, existing);
        when(resourcePointMapper.insert(any(SectResourcePoint.class))).thenThrow(new DuplicateKeyException("duplicate"));

        List<String> messages = service.registerFromWorldAction(1L, node(), "GATHER", List.of("灵草", "木系材料"));

        assertThat(messages).containsExactly("宗门资源点：灵草已登记，贡献 +1");
        verify(resourcePointMapper).markReported(eq(900L), any());
        verify(sectMemberMapper, never()).addContribution(100L, 3);
        verify(sectMemberMapper).addContribution(100L, 1);
        verify(sectMapper).addFund(500L, 1);
        verify(goalService).recordAction(eq(1L), eq("SECT_CONTRIBUTION"), eq(1), any(String.class));
    }

    private SectMember member() {
        SectMember member = new SectMember();
        member.setId(100L);
        member.setPlayerId(1L);
        member.setSectId(500L);
        member.setContribution(0L);
        return member;
    }

    private MapNode node() {
        MapNode node = new MapNode();
        node.setId(15001L);
        node.setNodeType("HERB_FIELD");
        node.setDangerLevel(3);
        return node;
    }

    private SectResourcePoint point() {
        SectResourcePoint point = new SectResourcePoint();
        point.setId(900L);
        point.setSectId(500L);
        point.setNodeId(15001L);
        point.setResourceName("灵草");
        point.setReportCount(1);
        return point;
    }
}
