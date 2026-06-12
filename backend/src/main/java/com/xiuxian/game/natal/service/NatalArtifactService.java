package com.xiuxian.game.natal.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.natal.entity.NatalArtifactTemplate;
import com.xiuxian.game.natal.entity.NatalForgeLog;
import com.xiuxian.game.natal.entity.NatalForgeStageRule;
import com.xiuxian.game.natal.entity.PlayerNatalArtifact;
import com.xiuxian.game.natal.mapper.NatalArtifactTemplateMapper;
import com.xiuxian.game.natal.mapper.NatalForgeLogMapper;
import com.xiuxian.game.natal.mapper.NatalForgeStageRuleMapper;
import com.xiuxian.game.natal.mapper.PlayerNatalArtifactMapper;
import com.xiuxian.game.natal.service.dto.NatalArtifactStatusResponse;
import com.xiuxian.game.natal.service.dto.NatalForgeResultResponse;
import com.xiuxian.game.natal.service.dto.NatalStageCostView;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerPath;
import com.xiuxian.game.player.entity.PlayerSkill;
import com.xiuxian.game.player.entity.Skill;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerPathMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 本命法宝认主 / 概率锻造 / 重铸服务。
 *
 * <p>核心规则（详见 docs/superpowers/specs/2026-06-12-phase2-natal-artifact-design.md）：</p>
 * <ul>
 *   <li>认主：路线等级 ≥ natal.unlock_path_level，消耗 1 个法宝胚，按当前路线生成对应法宝；
 *       stage=0 给出每阶固定值 50% 的「胚体加成」（在 effectiveStats 中 stage<=0 不计，故此处 0 阶不加成，
 *       认主当场提示，淬至 1 阶起生效——与设计「认主当场有感」用赠送提示表达，数值上 1 阶即满额）。</li>
 *   <li>锻造：按 natal_forge_stage_rule 表消耗主材/辅料/灵石，概率升阶；失败不掉阶；
 *       fail_streak ≥ natal.pity_threshold 时必成；7 阶起失败返还半数主材与半数灵石（辅料不返还）。</li>
 *   <li>阶数上限 = 路线等级 ÷ natal.stage_per_path_level（向下取整）。</li>
 *   <li>换路线 → 法宝休眠（dormant=1）；切回唤醒；重铸本源转新路线，阶数 ×reforge_keep_percent%。</li>
 * </ul>
 */
@Service
public class NatalArtifactService {

    private static final String EMBRYO_CODE = "NATAL_EMBRYO";
    private static final String MAIN_MATERIAL_CODE = "NATAL_FORGE_BONE";
    private static final int MAX_STAGE = 10;

    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final PlayerPathMapper playerPathMapper;
    private final PlayerSkillMapper playerSkillMapper;
    private final SkillMapper skillMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final NatalArtifactTemplateMapper templateMapper;
    private final PlayerNatalArtifactMapper playerArtifactMapper;
    private final NatalForgeStageRuleMapper stageRuleMapper;
    private final NatalForgeLogMapper forgeLogMapper;
    private final GameConfigService gameConfigService;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;
    private final RealtimeEventService realtimeEventService;
    private final AchievementService achievementService;
    private final ChatService chatService;

    public NatalArtifactService(
            PlayerService playerService,
            PlayerMapper playerMapper,
            PlayerPathMapper playerPathMapper,
            PlayerSkillMapper playerSkillMapper,
            SkillMapper skillMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            NatalArtifactTemplateMapper templateMapper,
            PlayerNatalArtifactMapper playerArtifactMapper,
            NatalForgeStageRuleMapper stageRuleMapper,
            NatalForgeLogMapper forgeLogMapper,
            GameConfigService gameConfigService,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate,
            RealtimeEventService realtimeEventService,
            AchievementService achievementService,
            ChatService chatService
    ) {
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.playerPathMapper = playerPathMapper;
        this.playerSkillMapper = playerSkillMapper;
        this.skillMapper = skillMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.templateMapper = templateMapper;
        this.playerArtifactMapper = playerArtifactMapper;
        this.stageRuleMapper = stageRuleMapper;
        this.forgeLogMapper = forgeLogMapper;
        this.gameConfigService = gameConfigService;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
        this.realtimeEventService = realtimeEventService;
        this.achievementService = achievementService;
        this.chatService = chatService;
    }

    // ===== 查询 =====

