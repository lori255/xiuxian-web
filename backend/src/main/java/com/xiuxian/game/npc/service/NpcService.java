package com.xiuxian.game.npc.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.npc.dto.NpcChallengeResponse;
import com.xiuxian.game.npc.dto.NpcSpawnResponse;
import com.xiuxian.game.npc.entity.NpcSpawn;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcSpawnMapper;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.world.entity.MapRegion;
import com.xiuxian.game.world.mapper.MapRegionMapper;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class NpcService {

    private final NpcTemplateMapper npcTemplateMapper;
    private final NpcSpawnMapper npcSpawnMapper;
    private final StringRedisTemplate redisTemplate;
    private final PlayerService playerService;
    private final MapRegionMapper mapRegionMapper;

    public NpcService(NpcTemplateMapper npcTemplateMapper, NpcSpawnMapper npcSpawnMapper, StringRedisTemplate redisTemplate, PlayerService playerService, MapRegionMapper mapRegionMapper) {
        this.npcTemplateMapper = npcTemplateMapper;
        this.npcSpawnMapper = npcSpawnMapper;
        this.redisTemplate = redisTemplate;
        this.playerService = playerService;
        this.mapRegionMapper = mapRegionMapper;
    }

    public List<NpcTemplate> listTemplates() {
        return npcTemplateMapper.selectList(null);
    }

    public NpcTemplate requireTemplate(Long templateId) {
        NpcTemplate template = npcTemplateMapper.selectById(templateId);
        if (template == null) {
            throw new BusinessException("NPC 模板不存在");
        }
        return template;
    }

    public List<NpcChallengeResponse> listChallenges(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        int playerPower = playerService.effectiveStats(player).powerScore();
        return npcTemplateMapper.selectList(null)
                .stream()
                .map(template -> toChallengeResponse(template, playerPower, primarySpawn(template.getId())))
                .sorted(Comparator.comparing(NpcChallengeResponse::powerScore))
                .toList();
    }

    public List<NpcSpawnResponse> listSpawns() {
        return npcSpawnMapper.selectList(null).stream()
                .map(this::toSpawnResponse)
                .toList();
    }

    public List<NpcSpawnResponse> refreshSpawns() {
        List<NpcSpawn> spawns = npcSpawnMapper.selectList(new LambdaQueryWrapper<NpcSpawn>().orderByAsc(NpcSpawn::getRegionId));
        for (NpcSpawn spawn : spawns) {
            redisTemplate.opsForValue().set(spawnKey(spawn.getId()), String.valueOf(spawn.getMaxCount()));
        }
        return spawns.stream().map(this::toSpawnResponse).toList();
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 10_000)
    public void scheduledRefresh() {
        refreshSpawns();
    }

    private NpcSpawnResponse toSpawnResponse(NpcSpawn spawn) {
        NpcTemplate template = npcTemplateMapper.selectById(spawn.getTemplateId());
        int aliveCount = parseAliveCount(redisTemplate.opsForValue().get(spawnKey(spawn.getId())), spawn.getMaxCount());
        return new NpcSpawnResponse(
                spawn.getId(),
                spawn.getTemplateId(),
                template == null ? "未知 NPC" : template.getName(),
                template == null ? "UNKNOWN" : template.getNpcType(),
                template == null ? "QI_REFINING" : template.getRealm(),
                template == null ? 1 : template.getRealmLevel(),
                spawn.getRegionId(),
                aliveCount,
                spawn.getMaxCount(),
                spawn.getRespawnSeconds()
        );
    }

    private int parseAliveCount(String rawValue, int fallback) {
        if (rawValue == null || rawValue.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(rawValue);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private NpcChallengeResponse toChallengeResponse(NpcTemplate template, int playerPower, NpcSpawn spawn) {
        int npcPower = npcPower(template);
        MapRegion region = spawn == null ? null : mapRegionMapper.selectById(spawn.getRegionId());
        String level;
        String recommendation;
        if (npcPower <= playerPower * 0.85) {
            level = "SAFE";
            recommendation = "稳妥挑战";
        } else if (npcPower <= playerPower * 1.15) {
            level = "EVEN";
            recommendation = "势均力敌";
        } else if (npcPower <= playerPower * 1.45) {
            level = "DANGER";
            recommendation = "风险较高";
        } else {
            level = "AVOID";
            recommendation = "暂避锋芒";
        }
        return new NpcChallengeResponse(
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getNpcType(),
                template.getRealm(),
                template.getRealmLevel(),
                template.getMaxHp(),
                template.getMaxMp(),
                template.getAttack(),
                template.getDefense(),
                npcPower,
                playerPower,
                spawn == null ? null : spawn.getRegionId(),
                region == null ? "未知区域" : region.getName(),
                region == null ? template.getRealm() : region.getMinRealm(),
                region == null ? null : region.getRiskLevel(),
                level,
                recommendation,
                template.getProfileText(),
                template.getOpeningLine(),
                template.getDefeatLine(),
                template.getVictoryLine()
        );
    }

    private NpcSpawn primarySpawn(Long templateId) {
        return npcSpawnMapper.selectList(new LambdaQueryWrapper<NpcSpawn>()
                        .eq(NpcSpawn::getTemplateId, templateId)
                        .orderByAsc(NpcSpawn::getRegionId)
                        .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElse(null);
    }

    private int npcPower(NpcTemplate template) {
        return playerService.combatPower(
                template.getMaxHp(),
                template.getMaxMp(),
                template.getAttack(),
                template.getDefense(),
                template.getRealm(),
                template.getRealmLevel()
        );
    }

    private String spawnKey(Long spawnId) {
        return "world:npc:spawn:" + spawnId + ":alive";
    }
}
