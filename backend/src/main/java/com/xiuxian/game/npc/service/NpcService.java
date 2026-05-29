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
import java.util.Comparator;
import java.util.List;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class NpcService {

    private final NpcTemplateMapper npcTemplateMapper;
    private final NpcSpawnMapper npcSpawnMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PlayerService playerService;

    public NpcService(NpcTemplateMapper npcTemplateMapper, NpcSpawnMapper npcSpawnMapper, RedisTemplate<String, Object> redisTemplate, PlayerService playerService) {
        this.npcTemplateMapper = npcTemplateMapper;
        this.npcSpawnMapper = npcSpawnMapper;
        this.redisTemplate = redisTemplate;
        this.playerService = playerService;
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
        int playerPower = playerPower(player);
        return npcTemplateMapper.selectList(null)
                .stream()
                .map(template -> toChallengeResponse(template, playerPower))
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
            redisTemplate.opsForValue().set(spawnKey(spawn.getId()), spawn.getMaxCount());
        }
        return spawns.stream().map(this::toSpawnResponse).toList();
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 10_000)
    public void scheduledRefresh() {
        refreshSpawns();
    }

    private NpcSpawnResponse toSpawnResponse(NpcSpawn spawn) {
        NpcTemplate template = npcTemplateMapper.selectById(spawn.getTemplateId());
        Integer aliveCount = (Integer) redisTemplate.opsForValue().get(spawnKey(spawn.getId()));
        if (aliveCount == null) {
            aliveCount = spawn.getMaxCount();
        }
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

    private NpcChallengeResponse toChallengeResponse(NpcTemplate template, int playerPower) {
        int npcPower = npcPower(template);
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
                level,
                recommendation
        );
    }

    private int playerPower(Player player) {
        return (int) Math.round(
                player.getMaxHp() * 0.35
                        + player.getMaxMp() * 0.2
                        + player.getAttack() * 6.0
                        + player.getDefense() * 5.0
                        + playerService.realmIndex(player.getRealm()) * 180.0
                        + Math.max(1, player.getRealmLevel()) * 30.0
        );
    }

    private int npcPower(NpcTemplate template) {
        return (int) Math.round(
                template.getMaxHp() * 0.35
                        + template.getMaxMp() * 0.2
                        + template.getAttack() * 6.0
                        + template.getDefense() * 5.0
                        + playerService.realmIndex(template.getRealm()) * 180.0
                        + Math.max(1, template.getRealmLevel()) * 30.0
        );
    }

    private String spawnKey(Long spawnId) {
        return "world:npc:spawn:" + spawnId + ":alive";
    }
}
