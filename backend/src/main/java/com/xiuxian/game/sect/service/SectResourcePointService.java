package com.xiuxian.game.sect.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.util.JsonText;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.sect.dto.SectResourcePointResponse;
import com.xiuxian.game.sect.entity.SectMember;
import com.xiuxian.game.sect.entity.SectResourcePoint;
import com.xiuxian.game.sect.mapper.SectMapper;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.sect.mapper.SectResourcePointMapper;
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SectResourcePointService {

    private final SectResourcePointMapper resourcePointMapper;
    private final SectMemberMapper sectMemberMapper;
    private final SectMapper sectMapper;
    private final PlayerMapper playerMapper;
    private final GoalService goalService;
    private final RankingService rankingService;
    private final RealtimeEventService realtimeEventService;
    private final MapNodeMapper mapNodeMapper;
    private final GameConfigService gameConfigService;

    public SectResourcePointService(
            SectResourcePointMapper resourcePointMapper,
            SectMemberMapper sectMemberMapper,
            SectMapper sectMapper,
            PlayerMapper playerMapper,
            GoalService goalService,
            RankingService rankingService,
            RealtimeEventService realtimeEventService,
            MapNodeMapper mapNodeMapper,
            GameConfigService gameConfigService
    ) {
        this.resourcePointMapper = resourcePointMapper;
        this.sectMemberMapper = sectMemberMapper;
        this.sectMapper = sectMapper;
        this.playerMapper = playerMapper;
        this.goalService = goalService;
        this.rankingService = rankingService;
        this.realtimeEventService = realtimeEventService;
        this.mapNodeMapper = mapNodeMapper;
        this.gameConfigService = gameConfigService;
    }

    @Transactional
    public List<String> registerFromWorldAction(Long playerId, MapNode node, String actionCode, List<String> resourceTags) {
        SectMember member = currentMember(playerId);
        if (member == null || node == null || resourceTags == null || resourceTags.isEmpty()) {
            return List.of();
        }
        if (!"GATHER".equals(actionCode) && !"SCOUT".equals(actionCode) && !"SEARCH".equals(actionCode) && !"REGISTER".equals(actionCode)) {
            return List.of();
        }
        String resourceName = resourceTags.get(0);
        LocalDateTime now = LocalDateTime.now();
        SectResourcePoint existing = resourcePoint(member.getSectId(), node.getId(), resourceName);
        int contribution;
        if (existing == null) {
            SectResourcePoint point = new SectResourcePoint();
            point.setId(IdWorker.getId());
            point.setSectId(member.getSectId());
            point.setNodeId(node.getId());
            point.setResourceType(actionCode);
            point.setResourceName(resourceName);
            point.setRiskLevel(node.getDangerLevel());
            point.setTerrainType(node.getNodeType());
            point.setDiscoveredByPlayerId(playerId);
            point.setDiscoveredAt(now);
            point.setLastReportedAt(now);
            point.setReportCount(1);
            try {
                resourcePointMapper.insert(point);
                contribution = gameConfigService.requiredPositiveInt("sect.discovery_contribution");
            } catch (DuplicateKeyException exception) {
                existing = resourcePoint(member.getSectId(), node.getId(), resourceName);
                if (existing == null) {
                    throw exception;
                }
                resourcePointMapper.markReported(existing.getId(), now);
                contribution = gameConfigService.requiredPositiveInt("sect.report_contribution");
            }
        } else {
            resourcePointMapper.markReported(existing.getId(), now);
            contribution = gameConfigService.requiredPositiveInt("sect.report_contribution");
        }
        sectMemberMapper.addContribution(member.getId(), contribution);
        sectMapper.addFund(member.getSectId(), contribution);
        goalService.recordAction(playerId, "SECT_CONTRIBUTION", contribution,
                JsonText.of("source", "SECT_RESOURCE_POINT", "nodeId", String.valueOf(node.getId()), "resourceName", resourceName));
        rankingService.evict("sect");
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.SECT_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.GOALS_UPDATED);
        return List.of("宗门资源点：" + resourceName + "已登记，贡献 +" + contribution);
    }

    private SectResourcePoint resourcePoint(Long sectId, Long nodeId, String resourceName) {
        return resourcePointMapper.selectOne(new LambdaQueryWrapper<SectResourcePoint>()
                .eq(SectResourcePoint::getSectId, sectId)
                .eq(SectResourcePoint::getNodeId, nodeId)
                .eq(SectResourcePoint::getResourceName, resourceName)
                .last("LIMIT 1"));
    }

    public List<SectResourcePointResponse> list(Long playerId) {
        SectMember member = requireMember(playerId);
        return resourcePointMapper.selectList(new LambdaQueryWrapper<SectResourcePoint>()
                        .eq(SectResourcePoint::getSectId, member.getSectId())
                        .orderByDesc(SectResourcePoint::getLastReportedAt)
                        .last("LIMIT 20"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private SectResourcePointResponse toResponse(SectResourcePoint point) {
        Player discoverer = playerMapper.selectById(point.getDiscoveredByPlayerId());
        MapNode node = point.getNodeId() == null ? null : mapNodeMapper.selectById(point.getNodeId());
        return new SectResourcePointResponse(
                point.getId(),
                point.getNodeId(),
                node == null ? "" : node.getName(),
                point.getResourceType(),
                point.getResourceName(),
                point.getTerrainType(),
                terrainName(point.getTerrainType()),
                point.getRiskLevel(),
                discoverer == null ? "同门" : discoverer.getNickname(),
                point.getDiscoveredAt(),
                point.getLastReportedAt(),
                point.getReportCount(),
                "/world"
        );
    }

    private SectMember currentMember(Long playerId) {
        return sectMemberMapper.selectOne(new LambdaQueryWrapper<SectMember>()
                .eq(SectMember::getPlayerId, playerId)
                .last("LIMIT 1"));
    }

    private SectMember requireMember(Long playerId) {
        SectMember member = currentMember(playerId);
        if (member == null) {
            throw new com.xiuxian.game.common.web.BusinessException("尚未加入宗门");
        }
        return member;
    }

    private String terrainName(String terrain) {
        return switch (terrain == null ? "" : terrain) {
            case "forest" -> "青木林";
            case "mountain" -> "金锋山";
            case "water" -> "碧水泽";
            case "wasteland" -> "炎荒地";
            case "ruins" -> "古遗迹";
            case "plain" -> "厚土原";
            default -> "未知";
        };
    }
}