    public NatalArtifactStatusResponse status(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        PlayerNatalArtifact owned = playerArtifactMapper.selectById(playerId);
        PlayerPath path = playerPathMapper.selectById(playerId);
        int pathLevel = path == null || path.getLevel() == null ? 0 : Math.max(0, path.getLevel());
        int unlockLevel = gameConfigService.intValue("natal.unlock_path_level", 6);
        int stagePerLevel = Math.max(1, gameConfigService.intValue("natal.stage_per_path_level", 3));
        int pityThreshold = Math.max(1, gameConfigService.intValue("natal.pity_threshold", 2));
        int stageCap = Math.min(MAX_STAGE, pathLevel / stagePerLevel);

        int embryoCount = ownedItemQuantity(playerId, EMBRYO_CODE);
        int mainCount = ownedItemQuantity(playerId, MAIN_MATERIAL_CODE);

        if (owned == null) {
            boolean canAwaken = path != null && pathLevel >= unlockLevel && embryoCount > 0;
            return NatalArtifactStatusResponse.notAwakened(
                    path == null ? null : path.getPathCode(),
                    pathLevel,
                    unlockLevel,
                    embryoCount,
                    canAwaken);
        }

        NatalArtifactTemplate template = requireTemplate(owned.getArtifactCode());
        boolean dormant = Integer.valueOf(1).equals(owned.getDormant());
        int stage = owned.getStage() == null ? 0 : owned.getStage();
        int failStreak = owned.getFailStreak() == null ? 0 : owned.getFailStreak();
        NatalArtifactEffectService.Bonus perStage = parseBonus(template.getPerStageBonusJson());

        NatalStageCostView nextCost = null;
        if (stage < MAX_STAGE) {
            NatalForgeStageRule rule = stageRuleMapper.selectById(stage + 1);
            if (rule != null) {
                boolean pity = failStreak >= pityThreshold;
                int auxOwned = preferredAuxOwned(playerId, template);
                nextCost = new NatalStageCostView(
                        stage + 1,
                        pity ? 100 : rule.getSuccessPercent(),
                        rule.getSuccessPercent(),
                        rule.getMainMaterialCount(),
                        rule.getAuxMaterialCount(),
                        rule.getSpiritStoneCost(),
                        Integer.valueOf(1).equals(rule.getFailRefundHalf()),
                        pity,
                        stage + 1 <= stageCap,
                        mainCount,
                        auxOwned,
                        Math.max(0, player.getSpiritStone() == null ? 0 : player.getSpiritStone()));
            }
        }

        return NatalArtifactStatusResponse.awakened(
                owned.getArtifactCode(),
                template.getName(),
                template.getDescription(),
                stage,
                stageCap,
                failStreak,
                pityThreshold,
                dormant,
                perStage.hp() * Math.max(0, stage),
                perStage.mp() * Math.max(0, stage),
                perStage.attack() * Math.max(0, stage),
                perStage.defense() * Math.max(0, stage),
                accumulatedMilestonePercent(template.getMilestonePercentJson(), stage),
                preferredAuxCodes(template),
                pathLevel,
                nextCost);
    }

    // ===== 认主 =====

    @Transactional
    public NatalArtifactStatusResponse awaken(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        withLock(playerId, () -> doAwaken(player));
        return status(playerId);
    }

    private void doAwaken(Player player) {
        Long playerId = player.getId();
        if (playerArtifactMapper.selectById(playerId) != null) {
            throw new BusinessException("已认主本命法宝，不可重复认主");
        }
        PlayerPath path = playerPathMapper.selectById(playerId);
        if (path == null || path.getPathCode() == null) {
            throw new BusinessException("尚未选择修行路线，无法认主本命法宝");
        }
        int unlockLevel = gameConfigService.intValue("natal.unlock_path_level", 6);
        int pathLevel = path.getLevel() == null ? 0 : path.getLevel();
        if (pathLevel < unlockLevel) {
            throw new BusinessException("修行路线需达到 " + unlockLevel + " 级方可认主本命法宝");
        }
        NatalArtifactTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<NatalArtifactTemplate>()
                .eq(NatalArtifactTemplate::getPathCode, path.getPathCode())
                .eq(NatalArtifactTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("当前修行路线暂无对应本命法宝");
        }
        consumeItem(playerId, EMBRYO_CODE, 1, "法宝胚不足，无法认主");

        PlayerNatalArtifact owned = new PlayerNatalArtifact();
        owned.setPlayerId(playerId);
        owned.setArtifactCode(template.getCode());
        owned.setStage(0);
        owned.setFailStreak(0);
        owned.setDormant(0);
        owned.setForgedAt(LocalDateTime.now());
        playerArtifactMapper.insert(owned);

        achievementService.recordAction(playerId, "NATAL_AWAKEN", 1, "{}");
        capVitals(playerId);
        notifyChanged(playerId);
    }

