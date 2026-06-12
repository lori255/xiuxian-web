package com.xiuxian.game.player.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.entity.PlayerTitle;
import com.xiuxian.game.achievement.entity.TitleTemplate;
import com.xiuxian.game.achievement.mapper.PlayerTitleMapper;
import com.xiuxian.game.achievement.mapper.TitleTemplateMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.dto.ItemCatalogSourceResponse;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.player.dto.EquipmentResponse;
import com.xiuxian.game.player.dto.ForgetSkillResponse;
import com.xiuxian.game.player.dto.PlayerInspectResponse;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.player.dto.SpiritRootEffectResponse;
import com.xiuxian.game.player.dto.StatusEffectResponse;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.PathTemplate;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerEquipment;
import com.xiuxian.game.player.entity.PlayerPath;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.PlayerStatusEffect;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.entity.SkillEffect;
import com.xiuxian.game.player.entity.SkillManual;
import com.xiuxian.game.player.mapper.PathTemplateMapper;
import com.xiuxian.game.player.mapper.PlayerEquipmentMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerPathMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.PlayerStatusEffectMapper;
import com.xiuxian.game.player.mapper.SkillEffectMapper;
import com.xiuxian.game.player.mapper.SkillManualMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.realm.service.RealmService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerService {
    // 角色等级/恢复速率等玩法调参统一存放在 game_config，可由 GM 后台调整。
    // 脱战自然（呼吸）恢复速率，明显低于闭关。任何读取面板的时刻按真实流逝时间惰性结算，
    // 离线/在线一致，无需前端轮询。
    private static final String SLOT_ACTIVE = "ACTIVE";
    private static final String SLOT_PASSIVE = "PASSIVE";
    private static final String SLOT_NATAL = "NATAL";

    private final PlayerMapper playerMapper;
    private final SkillMapper skillMapper;
    private final SkillEffectMapper skillEffectMapper;
    private final SkillManualMapper skillManualMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final PlayerStatusEffectMapper statusEffectMapper;
    private final PlayerEquipmentMapper playerEquipmentMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final ItemCatalogSourceService itemCatalogSourceService;
    private final com.xiuxian.game.effect.service.ItemEffectExecutionService itemEffectExecutionService;
    private final PlayerTitleMapper playerTitleMapper;
    private final TitleTemplateMapper titleTemplateMapper;
    private final PlayerPathMapper playerPathMapper;
    private final PathTemplateMapper pathTemplateMapper;
    private final ObjectMapper objectMapper;
    private final GameConfigService gameConfigService;
    private final RealmService realmService;
    private final RealtimeEventService realtimeEventService;
    private final com.xiuxian.game.natal.service.NatalArtifactEffectService natalArtifactEffectService;

    public PlayerService(
            PlayerMapper playerMapper,
            SkillMapper skillMapper,
            SkillEffectMapper skillEffectMapper,
            SkillManualMapper skillManualMapper,
            PlayerSkillMapper playerSkillMapper,
            PlayerStatusEffectMapper statusEffectMapper,
            PlayerEquipmentMapper playerEquipmentMapper,
            ItemTemplateMapper itemTemplateMapper,
            ItemCatalogSourceService itemCatalogSourceService,
            com.xiuxian.game.effect.service.ItemEffectExecutionService itemEffectExecutionService,
            PlayerTitleMapper playerTitleMapper,
            TitleTemplateMapper titleTemplateMapper,
            PlayerPathMapper playerPathMapper,
            PathTemplateMapper pathTemplateMapper,
            ObjectMapper objectMapper,
            GameConfigService gameConfigService,
            RealmService realmService,
            RealtimeEventService realtimeEventService,
            com.xiuxian.game.natal.service.NatalArtifactEffectService natalArtifactEffectService
    ) {
        this.playerMapper = playerMapper;
        this.skillMapper = skillMapper;
        this.skillEffectMapper = skillEffectMapper;
        this.skillManualMapper = skillManualMapper;
        this.playerSkillMapper = playerSkillMapper;
        this.statusEffectMapper = statusEffectMapper;
        this.playerEquipmentMapper = playerEquipmentMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.itemCatalogSourceService = itemCatalogSourceService;
        this.itemEffectExecutionService = itemEffectExecutionService;
        this.playerTitleMapper = playerTitleMapper;
        this.titleTemplateMapper = titleTemplateMapper;
        this.playerPathMapper = playerPathMapper;
        this.pathTemplateMapper = pathTemplateMapper;
        this.objectMapper = objectMapper;
        this.gameConfigService = gameConfigService;
        this.realmService = realmService;
        this.realtimeEventService = realtimeEventService;
        this.natalArtifactEffectService = natalArtifactEffectService;
    }

    public int maxSkillLevel() {
        return gameConfigService.requiredPositiveInt("player.max_skill_level");
    }

    public int maxEquipmentLevel() {
        return gameConfigService.requiredPositiveInt("equipment.max_level");
    }

    public Player requirePlayer(Long playerId) {
        Player player = playerMapper.selectById(playerId);
        if (player == null || Integer.valueOf(1).equals(player.getDeleted())) {
            throw new BusinessException("角色不存在");
        }
        return player;
    }

    public Player lockPlayerForUpdate(Long playerId) {
        Player player = playerMapper.selectByIdForUpdate(playerId);
        if (player == null || Integer.valueOf(1).equals(player.getDeleted())) {
            throw new BusinessException("角色不存在");
        }
        return player;
    }

    public Player findByUsername(String username) {
        return playerMapper.selectOne(new LambdaQueryWrapper<Player>().eq(Player::getUsername, username));
    }

    public Player findByNickname(String nickname) {
        return playerMapper.selectOne(new LambdaQueryWrapper<Player>().eq(Player::getNickname, nickname));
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
        player.setRole("PLAYER");
        player.setNickname(nickname == null || nickname.isBlank() ? username : nickname);
        player.setSpiritRoot(spiritRoot == null || spiritRoot.isBlank() || "RANDOM".equalsIgnoreCase(spiritRoot)
                ? SpiritRootProfile.random().code()
                : SpiritRootProfile.of(spiritRoot).code());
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
        Skill initialSkill = initialAttackSkillFor(player);
        if (initialSkill != null) {
            equipInitialSkill(player.getId(), initialSkill, true);
        }
        return player;
    }

    public PlayerProfileResponse profile(Long playerId) {
        return toProfile(requirePlayer(playerId));
    }

    public PlayerInspectResponse inspect(Long targetPlayerId) {
        Player player = requirePlayer(targetPlayerId);
        EffectivePlayerStats stats = effectiveStats(player);
        return new PlayerInspectResponse(
                player.getId(),
                player.getNickname(),
                player.getSpiritRoot(),
                player.getRealm(),
                player.getRealmLevel(),
                stats.hp(),
                stats.maxHp(),
                stats.mp(),
                stats.maxMp(),
                stats.attack(),
                stats.defense(),
                stats.powerScore(),
                equipment(player.getId())
        );
    }

    /**
     * 拉取角色面板时按真实流逝时间结算一次脱战自然恢复（仅非闭关状态），再返回最新面板。
     * 惰性结算：离线多久回多久（封顶到缺失值），不依赖前端轮询。
     */
    @Transactional
    public PlayerProfileResponse profileWithNaturalRecovery(Long playerId) {
        Player player = requirePlayer(playerId);
        settleNaturalRecovery(player);
        return toProfile(player);
    }

    private void settleNaturalRecovery(Player player) {
        if ("CULTIVATING".equals(player.getCultivationStatus()) || "RESTING".equals(player.getCultivationStatus())) {
            // 闭关/打坐出关时单独结算气血灵力，此处避免双重恢复。
            return;
        }
        LocalDateTime previous = player.getLastOnlineAt();
        if (previous == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        long elapsed = java.time.Duration.between(previous, now).toSeconds();
        if (elapsed <= 0) {
            return;
        }
        EffectivePlayerStats stats = effectiveStats(player);
        int recoverHp = naturalVitalRecovery(stats.maxHp(), stats.hp(),
                gameConfigService.requiredDouble("player.natural_hp_recovery_ratio_per_hour"), elapsed);
        int recoverMp = naturalVitalRecovery(stats.maxMp(), stats.mp(),
                gameConfigService.requiredDouble("player.natural_mp_recovery_ratio_per_hour"), elapsed);
        if (recoverHp <= 0 && recoverMp <= 0) {
            // 不足以恢复整数点时，保留 lastOnlineAt，让时间继续累积到下一次结算。
            return;
        }
        int updated = playerMapper.recoverIdleVitals(player.getId(), recoverHp, recoverMp, stats.maxHp(), stats.maxMp(), previous, now);
        if (updated == 1) {
            player.setHp(Math.min(stats.maxHp(), player.getHp() + recoverHp));
            player.setMp(Math.min(stats.maxMp(), player.getMp() + recoverMp));
            player.setLastOnlineAt(now);
        }
    }

    private int naturalVitalRecovery(Integer max, Integer current, double ratePerHour, long seconds) {
        int maxValue = Math.max(1, max == null ? 1 : max);
        int currentValue = Math.max(0, current == null ? 0 : current);
        int missing = Math.max(0, maxValue - currentValue);
        if (missing <= 0) {
            return 0;
        }
        int recovered = (int) Math.floor(maxValue * ratePerHour * seconds / 3600.0);
        return Math.min(missing, Math.max(0, recovered));
    }

    public PlayerProfileResponse toProfile(Player player) {
        EffectivePlayerStats stats = effectiveStats(player);
        List<PlayerSkill> playerSkills = playerSkillMapper.selectList(
                new LambdaQueryWrapper<PlayerSkill>().eq(PlayerSkill::getPlayerId, player.getId())
        );
        Map<Long, Skill> skillById = skillsById(playerSkills);
        Map<Long, List<SkillEffect>> effectsBySkillId = skillEffectsBySkillId(skillById.keySet());
        List<SkillResponse> skills = new ArrayList<>();
        for (PlayerSkill playerSkill : playerSkills) {
            Skill skill = skillById.get(playerSkill.getSkillId());
            if (skill != null) {
                skills.add(toSkillResponse(skill, playerSkill, effectsBySkillId.getOrDefault(skill.getId(), List.of())));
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
        List<EquipmentResponse> equipment = equipment(player.getId());
        return new PlayerProfileResponse(
                player.getId(),
                player.getUsername(),
                normalizedRole(player),
                player.getNickname(),
                player.getSpiritRoot(),
                spiritRootEffectResponse(player),
                player.getRealm(),
                player.getRealmLevel(),
                player.getExp(),
                nextBreakthroughExp(player),
                stats.hp(),
                stats.maxHp(),
                stats.mp(),
                stats.maxMp(),
                stats.attack(),
                stats.defense(),
                stats.powerScore(),
                player.getSpiritStone(),
                player.getCurrentRegionId(),
                cultivationStatus(player),
                player.getCultivationStartedAt() == null ? null : player.getCultivationStartedAt().toString(),
                skills,
                statusEffects,
                equipment
        );
    }

    public boolean isAdmin(Long playerId) {
        return "ADMIN".equals(normalizedRole(requirePlayer(playerId)));
    }

    private String normalizedRole(Player player) {
        return player.getRole() == null || player.getRole().isBlank() ? "PLAYER" : player.getRole();
    }

    public List<SkillResponse> skillCatalog(Long playerId) {
        Player player = requirePlayer(playerId);
        List<PlayerSkill> learned = playerSkillMapper.selectList(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId));
        Map<Long, PlayerSkill> learnedBySkillId = learned.stream()
                .collect(Collectors.toMap(PlayerSkill::getSkillId, Function.identity(), (left, right) -> left));
        List<Skill> skills = skillMapper.selectList(new LambdaQueryWrapper<Skill>()
                .orderByAsc(Skill::getRealmRequired)
                .orderByAsc(Skill::getId));
        Map<Long, List<SkillEffect>> effectsBySkillId = skillEffectsBySkillId(skills.stream()
                .map(Skill::getId)
                .filter(id -> id != null)
                .collect(Collectors.toSet()));
        Map<Long, SkillManual> manualBySkillId = skillManualsBySkillId(skills.stream()
                .map(Skill::getId)
                .filter(id -> id != null)
                .collect(Collectors.toSet()));
        Map<Long, ItemTemplate> manualTemplateById = manualTemplatesById(manualBySkillId.values());
        Map<Long, String> manualCodeByTemplateId = manualTemplateById.values().stream()
                .filter(item -> item.getId() != null && item.getCode() != null)
                .collect(Collectors.toMap(ItemTemplate::getId, ItemTemplate::getCode, (left, ignored) -> left));
        Map<String, List<ItemCatalogSourceResponse>> sourcesByManualCode = itemCatalogSourceService.sourcesByItemCode(manualCodeByTemplateId);
        return skills.stream()
                .filter(this::isPlayerLearnable)
                .map(skill -> {
                    PlayerSkill playerSkill = learnedBySkillId.get(skill.getId());
                    ItemTemplate manual = manualTemplateFor(skill, manualBySkillId, manualTemplateById);
                    List<ItemCatalogSourceResponse> manualSources = manual == null
                            ? List.of()
                            : sourcesByManualCode.getOrDefault(manual.getCode(), List.of());
                    return toSkillResponse(skill, playerSkill, effectsBySkillId.getOrDefault(skill.getId(), List.of()), manual, manualSources);
                })
                .toList();
    }

    @Transactional
    public PlayerProfileResponse learnSkill(Long playerId, Long skillId) {
        throw new BusinessException("功法只能通过功法书或特殊渠道获得");
    }

    @Transactional
    public Skill learnSkillFromManual(Long playerId, Long manualItemTemplateId) {
        Player player = requirePlayer(playerId);
        SkillManual manual = skillManualMapper.selectOne(new LambdaQueryWrapper<SkillManual>()
                .eq(SkillManual::getItemTemplateId, manualItemTemplateId)
                .eq(SkillManual::getEnabled, 1)
                .last("LIMIT 1"));
        if (manual == null) {
            throw new BusinessException("该功法书未记录可习得功法");
        }
        Skill skill = requireSkill(manual.getSkillId());
        validatePlayerCanLearnSkill(player, skill);
        if (realmIndex(player.getRealm()) < realmIndex(skill.getRealmRequired())) {
            throw new BusinessException("境界不足，暂不能学习该功法");
        }
        if (findPlayerSkill(playerId, skill.getId()) != null) {
            throw new BusinessException("已掌握该功法");
        }
        insertPlayerSkill(playerId, skill);
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.RANKING_UPDATED);
        return skill;
    }

    @Transactional
    public PlayerProfileResponse equipSkill(Long playerId, Long skillId) {
        Player player = requirePlayer(playerId);
        PlayerSkill playerSkill = findPlayerSkill(playerId, skillId);
        if (playerSkill == null) {
            throw new BusinessException("未掌握该功法");
        }
        Skill skill = requireSkill(skillId);
        validatePlayerCanUseSkill(player, skill);
        String slotType = skillSlotType(skill);
        long equippedCount = equippedSkillSlotCount(playerId, skillId, slotType);
        if (equippedCount >= maxSkillSlots(slotType)) {
            throw new BusinessException(SLOT_PASSIVE.equals(slotType) ? "被动功法栏已满" : "主动功法栏已满");
        }
        int updated = playerSkillMapper.equip(playerId, skillId, slotType);
        if (updated != 1) {
            throw new BusinessException("功法装配失败");
        }
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.RANKING_UPDATED);
        return toProfile(requirePlayer(playerId));
    }

    @Transactional
    public PlayerProfileResponse unequipSkill(Long playerId, Long skillId) {
        PlayerSkill playerSkill = findPlayerSkill(playerId, skillId);
        if (playerSkill == null) {
            throw new BusinessException("未掌握该功法");
        }
        int updated = playerSkillMapper.unequip(playerId, skillId);
        if (updated != 1) {
            throw new BusinessException("功法卸下失败");
        }
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.RANKING_UPDATED);
        return toProfile(requirePlayer(playerId));
    }

    @Transactional
    public ForgetSkillResponse forgetSkill(Long playerId, Long skillId) {
        Player player = requirePlayer(playerId);
        if (isInCultivation(player)) {
            throw new BusinessException("闭关中不能遗忘功法");
        }
        PlayerSkill playerSkill = findPlayerSkill(playerId, skillId);
        if (playerSkill == null) {
            throw new BusinessException("未掌握该功法");
        }
        Skill skill = requireSkill(skillId);
        int level = safeSkillLevel(playerSkill);
        long refundedExp = skillUpgradeRefundExp(skill, level);
        long refundedSpiritStone = skillUpgradeRefundSpiritStone(skill, level);
        if (playerSkillMapper.deleteOwnedSkill(playerId, skillId) != 1) {
            throw new BusinessException("功法遗忘失败");
        }
        if ((refundedExp > 0 || refundedSpiritStone > 0)
                && playerMapper.refundSkillResources(playerId, refundedExp, refundedSpiritStone) != 1) {
            throw new BusinessException("功法返还失败");
        }
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.RANKING_UPDATED);
        return new ForgetSkillResponse(
                skill.getId(),
                skill.getCode(),
                skill.getName(),
                refundedExp,
                refundedSpiritStone,
                toProfile(requirePlayer(playerId))
        );
    }

    @Transactional
    public PlayerProfileResponse upgradeSkill(Long playerId, Long skillId) {
        Player player = requirePlayer(playerId);
        PlayerSkill playerSkill = findPlayerSkill(playerId, skillId);
        if (playerSkill == null) {
            throw new BusinessException("未掌握该功法");
        }
        int level = safeSkillLevel(playerSkill);
        if (level >= maxSkillLevel()) {
            throw new BusinessException("功法已修至当前上限");
        }
        Skill skill = requireSkill(skillId);
        validatePlayerCanUseSkill(player, skill);
        long expCost = upgradeExpCost(skill, level);
        long stoneCost = upgradeSpiritStoneCost(skill, level);
        int spent = playerMapper.spendForSkill(playerId, expCost, stoneCost);
        if (spent != 1) {
            throw new BusinessException("修为或灵石不足，无法升级");
        }
        int upgraded = playerSkillMapper.upgrade(playerId, skillId, level, maxSkillLevel());
        if (upgraded != 1) {
            throw new BusinessException("功法状态已变化，请重试");
        }
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.RANKING_UPDATED);
        return toProfile(requirePlayer(playerId));
    }

    public EffectivePlayerStats effectiveStats(Player player) {
        com.xiuxian.game.natal.service.NatalArtifactEffect natal = natalArtifactEffectService.effect(player.getId());
        EquipmentEffect total = totalEquipmentEffect(player.getId())
                .plus(totalTitleEffect(player.getId()))
                .plus(totalSkillPassiveEffect(player.getId()))
                .plus(totalPathEffect(player.getId()))
                .plus(spiritRootEffect(player))
                .plus(new EquipmentEffect("", natal.hpBonus(), natal.mpBonus(), natal.attackBonus(), natal.defenseBonus()));
        SpiritRootProfile root = SpiritRootProfile.of(player.getSpiritRoot());
        EffectivePlayerStats stats = EffectivePlayerStats.from(player, total, 0,
                root.hpPercentBonus() + natal.hpPercent(),
                root.mpPercentBonus() + natal.mpPercent(),
                root.attackPercentBonus() + natal.attackPercent(),
                root.defensePercentBonus() + natal.defensePercent());
        return new EffectivePlayerStats(
                stats.hp(),
                stats.maxHp(),
                stats.mp(),
                stats.maxMp(),
                stats.attack(),
                stats.defense(),
                combatPower(
                        stats.maxHp(),
                        stats.maxMp(),
                        stats.attack(),
                        stats.defense(),
                        player.getRealm(),
                        player.getRealmLevel()
                ));
    }

    public int combatPower(int maxHp, int maxMp, int attack, int defense, String realm, int realmLevel) {
        // 灵力权重偏低会让大量「补灵力」护符战力贡献近乎为零，上调以让护符槽位更有意义（可热调）。
        double mpWeight = gameConfigService.doubleValue("combat.power.mp_weight", 0.6);
        return (int) Math.round(
                maxHp * 0.35
                        + maxMp * mpWeight
                        + Math.max(1, attack) * 6.0
                        + Math.max(0, defense) * 5.0
                        + realmIndex(realm) * 180.0
                        + Math.max(1, realmLevel) * 30.0
        );
    }

    public int cultivationSkillRatePercent(Long playerId) {
        return equippedSkillPassiveEffects(playerId).stream()
                .mapToInt(SkillPassiveEffect::cultivationRatePercent)
                .sum();
    }

    public int spiritRootCultivationRatePercent(Player player) {
        SpiritRootProfile root = SpiritRootProfile.of(player == null ? null : player.getSpiritRoot());
        int realmIndex = player == null ? 0 : realmIndex(player.getRealm());
        int scalePercent = 100 + Math.max(0, realmIndex) * 20;
        return Math.round(root.cultivationRatePercent() * scalePercent / 100.0f);
    }

    public int spiritRootBreakthroughRatePercent(Player player) {
        return SpiritRootProfile.of(player == null ? null : player.getSpiritRoot()).breakthroughRatePercent();
    }

    public String spiritRootName(String spiritRoot) {
        return SpiritRootProfile.of(spiritRoot).name();
    }

    public EquipmentEffect spiritRootEffect(Player player) {
        SpiritRootProfile root = SpiritRootProfile.of(player == null ? null : player.getSpiritRoot());
        return new EquipmentEffect(
                "SPIRIT_ROOT",
                root.hpBonus(),
                root.mpBonus(),
                root.attackBonus(),
                root.defenseBonus()
        );
    }

    public SpiritRootEffectResponse spiritRootEffectResponse(Player player) {
        SpiritRootProfile root = SpiritRootProfile.of(player == null ? null : player.getSpiritRoot());
        List<String> texts = new ArrayList<>();
        texts.add("基础：气血 +" + root.hpBonus() + " / 灵力 +" + root.mpBonus() + " / 攻击 +" + root.attackBonus() + " / 防御 +" + root.defenseBonus());
        texts.add("成长：气血 +" + root.hpPercentBonus() + "% / 灵力 +" + root.mpPercentBonus() + "% / 攻击 +" + root.attackPercentBonus() + "% / 防御 +" + root.defensePercentBonus() + "%");
        texts.add("修炼 +" + spiritRootCultivationRatePercent(player) + "% / 突破 +" + root.breakthroughRatePercent() + "%");
        if (!root.affinityElements().isEmpty()) {
            texts.add("元素亲和：" + root.affinityElements().stream().map(this::elementName).collect(Collectors.joining("、")) + " 技能效果 +" + root.elementDamagePercent() + "%");
        }
        texts.add("副业亲和 +" + root.professionBonusPercent() + "% / 探索亲和 +" + root.exploreBonusPercent() + "%");
        return new SpiritRootEffectResponse(
                root.code(),
                root.name(),
                root.hpBonus(),
                root.mpBonus(),
                root.attackBonus(),
                root.defenseBonus(),
                spiritRootCultivationRatePercent(player),
                root.breakthroughRatePercent(),
                root.hpPercentBonus(),
                root.mpPercentBonus(),
                root.attackPercentBonus(),
                root.defensePercentBonus(),
                root.elementDamagePercent(),
                root.professionBonusPercent(),
                root.exploreBonusPercent(),
                root.affinityElements(),
                texts
        );
    }

    private String elementName(String element) {
        return switch (element == null ? "" : element) {
            case "METAL" -> "金";
            case "WOOD" -> "木";
            case "WATER" -> "水";
            case "FIRE" -> "火";
            case "EARTH" -> "土";
            case "WIND" -> "风";
            case "ICE" -> "冰";
            case "THUNDER" -> "雷";
            default -> element == null ? "" : element;
        };
    }

    public boolean isPassiveSkill(Skill skill) {
        return skill != null && "PASSIVE".equals(skill.getType());
    }

    public List<EquipmentResponse> equipment(Long playerId) {
        List<PlayerEquipment> equipment = playerEquipmentMapper.selectList(new LambdaQueryWrapper<PlayerEquipment>()
                .eq(PlayerEquipment::getPlayerId, playerId)
                .orderByAsc(PlayerEquipment::getSlot));
        Map<Long, ItemTemplate> templateById = itemTemplatesById(equipment);
        return equipment
                .stream()
                .map(item -> toEquipmentResponse(item, templateById.get(item.getItemTemplateId())))
                .toList();
    }

    public EquipmentEffect totalEquipmentEffect(Long playerId) {
        EquipmentEffect total = EquipmentEffect.empty("");
        List<PlayerEquipment> equipmentList = playerEquipmentMapper.selectList(new LambdaQueryWrapper<PlayerEquipment>()
                .eq(PlayerEquipment::getPlayerId, playerId));
        Map<Long, ItemTemplate> templateById = itemTemplatesById(equipmentList);
        for (PlayerEquipment equipment : equipmentList) {
            ItemTemplate template = templateById.get(equipment.getItemTemplateId());
            if (template != null && "EQUIPMENT".equals(template.getItemType()) && Integer.valueOf(1).equals(template.getEnabled())) {
                total = total.plus(instanceEquipmentEffect(equipment, template));
            }
        }
        return total;
    }

    public EquipmentEffect totalTitleEffect(Long playerId) {
        EquipmentEffect total = EquipmentEffect.empty("");
        List<PlayerTitle> titles = playerTitleMapper.selectList(new LambdaQueryWrapper<PlayerTitle>()
                .eq(PlayerTitle::getPlayerId, playerId)
                .eq(PlayerTitle::getEquipped, 1));
        Set<String> titleCodes = titles.stream()
                .map(PlayerTitle::getTitleCode)
                .filter(code -> code != null && !code.isBlank())
                .collect(Collectors.toSet());
        Map<String, TitleTemplate> templateByCode = titleCodes.isEmpty()
                ? Map.of()
                : titleTemplateMapper.selectList(new LambdaQueryWrapper<TitleTemplate>()
                        .in(TitleTemplate::getCode, titleCodes)
                        .eq(TitleTemplate::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(TitleTemplate::getCode, Function.identity(), (left, right) -> left));
        for (PlayerTitle title : titles) {
            TitleTemplate template = templateByCode.get(title.getTitleCode());
            if (template != null) {
                total = total.plus(parseTitleEffect(template.getAttrJson()));
            }
        }
        return total;
    }

    public EquipmentEffect totalSkillPassiveEffect(Long playerId) {
        EquipmentEffect total = EquipmentEffect.empty("");
        for (SkillPassiveEffect effect : equippedSkillPassiveEffects(playerId)) {
            total = total.plus(new EquipmentEffect("", effect.hp(), effect.mp(), effect.attack(), effect.defense()));
        }
        return total;
    }

    public EquipmentEffect totalPathEffect(Long playerId) {
        try {
            PlayerPath playerPath = playerPathMapper.selectById(playerId);
            if (playerPath == null) {
                return EquipmentEffect.empty("");
            }
            PathTemplate template = pathTemplateMapper.selectById(playerPath.getPathCode());
            if (template == null || template.getEnabled() == null || template.getEnabled() != 1) {
                return EquipmentEffect.empty("");
            }
            String bonusJson = template.getBonusJson();
            if (bonusJson == null || bonusJson.isBlank()) {
                return EquipmentEffect.empty("");
            }
            JsonNode root = objectMapper.readTree(bonusJson);
            if (root == null || !root.isObject()) {
                return EquipmentEffect.empty("");
            }
            int level = Math.max(1, playerPath.getLevel() == null ? 1 : playerPath.getLevel());
            int hp = root.path("hp").asInt(0) * level;
            int mp = root.path("mp").asInt(0) * level;
            int attack = root.path("attack").asInt(0) * level;
            int defense = root.path("defense").asInt(0) * level;
            return new EquipmentEffect("", hp, mp, attack, defense);
        } catch (Exception exception) {
            return EquipmentEffect.empty("");
        }
    }

    private EquipmentResponse toEquipmentResponse(PlayerEquipment equipment) {
        return toEquipmentResponse(equipment, itemTemplateMapper.selectById(equipment.getItemTemplateId()));
    }

    private EquipmentResponse toEquipmentResponse(PlayerEquipment equipment, ItemTemplate template) {
        if (template == null) {
            return new EquipmentResponse(String.valueOf(equipment.getId()), equipment.getSlot(), equipment.getItemTemplateId(), "UNKNOWN", "未知装备", "COMMON", "QI_REFINING", 1, safeDurability(equipment), safeMaxDurability(equipment), 0, 0, 0, 0, 0L, "", "{}", java.util.List.of());
        }
        EquipmentEffect effect = instanceEquipmentEffect(equipment, template);
        int level = safeEquipmentLevel(equipment);
        return new EquipmentResponse(
                String.valueOf(equipment.getId()),
                equipment.getSlot(),
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getRarity(),
                template.getRealmRequired(),
                level,
                safeDurability(equipment),
                safeMaxDurability(equipment),
                effect.hpBonus(),
                effect.mpBonus(),
                effect.attackBonus(),
                effect.defenseBonus(),
                level >= maxEquipmentLevel() ? 0L : equipmentUpgradeSpiritStoneCost(level),
                template.getDescription(),
                affixJson(equipment),
                itemEffectExecutionService.previewFor(template)
        );
    }

    private EquipmentEffect instanceEquipmentEffect(PlayerEquipment equipment, ItemTemplate template) {
        if (safeDurability(equipment) <= 0) {
            return EquipmentEffect.empty(equipment.getSlot());
        }
        EquipmentEffect base = itemEffectExecutionService.equipmentEffect(template);
        int level = safeEquipmentLevel(equipment);
        EquipmentEffect levelBonus = new EquipmentEffect(
                base.slot(),
                scaleInstanceBonus(base.hpBonus(), level),
                scaleInstanceBonus(base.mpBonus(), level),
                scaleInstanceBonus(base.attackBonus(), level),
                scaleInstanceBonus(base.defenseBonus(), level)
        );
        return base.plus(levelBonus).plus(parseEquipmentAffix(base.slot(), affixJson(equipment)));
    }

    private int scaleInstanceBonus(int baseValue, int level) {
        if (baseValue <= 0 || level <= 1) {
            return 0;
        }
        return Math.max(1, Math.round(baseValue * 0.10f * (level - 1)));
    }

    private EquipmentEffect parseEquipmentAffix(String slot, String affixJson) {
        try {
            JsonNode root = objectMapper.readTree(affixJson == null || affixJson.isBlank() ? "{}" : affixJson);
            if (root == null || !root.isObject()) {
                throw new BusinessException("装备词缀必须是对象");
            }
            root.fieldNames().forEachRemaining(field -> {
                if (!List.of("hp", "mp", "attack", "defense").contains(field)) {
                    throw new BusinessException("未知装备词缀字段：" + field);
                }
            });
            return new EquipmentEffect(
                    slot,
                    titleAttr(root, "hp"),
                    titleAttr(root, "mp"),
                    titleAttr(root, "attack"),
                    titleAttr(root, "defense")
            );
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("装备词缀配置错误");
        }
    }

    private int safeEquipmentLevel(PlayerEquipment equipment) {
        return Math.max(1, equipment.getLevel() == null ? 1 : equipment.getLevel());
    }

    private int safeDurability(PlayerEquipment equipment) {
        return Math.max(0, equipment.getDurability() == null ? safeMaxDurability(equipment) : equipment.getDurability());
    }

    private int safeMaxDurability(PlayerEquipment equipment) {
        return Math.max(1, equipment.getMaxDurability() == null ? 100 : equipment.getMaxDurability());
    }

    public long equipmentUpgradeSpiritStoneCost(int currentLevel) {
        return 120L * Math.max(1, currentLevel);
    }

    private String affixJson(PlayerEquipment equipment) {
        return equipment.getAffixJson() == null || equipment.getAffixJson().isBlank() ? "{}" : equipment.getAffixJson();
    }

    private EquipmentEffect parseTitleEffect(String attrJson) {
        try {
            JsonNode root = objectMapper.readTree(attrJson);
            if (root == null || !root.isObject()) {
                throw new BusinessException("称号属性必须是对象");
            }
            root.fieldNames().forEachRemaining(field -> {
                if (!List.of("hp", "mp", "attack", "defense").contains(field)) {
                    throw new BusinessException("未知称号属性字段：" + field);
                }
            });
            return new EquipmentEffect(
                    "",
                    titleAttr(root, "hp"),
                    titleAttr(root, "mp"),
                    titleAttr(root, "attack"),
                    titleAttr(root, "defense")
            );
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("称号属性配置错误");
        }
    }

    private int titleAttr(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null) {
            return 0;
        }
        if (!node.isInt() || node.asInt() < 0) {
            throw new BusinessException("称号属性 " + field + " 必须是非负整数");
        }
        return node.asInt();
    }

    public void requireNotInCultivation(Long playerId) {
        requireNotBusy(playerId);
    }

    public void requireNotBusy(Long playerId) {
        Player player = requirePlayer(playerId);
        if (isInCultivation(player)) {
            throw new BusinessException("正在闭关中，请先出关");
        }
        if (isResting(player)) {
            throw new BusinessException("正在打坐中，请先收功");
        }
    }

    public boolean isInCultivation(Player player) {
        return "CULTIVATING".equals(cultivationStatus(player)) && player.getCultivationStartedAt() != null;
    }

    public boolean isResting(Player player) {
        return "RESTING".equals(cultivationStatus(player)) && player.getCultivationStartedAt() != null;
    }

    public boolean isBusy(Player player) {
        return isInCultivation(player) || isResting(player);
    }

    private String cultivationStatus(Player player) {
        return player.getCultivationStatus() == null ? "IDLE" : player.getCultivationStatus();
    }

    public long nextBreakthroughExp(Player player) {
        int realmIndex = realmIndex(player.getRealm());
        return 1200L * (realmIndex + 1) * Math.max(1, player.getRealmLevel());
    }

    /**
     * 获取境界序号（用于境界比较）
     *
     * @deprecated 使用 {@link RealmService#getRealmOrder(String)} 替代
     */
    @Deprecated
    public int realmIndex(String realm) {
        return realmService.getRealmOrder(realm);
    }

    private Skill requireSkill(Long skillId) {
        Skill skill = skillMapper.selectById(skillId);
        if (skill == null) {
            throw new BusinessException("功法不存在");
        }
        return skill;
    }

    private boolean isPlayerLearnable(Skill skill) {
        return skill != null
                && !"BEAST".equals(normalize(skill.getElement()))
                // 本命技能（path_type=NATAL）只能由本命法宝锻造解锁，不可在功法页学习/遗忘/装配。
                && !"NATAL".equals(normalize(skill.getPathType()))
                && !Integer.valueOf(0).equals(skill.getEnabled());
    }

    private void validatePlayerCanLearnSkill(Player player, Skill skill) {
        if (!isPlayerLearnable(skill)) {
            throw new BusinessException("该功法不可学习");
        }
        if (!hasSkillElementAffinity(player, skill)) {
            throw new BusinessException("灵根不合，无法学习该元素功法");
        }
    }

    public void validatePlayerCanUseSkill(Player player, Skill skill) {
        if (!isPlayerLearnable(skill)) {
            throw new BusinessException("该功法不可使用");
        }
        if (!hasSkillElementAffinity(player, skill)) {
            throw new BusinessException("灵根不合，无法使用该元素功法");
        }
    }

    public boolean canUseSkillWithSpiritRoot(Player player, Skill skill) {
        return isPlayerLearnable(skill) && hasSkillElementAffinity(player, skill);
    }

    private boolean hasSkillElementAffinity(Player player, Skill skill) {
        String element = normalize(skill == null ? null : skill.getElement());
        if (element.isBlank()) {
            return true;
        }
        SpiritRootProfile root = SpiritRootProfile.of(player == null ? null : player.getSpiritRoot());
        if ("MIXED".equals(element)) {
            return Set.of("FIVE_ELEMENTS", "MIXED", "HEAVENLY", "CHAOS").contains(root.code())
                    || root.affinityElements().stream().anyMatch(element::equals);
        }
        return root.affinityElements().stream().anyMatch(element::equals);
    }

    public List<String> unequipIncompatibleSkills(Long playerId, Player player) {
        List<PlayerSkill> equippedSkills = playerSkillMapper.selectList(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getEquipped, 1));
        if (equippedSkills.isEmpty()) {
            return List.of();
        }
        Map<Long, Skill> skillById = skillsById(equippedSkills);
        List<Skill> incompatible = equippedSkills.stream()
                .map(playerSkill -> skillById.get(playerSkill.getSkillId()))
                .filter(skill -> skill != null && !canUseSkillWithSpiritRoot(player, skill))
                .toList();
        if (incompatible.isEmpty()) {
            return List.of();
        }
        String skillIdsCsv = incompatible.stream()
                .map(Skill::getId)
                .map(String::valueOf)
                .filter(id -> Pattern.matches("\\d+", id))
                .collect(Collectors.joining(","));
        if (skillIdsCsv.isBlank()) {
            return List.of();
        }
        playerSkillMapper.unequipBatch(playerId, skillIdsCsv);
        return incompatible.stream().map(Skill::getName).toList();
    }

    private int safeSkillLevel(PlayerSkill playerSkill) {
        return Math.max(1, playerSkill.getLevel() == null ? 1 : playerSkill.getLevel());
    }

    private PlayerSkill findPlayerSkill(Long playerId, Long skillId) {
        return playerSkillMapper.selectOne(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getSkillId, skillId)
                .last("LIMIT 1"));
    }

    private void insertPlayerSkill(Long playerId, Skill skill) {
        PlayerSkill playerSkill = new PlayerSkill();
        playerSkill.setId(IdWorker.getId());
        playerSkill.setPlayerId(playerId);
        playerSkill.setSkillId(skill.getId());
        playerSkill.setLevel(1);
        playerSkill.setExp(0L);
        playerSkill.setEquipped(0);
        playerSkill.setSlotType(skillSlotType(skill));
        playerSkillMapper.insert(playerSkill);
    }

    private long equippedSkillSlotCount(Long playerId, Long excludedSkillId, String slotType) {
        List<PlayerSkill> equippedSkills = playerSkillMapper.selectList(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getEquipped, 1));
        if (equippedSkills.isEmpty()) {
            return 0;
        }
        Map<Long, Skill> skillById = skillsById(equippedSkills);
        return equippedSkills.stream()
                .filter(playerSkill -> !excludedSkillId.equals(playerSkill.getSkillId()))
                // 本命技能占独立「本命」栏（slot_type=NATAL），不计入主动/被动栏位上限。
                .filter(playerSkill -> !SLOT_NATAL.equals(playerSkill.getSlotType()))
                .map(playerSkill -> skillById.get(playerSkill.getSkillId()))
                .filter(skill -> slotType.equals(skillSlotType(skill)))
                .count();
    }

    private int maxSkillSlots(String slotType) {
        if (SLOT_PASSIVE.equals(slotType)) {
            return gameConfigService.requiredPositiveInt("player.max_passive_skills");
        }
        return gameConfigService.requiredPositiveInt("player.max_active_skills");
    }

    private String skillSlotType(Skill skill) {
        return isPassiveSkill(skill) ? SLOT_PASSIVE : SLOT_ACTIVE;
    }

    private long learnExpCost(Skill skill) {
        return skill.getLearnExp() == null ? 0L : Math.max(0L, skill.getLearnExp());
    }

    private long learnSpiritStoneCost(Skill skill) {
        return skill.getLearnSpiritStone() == null ? 0L : Math.max(0L, skill.getLearnSpiritStone());
    }

    private long upgradeExpCost(Skill skill, int currentLevel) {
        long base = skill.getUpgradeExpBase() == null ? 80L : Math.max(0L, skill.getUpgradeExpBase());
        return base * Math.max(1, currentLevel);
    }

    private long upgradeSpiritStoneCost(Skill skill, int currentLevel) {
        long base = skill.getUpgradeSpiritStoneBase() == null ? 20L : Math.max(0L, skill.getUpgradeSpiritStoneBase());
        return base * Math.max(1, currentLevel);
    }

    private long skillUpgradeRefundExp(Skill skill, int currentLevel) {
        int refundPercent = gameConfigService.intValue("skill.forget_refund_percent", 30);
        return percent(totalUpgradeExpCost(skill, currentLevel), refundPercent);
    }

    private long skillUpgradeRefundSpiritStone(Skill skill, int currentLevel) {
        int refundPercent = gameConfigService.intValue("skill.forget_refund_percent", 30);
        return percent(totalUpgradeSpiritStoneCost(skill, currentLevel), refundPercent);
    }

    private long totalUpgradeExpCost(Skill skill, int currentLevel) {
        long total = 0L;
        for (int level = 1; level < Math.max(1, currentLevel); level++) {
            total += upgradeExpCost(skill, level);
        }
        return total;
    }

    private long totalUpgradeSpiritStoneCost(Skill skill, int currentLevel) {
        long total = 0L;
        for (int level = 1; level < Math.max(1, currentLevel); level++) {
            total += upgradeSpiritStoneCost(skill, level);
        }
        return total;
    }

    private long percent(long value, int percent) {
        return Math.max(0L, value) * Math.max(0, percent) / 100L;
    }

    private Map<Long, SkillManual> skillManualsBySkillId(Set<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return Map.of();
        }
        return skillManualMapper.selectList(new LambdaQueryWrapper<SkillManual>()
                        .in(SkillManual::getSkillId, skillIds)
                        .eq(SkillManual::getEnabled, 1))
                .stream()
                .filter(manual -> manual.getSkillId() != null && manual.getItemTemplateId() != null)
                .collect(Collectors.toMap(SkillManual::getSkillId, Function.identity(), (left, right) -> left));
    }

    private Map<Long, ItemTemplate> manualTemplatesById(Collection<SkillManual> manuals) {
        if (manuals == null || manuals.isEmpty()) {
            return Map.of();
        }
        Set<Long> itemTemplateIds = manuals.stream()
                .map(SkillManual::getItemTemplateId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        if (itemTemplateIds.isEmpty()) {
            return Map.of();
        }
        return itemTemplateMapper.selectBatchIds(itemTemplateIds).stream()
                .filter(item -> item.getId() != null && Integer.valueOf(1).equals(item.getEnabled()))
                .collect(Collectors.toMap(ItemTemplate::getId, Function.identity(), (left, right) -> left));
    }

    private ItemTemplate manualTemplateFor(Skill skill, Map<Long, SkillManual> manualBySkillId, Map<Long, ItemTemplate> manualTemplateById) {
        SkillManual manual = manualBySkillId.get(skill.getId());
        return manual == null ? null : manualTemplateById.get(manual.getItemTemplateId());
    }

    private SkillResponse toSkillResponse(Skill skill, PlayerSkill playerSkill) {
        return toSkillResponse(skill, playerSkill, List.of());
    }

    private SkillResponse toSkillResponse(Skill skill, PlayerSkill playerSkill, List<SkillEffect> effects) {
        return toSkillResponse(skill, playerSkill, effects, null, List.of());
    }

    private SkillResponse toSkillResponse(
            Skill skill,
            PlayerSkill playerSkill,
            List<SkillEffect> effects,
            ItemTemplate manual,
            List<ItemCatalogSourceResponse> acquisitionSources
    ) {
        int level = playerSkill == null ? 0 : safeSkillLevel(playerSkill);
        boolean learned = playerSkill != null;
        int currentEffectLevel = learned ? level : 1;
        int nextEffectLevel = learned ? Math.min(maxSkillLevel(), level + 1) : 1;
        return new SkillResponse(
                skill.getId(),
                skill.getCode(),
                skill.getName(),
                skill.getType(),
                pathType(skill),
                skill.getElement(),
                skill.getRealmRequired(),
                safeNumber(skill.getDamage()),
                safeNumber(skill.getMpCost()),
                safeNumber(skill.getCooldown()),
                skill.getDescription(),
                upgradeCostJson(skill),
                effectSummary(skill, currentEffectLevel, effects),
                effectSummary(skill, nextEffectLevel, effects),
                level,
                playerSkill != null && Integer.valueOf(1).equals(playerSkill.getEquipped()),
                learned,
                learned ? upgradeExpCost(skill, level) : learnExpCost(skill),
                learned ? upgradeSpiritStoneCost(skill, level) : learnSpiritStoneCost(skill),
                manual == null ? "" : manual.getCode(),
                manual == null ? "可通过特殊渠道或后续功法书获得" : itemCatalogSourceService.summaryFrom(acquisitionSources),
                acquisitionSources
        );
    }

    private String effectSummary(Skill skill, int level) {
        return effectSummary(skill, level, List.of());
    }

    private String effectSummary(Skill skill, int level, List<SkillEffect> effects) {
        if (!isPassiveSkill(skill)) {
            List<String> activeParts = activeEffectSummary(effects, level);
            if (!activeParts.isEmpty()) {
                return String.join(" / ", activeParts);
            }
            int value = Math.round(Math.abs(safeNumber(skill.getDamage())) * (1.0f + Math.max(0, level - 1) * 0.12f));
            if ("SUPPORT".equals(skill.getType()) || safeNumber(skill.getDamage()) < 0) {
                return "治疗 " + value;
            }
            if ("DEFENSE".equals(skill.getType())) {
                return "护盾 " + activeShieldRounds(level) + " 回合";
            }
            return "伤害 " + value;
        }
        SkillPassiveEffect effect = passiveEffect(level, effects);
        List<String> parts = new ArrayList<>();
        if (effect.hp() > 0) {
            parts.add("气血 +" + effect.hp());
        }
        if (effect.mp() > 0) {
            parts.add("灵力 +" + effect.mp());
        }
        if (effect.attack() > 0) {
            parts.add("攻击 +" + effect.attack());
        }
        if (effect.defense() > 0) {
            parts.add("防御 +" + effect.defense());
        }
        if (effect.cultivationRatePercent() > 0) {
            parts.add("修炼 +" + effect.cultivationRatePercent() + "%");
        }
        if (effect.breakthroughRatePercent() > 0) {
            parts.add("突破 +" + effect.breakthroughRatePercent() + "%");
        }
        if (effect.exploreRiskReduction() > 0) {
            parts.add("探索风险 -" + effect.exploreRiskReduction() + "%");
        }
        return parts.isEmpty() ? "被动功法" : String.join(" / ", parts);
    }

    private List<String> activeEffectSummary(List<SkillEffect> effects, int level) {
        List<String> parts = new ArrayList<>();
        for (SkillEffect effect : activeEffects(effects)) {
            int value = effectValue(effect, level);
            String type = normalize(effect.getEffectType());
            switch (type) {
                case "DAMAGE" -> {
                    if (value > 0) {
                        parts.add("伤害 " + value);
                    }
                }
                case "HEAL" -> {
                    if (value > 0) {
                        parts.add("治疗 " + value);
                    }
                }
                case "SHIELD" -> parts.add("护盾 " + value + " / " + effectDuration(effect, level) + " 回合");
                case "CONTROL" -> parts.add(controlLabel(effect) + " " + effectDuration(effect, level) + " 回合");
                case "DOT" -> parts.add("持续伤害 " + value + " / " + effectDuration(effect, level) + " 回合");
                case "HOT" -> parts.add("持续治疗 " + value + " / " + effectDuration(effect, level) + " 回合");
                case "STAT_REDUCE" -> {
                    if (value > 0) {
                        parts.add(statLabel(effect.getStatKey()) + " -" + value + " / " + effectDuration(effect, level) + " 回合");
                    }
                }
                case "MP_RESTORE" -> {
                    if (value > 0) {
                        parts.add("回灵 " + value);
                    }
                }
                case "SHIELD_BREAK" -> {
                    if (value > 0) {
                        parts.add("破盾 " + value);
                    }
                }
                default -> {
                }
            }
        }
        return parts;
    }

    private List<SkillPassiveEffect> equippedSkillPassiveEffects(Long playerId) {
        List<SkillPassiveEffect> effects = new ArrayList<>();
        List<PlayerSkill> playerSkills = playerSkillMapper.selectList(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getEquipped, 1));
        Player player = playerMapper.selectById(playerId);
        Map<Long, Skill> skillById = skillsById(playerSkills);
        Map<Long, List<SkillEffect>> effectsBySkillId = skillEffectsBySkillId(skillById.keySet());
        for (PlayerSkill playerSkill : playerSkills) {
            Skill skill = skillById.get(playerSkill.getSkillId());
            if (isPassiveSkill(skill) && canUseSkillWithSpiritRoot(player, skill)) {
                effects.add(passiveEffect(safeSkillLevel(playerSkill), effectsBySkillId.getOrDefault(skill.getId(), List.of())));
            }
        }
        return effects;
    }

    private Map<Long, List<SkillEffect>> skillEffectsBySkillId(Set<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return Map.of();
        }
        return skillEffectMapper.selectList(new LambdaQueryWrapper<SkillEffect>()
                        .in(SkillEffect::getSkillId, skillIds)
                        .eq(SkillEffect::getEnabled, 1)
                        .orderByAsc(SkillEffect::getPriority)
                        .orderByAsc(SkillEffect::getId))
                .stream()
                .collect(Collectors.groupingBy(SkillEffect::getSkillId));
    }

    private Map<Long, Skill> skillsById(List<PlayerSkill> playerSkills) {
        Set<Long> skillIds = playerSkills.stream()
                .map(PlayerSkill::getSkillId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        if (skillIds.isEmpty()) {
            return Map.of();
        }
        return skillMapper.selectBatchIds(skillIds).stream()
                .collect(Collectors.toMap(Skill::getId, Function.identity(), (left, right) -> left));
    }

    private Map<Long, ItemTemplate> itemTemplatesById(List<PlayerEquipment> equipmentList) {
        Set<Long> templateIds = equipmentList.stream()
                .map(PlayerEquipment::getItemTemplateId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        if (templateIds.isEmpty()) {
            return Map.of();
        }
        return itemTemplateMapper.selectBatchIds(templateIds).stream()
                .collect(Collectors.toMap(ItemTemplate::getId, Function.identity(), (left, right) -> left));
    }

    private SkillPassiveEffect passiveEffect(int level, List<SkillEffect> effects) {
        List<SkillEffect> passiveEffects = passiveEffects(effects);
        if (passiveEffects.isEmpty()) {
            return new SkillPassiveEffect(0, 0, 0, 0, 0, 0, 0);
        }
        int hp = 0;
        int mp = 0;
        int attack = 0;
        int defense = 0;
        int cultivationRatePercent = 0;
        int breakthroughRatePercent = 0;
        int exploreRiskReduction = 0;
        for (SkillEffect effect : passiveEffects) {
            if (!"STAT_BONUS".equals(normalize(effect.getEffectType()))) {
                continue;
            }
            int value = effectValue(effect, level);
            switch (normalize(effect.getStatKey())) {
                case "HP" -> hp += value;
                case "MP" -> mp += value;
                case "ATTACK" -> attack += value;
                case "DEFENSE" -> defense += value;
                case "CULTIVATION_RATE" -> cultivationRatePercent += value;
                case "BREAKTHROUGH_RATE" -> breakthroughRatePercent += value;
                case "EXPLORE_RISK" -> exploreRiskReduction += value;
                default -> {
                }
            }
        }
        return new SkillPassiveEffect(hp, mp, attack, defense, cultivationRatePercent, breakthroughRatePercent, exploreRiskReduction);
    }

    private List<SkillEffect> passiveEffects(List<SkillEffect> effects) {
        return effects == null ? List.of() : effects.stream()
                .filter(effect -> "PASSIVE".equals(normalize(effect.getScope())))
                .filter(effect -> !Integer.valueOf(0).equals(effect.getEnabled()))
                .toList();
    }

    private List<SkillEffect> activeEffects(List<SkillEffect> effects) {
        return effects == null ? List.of() : effects.stream()
                .filter(effect -> "ACTIVE".equals(normalize(effect.getScope())))
                .filter(effect -> !Integer.valueOf(0).equals(effect.getEnabled()))
                .toList();
    }

    private int effectValue(SkillEffect effect, int level) {
        int base = effect.getBaseValue() == null ? 0 : effect.getBaseValue();
        int perLevel = effect.getValuePerLevel() == null ? 0 : effect.getValuePerLevel();
        int value = base + perLevel * Math.max(0, level - 1);
        int percent = (effect.getPercentValue() == null ? 0 : effect.getPercentValue())
                + (effect.getPercentPerLevel() == null ? 0 : effect.getPercentPerLevel()) * Math.max(0, level - 1);
        if (percent != 0) {
            value = Math.round(value * (1.0f + percent / 100.0f));
        }
        return Math.max(0, value);
    }

    private int effectDuration(SkillEffect effect, int level) {
        int base = effect.getDurationRounds() == null ? 1 : effect.getDurationRounds();
        int perLevel = effect.getDurationPerLevel() == null ? 0 : effect.getDurationPerLevel();
        return Math.max(1, base + perLevel * Math.max(0, level - 1));
    }

    private String controlLabel(SkillEffect effect) {
        return switch (normalize(effect.getStatKey())) {
            case "STUN" -> "眩晕";
            case "ROOT" -> "定身";
            case "SILENCE" -> "封禁";
            default -> "控制";
        };
    }

    private String statLabel(String statKey) {
        return switch (normalize(statKey)) {
            case "HP" -> "气血";
            case "MP" -> "灵力";
            case "ATTACK" -> "攻击";
            case "DEFENSE" -> "防御";
            case "CULTIVATION_RATE" -> "修炼";
            case "BREAKTHROUGH_RATE" -> "突破";
            case "EXPLORE_RISK" -> "探索风险";
            default -> statKey == null ? "属性" : statKey;
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private int activeShieldRounds(int level) {
        return 1 + Math.max(0, level - 1) / 4;
    }

    private String pathType(Skill skill) {
        return skill.getPathType() == null || skill.getPathType().isBlank() ? "COMBAT" : skill.getPathType();
    }

    private String upgradeCostJson(Skill skill) {
        return String.format(
            "{\"learnExp\":%d,\"learnSpiritStone\":%d,\"upgradeExpBase\":%d,\"upgradeSpiritStoneBase\":%d}",
            skill.getLearnExp() == null ? 0 : skill.getLearnExp(),
            skill.getLearnSpiritStone() == null ? 0 : skill.getLearnSpiritStone(),
            skill.getUpgradeExpBase() == null ? 80 : skill.getUpgradeExpBase(),
            skill.getUpgradeSpiritStoneBase() == null ? 20 : skill.getUpgradeSpiritStoneBase()
        );
    }

    private int safeNumber(Integer value) {
        return value == null ? 0 : value;
    }

    private Skill initialAttackSkillFor(Player player) {
        String skillCode = initialAttackSkillCode(player == null ? null : player.getSpiritRoot());
        Skill skill = skillMapper.selectOne(new LambdaQueryWrapper<Skill>()
                .eq(Skill::getCode, skillCode)
                .eq(Skill::getEnabled, 1)
                .last("LIMIT 1"));
        if (skill != null && canUseSkillWithSpiritRoot(player, skill)) {
            return skill;
        }
        Skill fallback = skillMapper.selectById(1001L);
        if (fallback != null && canUseSkillWithSpiritRoot(player, fallback)) {
            return fallback;
        }
        throw new BusinessException("初始功法配置错误，无法匹配当前灵根");
    }

    private String initialAttackSkillCode(String spiritRoot) {
        return switch (SpiritRootProfile.of(spiritRoot).code()) {
            case "WOOD" -> "QI_WOOD_THORN";
            case "FIRE" -> "QI_FIRE_SPARK";
            case "METAL" -> "QI_METAL_EDGE";
            case "WATER" -> "QI_WATER_NEEDLE";
            case "EARTH" -> "QI_EARTH_STRIKE";
            case "WIND" -> "QI_WIND_BLADE";
            case "ICE" -> "QI_ICE_SPIKE";
            case "THUNDER" -> "QI_THUNDER_PALM";
            case "FIVE_ELEMENTS", "MIXED", "HEAVENLY", "CHAOS" -> "QI_MIXED_RIPPLE";
            default -> "BASIC_SWORD_QI";
        };
    }

    private void equipInitialSkill(Long playerId, Skill skill, boolean equipped) {
        PlayerSkill playerSkill = new PlayerSkill();
        playerSkill.setId(IdWorker.getId());
        playerSkill.setPlayerId(playerId);
        playerSkill.setSkillId(skill.getId());
        playerSkill.setLevel(1);
        playerSkill.setExp(0L);
        playerSkill.setEquipped(equipped ? 1 : 0);
        playerSkill.setSlotType(skillSlotType(skill));
        playerSkillMapper.insert(playerSkill);
    }

    private record SkillPassiveEffect(
            int hp,
            int mp,
            int attack,
            int defense,
            int cultivationRatePercent,
            int breakthroughRatePercent,
            int exploreRiskReduction
    ) {
    }
}
