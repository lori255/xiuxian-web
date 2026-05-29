package com.xiuxian.game.player.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.player.dto.StatusEffectResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.PlayerStatusEffect;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerService {

    private final PlayerMapper playerMapper;
    private final SkillMapper skillMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final PlayerStatusEffectMapper statusEffectMapper;

    public PlayerService(PlayerMapper playerMapper, SkillMapper skillMapper, PlayerSkillMapper playerSkillMapper, PlayerStatusEffectMapper statusEffectMapper) {
        this.playerMapper = playerMapper;
        this.skillMapper = skillMapper;
        this.playerSkillMapper = playerSkillMapper;
        this.statusEffectMapper = statusEffectMapper;
    }

    public Player requirePlayer(Long playerId) {
        Player player = playerMapper.selectById(playerId);
        if (player == null || Integer.valueOf(1).equals(player.getDeleted())) {
            throw new BusinessException("角色不存在");
        }
        return player;
    }

    public Player findByUsername(String username) {
        return playerMapper.selectOne(new LambdaQueryWrapper<Player>().eq(Player::getUsername, username));
    }

    public void updatePasswordHash(Long playerId, String passwordHash) {
        Player player = requirePlayer(playerId);
        player.setPasswordHash(passwordHash);
        playerMapper.updateById(player);
    }

    @Transactional
    public Player createPlayer(String username, String passwordHash, String nickname, String spiritRoot) {
        Player player = new Player();
        player.setId(IdWorker.getId());
        player.setUsername(username);
        player.setPasswordHash(passwordHash);
        player.setNickname(nickname == null || nickname.isBlank() ? username : nickname);
        player.setSpiritRoot(spiritRoot == null || spiritRoot.isBlank() ? "MIXED" : spiritRoot);
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setExp(0L);
        player.setHp(120);
        player.setMaxHp(120);
        player.setMp(80);
        player.setMaxMp(80);
        player.setAttack(18);
        player.setDefense(8);
        player.setSpiritStone(100L);
        player.setCurrentRegionId(2001L);
        player.setLastOnlineAt(LocalDateTime.now());
        player.setCultivationStatus("IDLE");
        player.setCultivationStartedAt(null);
        player.setDeleted(0);
        playerMapper.insert(player);
        equipInitialSkill(player.getId(), 1001L, true);
        equipInitialSkill(player.getId(), 1002L, false);
        return player;
    }

    public PlayerProfileResponse profile(Long playerId) {
        return toProfile(requirePlayer(playerId));
    }

    public PlayerProfileResponse toProfile(Player player) {
        List<PlayerSkill> playerSkills = playerSkillMapper.selectList(
                new LambdaQueryWrapper<PlayerSkill>().eq(PlayerSkill::getPlayerId, player.getId())
        );
        List<SkillResponse> skills = new ArrayList<>();
        for (PlayerSkill playerSkill : playerSkills) {
            Skill skill = skillMapper.selectById(playerSkill.getSkillId());
            if (skill != null) {
                skills.add(new SkillResponse(
                        skill.getId(),
                        skill.getCode(),
                        skill.getName(),
                        skill.getType(),
                        skill.getElement(),
                        skill.getDamage(),
                        skill.getMpCost(),
                        skill.getCooldown(),
                        skill.getDescription(),
                        playerSkill.getLevel(),
                        Integer.valueOf(1).equals(playerSkill.getEquipped())
                ));
            }
        }
        List<StatusEffectResponse> statusEffects = statusEffectMapper.selectList(new LambdaQueryWrapper<PlayerStatusEffect>()
                        .eq(PlayerStatusEffect::getPlayerId, player.getId())
                        .and(wrapper -> wrapper.isNull(PlayerStatusEffect::getExpiresAt)
                                .or()
                                .gt(PlayerStatusEffect::getExpiresAt, LocalDateTime.now()))
                        .orderByDesc(PlayerStatusEffect::getUpdatedAt))
                .stream()
                .map(effect -> new StatusEffectResponse(
                        effect.getEffectCode(),
                        effect.getEffectName(),
                        effect.getEffectType(),
                        effect.getStackCount(),
                        effect.getEffectValue(),
                        effect.getExpiresAt()
                ))
                .toList();
        return new PlayerProfileResponse(
                player.getId(),
                player.getUsername(),
                player.getNickname(),
                player.getSpiritRoot(),
                player.getRealm(),
                player.getRealmLevel(),
                player.getExp(),
                nextBreakthroughExp(player),
                player.getHp(),
                player.getMaxHp(),
                player.getMp(),
                player.getMaxMp(),
                player.getAttack(),
                player.getDefense(),
                player.getSpiritStone(),
                player.getCurrentRegionId(),
                cultivationStatus(player),
                player.getCultivationStartedAt() == null ? null : player.getCultivationStartedAt().toString(),
                skills,
                statusEffects
        );
    }

    public void requireNotInCultivation(Long playerId) {
        Player player = requirePlayer(playerId);
        if (isInCultivation(player)) {
            throw new BusinessException("正在闭关中，请先出关");
        }
    }

    public boolean isInCultivation(Player player) {
        return "CULTIVATING".equals(cultivationStatus(player)) && player.getCultivationStartedAt() != null;
    }

    private String cultivationStatus(Player player) {
        return player.getCultivationStatus() == null ? "IDLE" : player.getCultivationStatus();
    }

    public long nextBreakthroughExp(Player player) {
        int realmIndex = realmIndex(player.getRealm());
        return 1200L * (realmIndex + 1) * Math.max(1, player.getRealmLevel());
    }

    public int realmIndex(String realm) {
        return switch (realm) {
            case "FOUNDATION" -> 1;
            case "GOLDEN_CORE" -> 2;
            case "NASCHANT_SOUL" -> 3;
            default -> 0;
        };
    }

    private void equipInitialSkill(Long playerId, Long skillId, boolean equipped) {
        PlayerSkill playerSkill = new PlayerSkill();
        playerSkill.setId(IdWorker.getId());
        playerSkill.setPlayerId(playerId);
        playerSkill.setSkillId(skillId);
        playerSkill.setLevel(1);
        playerSkill.setExp(0L);
        playerSkill.setEquipped(equipped ? 1 : 0);
        playerSkillMapper.insert(playerSkill);
    }
}