    // ===== 锻造 =====

    @Transactional
    public NatalForgeResultResponse forge(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        ForgeOutcome outcome = withLockReturning(playerId, () -> doForge(player));
        NatalArtifactStatusResponse status = status(playerId);
        return new NatalForgeResultResponse(
                outcome.success(),
                outcome.pityTriggered(),
                outcome.targetStage(),
                outcome.refundedMain(),
                outcome.refundedStone(),
                outcome.message(),
                status);
    }

    private ForgeOutcome doForge(Player player) {
        Long playerId = player.getId();
        PlayerNatalArtifact owned = playerArtifactMapper.selectById(playerId);
        if (owned == null) {
            throw new BusinessException("尚未认主本命法宝");
        }
        if (Integer.valueOf(1).equals(owned.getDormant())) {
            throw new BusinessException("本命法宝处于休眠状态，请先切回原路线或重铸本源");
        }
        int stage = owned.getStage() == null ? 0 : owned.getStage();
        if (stage >= MAX_STAGE) {
            throw new BusinessException("本命法宝已淬至圆满（10 阶）");
        }
        int targetStage = stage + 1;

        PlayerPath path = playerPathMapper.selectById(playerId);
        int pathLevel = path == null || path.getLevel() == null ? 0 : path.getLevel();
        int stagePerLevel = Math.max(1, gameConfigService.intValue("natal.stage_per_path_level", 3));
        int stageCap = Math.min(MAX_STAGE, pathLevel / stagePerLevel);
        if (targetStage > stageCap) {
            throw new BusinessException("修行路线等级不足，需达到 " + (targetStage * stagePerLevel) + " 级方可淬至 " + targetStage + " 阶");
        }

        NatalForgeStageRule rule = stageRuleMapper.selectById(targetStage);
        if (rule == null) {
            throw new BusinessException("锻造规则缺失：阶 " + targetStage);
        }
        NatalArtifactTemplate template = requireTemplate(owned.getArtifactCode());

        int pityThreshold = Math.max(1, gameConfigService.intValue("natal.pity_threshold", 2));
        int failStreak = owned.getFailStreak() == null ? 0 : owned.getFailStreak();
        boolean pity = failStreak >= pityThreshold;
        int successPercent = pity ? 100 : Math.max(0, Math.min(100, rule.getSuccessPercent()));

        // 校验并扣除材料（主材 + 偏好灵纹辅料 + 灵石）。
        int mainCount = rule.getMainMaterialCount();
        int auxCount = rule.getAuxMaterialCount();
        long stoneCost = Math.max(0, rule.getSpiritStoneCost());

        consumeItem(playerId, MAIN_MATERIAL_CODE, mainCount, "主材（玄铁法骨）不足");
        String auxCode = consumePreferredAux(playerId, template, auxCount);
        if (stoneCost > 0) {
            int spent = playerMapper.spendSpiritStone(playerId, stoneCost);
            if (spent != 1) {
                throw new BusinessException("灵石不足，无法锻造");
            }
        }

        boolean success = successPercent >= 100 || ThreadLocalRandom.current().nextInt(100) < successPercent;

        int refundedMain = 0;
        long refundedStone = 0;
        String message;
        if (success) {
            owned.setStage(targetStage);
            owned.setFailStreak(0);
            owned.setForgedAt(LocalDateTime.now());
            playerArtifactMapper.updateById(owned);
            // 7 阶自动习得本命技能；10 阶提升至 3 级。
            applyStageSkills(playerId, template, targetStage);
            achievementService.recordAction(playerId, "NATAL_FORGE_STAGE", targetStage, "{}");
            message = (pity ? "保底必成！" : "") + template.getName() + " 成功淬至 " + targetStage + " 阶";
            broadcastIfHighStage(player, template, targetStage);
            checkGrandMaster(player, targetStage);
        } else {
            owned.setFailStreak(failStreak + 1);
            playerArtifactMapper.updateById(owned);
            boolean refundHalf = Integer.valueOf(1).equals(rule.getFailRefundHalf());
            if (refundHalf) {
                refundedMain = mainCount / 2;
                refundedStone = stoneCost / 2;
                if (refundedMain > 0) {
                    grantItem(playerId, MAIN_MATERIAL_CODE, refundedMain);
                }
                if (refundedStone > 0) {
                    playerMapper.addRewardStats(playerId, 0L, refundedStone);
                }
            }
            int nextStreak = failStreak + 1;
            message = "锻造失败，法宝未受损。连续失败 " + nextStreak + "/" + pityThreshold
                    + (nextStreak >= pityThreshold ? "，下次必成" : "")
                    + (refundHalf ? "（返还半数主材与灵石）" : "");
        }

        NatalForgeLog log = new NatalForgeLog();
        log.setId(IdWorker.getId());
        log.setPlayerId(playerId);
        log.setTargetStage(targetStage);
        log.setSuccess(success ? 1 : 0);
        log.setPityTriggered(pity ? 1 : 0);
        log.setCreatedAt(LocalDateTime.now());
        forgeLogMapper.insert(log);

        capVitals(playerId);
        notifyChanged(playerId);
        return new ForgeOutcome(success, pity, targetStage, refundedMain, refundedStone, message);
    }

    // ===== 重铸本源 =====

    @Transactional
    public NatalArtifactStatusResponse reforge(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        withLock(playerId, () -> doReforge(player));
        return status(playerId);
    }

    private void doReforge(Player player) {
        Long playerId = player.getId();
        PlayerNatalArtifact owned = playerArtifactMapper.selectById(playerId);
        if (owned == null) {
            throw new BusinessException("尚未认主本命法宝");
        }
        PlayerPath path = playerPathMapper.selectById(playerId);
        if (path == null || path.getPathCode() == null) {
            throw new BusinessException("尚未选择修行路线");
        }
        NatalArtifactTemplate target = templateMapper.selectOne(new LambdaQueryWrapper<NatalArtifactTemplate>()
                .eq(NatalArtifactTemplate::getPathCode, path.getPathCode())
                .eq(NatalArtifactTemplate::getEnabled, 1)
                .last("LIMIT 1"));
        if (target == null) {
            throw new BusinessException("当前修行路线暂无对应本命法宝");
        }
        if (target.getCode().equals(owned.getArtifactCode()) && !Integer.valueOf(1).equals(owned.getDormant())) {
            throw new BusinessException("本命法宝已契合当前路线，无需重铸");
        }
        long stoneCost = Math.max(0, gameConfigService.intValue("natal.reforge_stone_cost", 5000));
        int mainCost = Math.max(0, gameConfigService.intValue("natal.reforge_main_material", 10));
        int keepPercent = Math.max(0, Math.min(100, gameConfigService.intValue("natal.reforge_keep_percent", 70)));

        consumeItem(playerId, MAIN_MATERIAL_CODE, mainCost, "主材（玄铁法骨）不足，无法重铸");
        if (stoneCost > 0) {
            int spent = playerMapper.spendSpiritStone(playerId, stoneCost);
            if (spent != 1) {
                throw new BusinessException("灵石不足，无法重铸");
            }
        }

        int oldStage = owned.getStage() == null ? 0 : owned.getStage();
        // 旧法宝技能下线（若已习得），再按新法宝在到达阶时重授。
        removeArtifactSkills(playerId, requireTemplate(owned.getArtifactCode()));

        int newStage = oldStage * keepPercent / 100;
        owned.setArtifactCode(target.getCode());
        owned.setStage(newStage);
        owned.setFailStreak(0);
        owned.setDormant(0);
        owned.setForgedAt(LocalDateTime.now());
        playerArtifactMapper.updateById(owned);
        applyStageSkills(playerId, target, newStage);

        capVitals(playerId);
        notifyChanged(playerId);
    }

    /**
     * 换路线后维护休眠状态：法宝路线与当前路线一致则唤醒，否则休眠。供 PlayerService 在切换路线后调用。
     */
    @Transactional
    public void syncDormancyWithPath(Long playerId, String currentPathCode) {
        PlayerNatalArtifact owned = playerArtifactMapper.selectById(playerId);
        if (owned == null) {
            return;
        }
        NatalArtifactTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<NatalArtifactTemplate>()
                .eq(NatalArtifactTemplate::getCode, owned.getArtifactCode())
                .last("LIMIT 1"));
        if (template == null) {
            return;
        }
        boolean shouldBeDormant = currentPathCode == null || !currentPathCode.equals(template.getPathCode());
        boolean currentlyDormant = Integer.valueOf(1).equals(owned.getDormant());
        if (shouldBeDormant == currentlyDormant) {
            return;
        }
        owned.setDormant(shouldBeDormant ? 1 : 0);
        playerArtifactMapper.updateById(owned);
        capVitals(playerId);
        notifyChanged(playerId);
    }

    // ===== 本命技能习得 =====

    private void applyStageSkills(Long playerId, NatalArtifactTemplate template, int stage) {
        JsonNode arr = readJson(template.getStageSkillJson());
        if (arr == null || !arr.isArray()) {
            return;
        }
        for (JsonNode node : arr) {
            int reqStage = node.path("stage").asInt(0);
            if (reqStage <= 0 || stage < reqStage) {
                continue;
            }
            String skillCode = node.path("skillCode").asText("");
            int levelTo = node.path("skillLevelTo").asInt(0);
            if (!skillCode.isBlank()) {
                grantNatalSkill(playerId, skillCode);
            }
            if (levelTo > 0) {
                // 形如 {"stage":10,"skillLevelTo":3}：把本法宝已习得的本命技能提升至该等级。
                upgradeNatalSkill(playerId, template, levelTo);
            }
        }
    }

    private void grantNatalSkill(Long playerId, String skillCode) {
        Skill skill = skillMapper.selectOne(new LambdaQueryWrapper<Skill>()
                .eq(Skill::getCode, skillCode)
                .last("LIMIT 1"));
        if (skill == null) {
            return;
        }
        PlayerSkill existing = playerSkillMapper.selectOne(new LambdaQueryWrapper<PlayerSkill>()
                .eq(PlayerSkill::getPlayerId, playerId)
                .eq(PlayerSkill::getSkillId, skill.getId())
                .last("LIMIT 1"));
        if (existing != null) {
            return;
        }
        PlayerSkill ps = new PlayerSkill();
        ps.setId(IdWorker.getId());
        ps.setPlayerId(playerId);
        ps.setSkillId(skill.getId());
        ps.setLevel(1);
        ps.setExp(0L);
        ps.setEquipped(1);
        ps.setSlotType("NATAL");
        playerSkillMapper.insert(ps);
    }

    private void upgradeNatalSkill(Long playerId, NatalArtifactTemplate template, int levelTo) {
        for (String code : artifactSkillCodes(template)) {
            Skill skill = skillMapper.selectOne(new LambdaQueryWrapper<Skill>()
                    .eq(Skill::getCode, code)
                    .last("LIMIT 1"));
            if (skill == null) {
                continue;
            }
            PlayerSkill ps = playerSkillMapper.selectOne(new LambdaQueryWrapper<PlayerSkill>()
                    .eq(PlayerSkill::getPlayerId, playerId)
                    .eq(PlayerSkill::getSkillId, skill.getId())
                    .last("LIMIT 1"));
            if (ps != null && (ps.getLevel() == null || ps.getLevel() < levelTo)) {
                ps.setLevel(levelTo);
                playerSkillMapper.updateById(ps);
            }
        }
    }

    private void removeArtifactSkills(Long playerId, NatalArtifactTemplate template) {
        for (String code : artifactSkillCodes(template)) {
            Skill skill = skillMapper.selectOne(new LambdaQueryWrapper<Skill>()
                    .eq(Skill::getCode, code)
                    .last("LIMIT 1"));
            if (skill == null) {
                continue;
            }
            playerSkillMapper.delete(new LambdaQueryWrapper<PlayerSkill>()
                    .eq(PlayerSkill::getPlayerId, playerId)
                    .eq(PlayerSkill::getSkillId, skill.getId()));
        }
    }

    private List<String> artifactSkillCodes(NatalArtifactTemplate template) {
        List<String> codes = new ArrayList<>();
        JsonNode arr = readJson(template.getStageSkillJson());
        if (arr != null && arr.isArray()) {
            for (JsonNode node : arr) {
                String code = node.path("skillCode").asText("");
                if (!code.isBlank()) {
                    codes.add(code);
                }
            }
        }
        return codes;
    }

    // ===== 成就 / 纪事 =====

    private void broadcastIfHighStage(Player player, NatalArtifactTemplate template, int stage) {
        if (stage >= 7) {
            chatService.broadcastSystem("【本命法宝】" + player.getNickname() + " 将 " + template.getName()
                    + " 淬至 " + stage + " 阶，本命大成在望。");
        }
    }

    private void checkGrandMaster(Player player, int stage) {
        if (stage < MAX_STAGE) {
            return;
        }
        // 「全服首位 10 阶」唯一性：用 Redis SETNX 抢占，首位者授限定称号。
        Boolean first = redisTemplate.opsForValue().setIfAbsent("natal:grandmaster:claimed", String.valueOf(player.getId()));
        achievementService.recordAction(player.getId(), "NATAL_FORGE_MAX", 1, "{}");
        if (Boolean.TRUE.equals(first)) {
            chatService.broadcastSystem("【本命圆满】" + player.getNickname() + " 成为全服首位将本命法宝淬至圆满（10 阶）的修士，得天命之称！");
        }
    }

    // ===== 法宝胚临时来源（世界 Boss） =====

    private static final List<String> WORLD_BOSS_TIER_ORDER =
            List.of("PARTICIPATE", "ASSIST", "MAIN_FORCE", "HEAVY_HIT", "VANQUISH");

    /**
     * 世界 Boss 贡献档达标后尝试赠送法宝胚（三期周本上线前的临时来源）。
     * 仅当 natal.embryo_source=WORLD_BOSS 且贡献档 ≥ natal.embryo_world_boss_min_tier 时生效；
     * 每角色一次（已认主或已持有法宝胚则不再赠送）。返回是否赠送成功，由调用方决定提示文案。
     */
    @Transactional
    public boolean tryGrantEmbryoOnWorldBossTier(Long playerId, String tierCode) {
        if (playerId == null || tierCode == null) {
            return false;
        }
        String source = gameConfigService.value("natal.embryo_source", "WORLD_BOSS");
        if (!"WORLD_BOSS".equalsIgnoreCase(source)) {
            return false;
        }
        String minTier = gameConfigService.value("natal.embryo_world_boss_min_tier", "MAIN_FORCE");
        if (tierRank(tierCode) < tierRank(minTier)) {
            return false;
        }
        // 每角色一次：已认主或背包已有法宝胚则不再赠送。
        if (playerArtifactMapper.selectById(playerId) != null) {
            return false;
        }
        if (ownedItemQuantity(playerId, EMBRYO_CODE) > 0) {
            return false;
        }
        grantItem(playerId, EMBRYO_CODE, 1);
        return true;
    }

    private int tierRank(String tierCode) {
        int idx = WORLD_BOSS_TIER_ORDER.indexOf(tierCode == null ? "" : tierCode.trim().toUpperCase());
        return idx < 0 ? Integer.MAX_VALUE : idx;
    }

    // ===== 物品 / 灵石辅助 =====

    private int ownedItemQuantity(Long playerId, String code) {
        ItemTemplate template = itemTemplateByCode(code);
        if (template == null) {
            return 0;
        }
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, template.getId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        return owned == null || owned.getQuantity() == null ? 0 : owned.getQuantity();
    }

    private void consumeItem(Long playerId, String code, int quantity, String shortageMessage) {
        if (quantity <= 0) {
            return;
        }
        ItemTemplate template = itemTemplateByCode(code);
        if (template == null) {
            throw new BusinessException("物品未开放：" + code);
        }
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, template.getId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() == null || owned.getQuantity() < quantity) {
            throw new BusinessException(shortageMessage);
        }
        int decremented = playerItemMapper.decrementQuantity(owned.getId(), playerId, quantity);
        if (decremented != 1) {
            throw new BusinessException(shortageMessage);
        }
    }

    private void grantItem(Long playerId, String code, int quantity) {
        if (quantity <= 0) {
            return;
        }
        ItemTemplate template = itemTemplateByCode(code);
        if (template == null) {
            return;
        }
        playerItemMapper.upsertQuantity(IdWorker.getId(), playerId, template.getId(), quantity, "BOUND");
    }

    /**
     * 消耗偏好灵纹辅料：按模板 preferred_aux_json 顺序，从玩家背包中凑够 auxCount 份（可跨两种偏好灵纹）。
     * 返回主要消耗的灵纹 code（用于提示）。
     */
    private String consumePreferredAux(Long playerId, NatalArtifactTemplate template, int auxCount) {
        if (auxCount <= 0) {
            return "";
        }
        List<String> codes = preferredAuxCodes(template);
        if (codes.isEmpty()) {
            throw new BusinessException("本命法宝缺少偏好灵纹配置");
        }
        int totalOwned = codes.stream().mapToInt(code -> ownedItemQuantity(playerId, code)).sum();
        if (totalOwned < auxCount) {
            throw new BusinessException("偏好灵纹辅料不足，需 " + auxCount + " 份（可用：" + String.join("、", auxNames(codes)) + "）");
        }
        int remaining = auxCount;
        String firstConsumed = "";
        for (String code : codes) {
            if (remaining <= 0) {
                break;
            }
            int owned = ownedItemQuantity(playerId, code);
            if (owned <= 0) {
                continue;
            }
            int take = Math.min(owned, remaining);
            consumeItem(playerId, code, take, "灵纹辅料不足");
            remaining -= take;
            if (firstConsumed.isBlank()) {
                firstConsumed = code;
            }
        }
        return firstConsumed;
    }

    private int preferredAuxOwned(Long playerId, NatalArtifactTemplate template) {
        return preferredAuxCodes(template).stream().mapToInt(code -> ownedItemQuantity(playerId, code)).sum();
    }

    private List<String> preferredAuxCodes(NatalArtifactTemplate template) {
        List<String> codes = new ArrayList<>();
        JsonNode arr = readJson(template.getPreferredAuxJson());
        if (arr != null && arr.isArray()) {
            for (JsonNode node : arr) {
                String code = node.asText("");
                if (!code.isBlank()) {
                    codes.add(code);
                }
            }
        }
        return codes;
    }

    private List<String> auxNames(List<String> codes) {
        List<String> names = new ArrayList<>();
        for (String code : codes) {
            ItemTemplate template = itemTemplateByCode(code);
            names.add(template == null ? code : template.getName());
        }
        return names;
    }

    private ItemTemplate itemTemplateByCode(String code) {
        return itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .last("LIMIT 1"));
    }

    // ===== 通用辅助 =====

    private NatalArtifactTemplate requireTemplate(String code) {
        NatalArtifactTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<NatalArtifactTemplate>()
                .eq(NatalArtifactTemplate::getCode, code)
                .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("本命法宝模板缺失：" + code);
        }
        return template;
    }

    private void capVitals(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        var stats = playerService.effectiveStats(player);
        playerMapper.capVitals(playerId, stats.maxHp(), stats.maxMp());
    }

    private void notifyChanged(Long playerId) {
        realtimeEventService.sendPlayerChanged(playerId, RealtimeEventService.RANKING_UPDATED);
    }

    private NatalArtifactEffectService.Bonus parseBonus(String bonusJson) {
        JsonNode root = readJson(bonusJson);
        if (root == null || !root.isObject()) {
            return new NatalArtifactEffectService.Bonus(0, 0, 0, 0);
        }
        return new NatalArtifactEffectService.Bonus(
                root.path("hp").asInt(0),
                root.path("mp").asInt(0),
                root.path("attack").asInt(0),
                root.path("defense").asInt(0));
    }

    private int accumulatedMilestonePercent(String milestoneJson, int stage) {
        JsonNode root = readJson(milestoneJson);
        if (root == null || !root.isObject()) {
            return 0;
        }
        int sum = 0;
        for (Iterator<Map.Entry<String, JsonNode>> it = root.fields(); it.hasNext(); ) {
            Map.Entry<String, JsonNode> entry = it.next();
            int threshold;
            try {
                threshold = Integer.parseInt(entry.getKey().trim());
            } catch (NumberFormatException ex) {
                continue;
            }
            if (stage >= threshold) {
                sum += entry.getValue().asInt(0);
            }
        }
        return Math.max(0, sum);
    }

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            return null;
        }
    }

    // ===== 并发锁（与物品使用同模式：Redis SETNX，TTL 5 秒） =====

    private void withLock(Long playerId, Runnable action) {
        withLockReturning(playerId, () -> {
            action.run();
            return null;
        });
    }

    private <T> T withLockReturning(Long playerId, java.util.function.Supplier<T> action) {
        String lockKey = "natal:forge:lock:" + playerId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
        if (!Boolean.TRUE.equals(locked)) {
            throw new BusinessException("操作过于频繁，请稍候再试");
        }
        try {
            return action.get();
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    private record ForgeOutcome(
            boolean success,
            boolean pityTriggered,
            int targetStage,
            int refundedMain,
            long refundedStone,
            String message
    ) {
    }
}
