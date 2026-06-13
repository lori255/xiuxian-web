package com.xiuxian.game.pet.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.pet.entity.PetTemplate;
import com.xiuxian.game.pet.entity.PlayerPet;
import com.xiuxian.game.pet.mapper.PetTemplateMapper;
import com.xiuxian.game.pet.mapper.PlayerPetMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 灵宠系统：降服 / 养成 / 出战快照 / 派遣加成。
 *
 * <p>红线（设计硬约束）：灵宠面板 = 主人 effectiveStats × 模板占比 × (1 + 成长% × 等级)，满级约主人 40%；
 * 等级上限随主人境界（练气 10/筑基 20/金丹 30/元婴 40）；周本 3 真人满编不携宠、首版不进 PVP（由调用方控制入场）。</p>
 */
@Service
public class PetService {

    private static final String CAPTURE_ROPE = "PET_CAPTURE_ROPE";
    private static final String SKILL_PILL = "PET_SKILL_PILL";

    private final PetTemplateMapper petTemplateMapper;
    private final PlayerPetMapper playerPetMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final GameConfigService gameConfigService;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;
    // 万物志埋点服务：可空字段注入，避免改 PetService 构造器签名（及其测试桩）。
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.xiuxian.game.spiritcodex.service.SpiritCodexService spiritCodexService;

    public PetService(
            PetTemplateMapper petTemplateMapper,
            PlayerPetMapper playerPetMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            GameConfigService gameConfigService,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate
    ) {
        this.petTemplateMapper = petTemplateMapper;
        this.playerPetMapper = playerPetMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.gameConfigService = gameConfigService;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    // ===== 查询 =====

    public List<PetView> list(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        List<PlayerPet> pets = playerPetMapper.selectList(new LambdaQueryWrapper<PlayerPet>()
                .eq(PlayerPet::getPlayerId, playerId)
                .orderByDesc(PlayerPet::getActive)
                .orderByDesc(PlayerPet::getCapturedAt));
        List<PetView> views = new ArrayList<>();
        for (PlayerPet pet : pets) {
            PetTemplate template = petTemplateByCode(pet.getPetCode());
            if (template == null) {
                continue;
            }
            views.add(toView(pet, template, stats, player));
        }
        return views;
    }

    // ===== 降服 =====

    /**
     * 战斗结算后尝试降服。由战斗回调在「敌方可降服 + 场景匹配 + 玩家选择降服」时调用。
     *
     * @param petCode    目标妖兽对应的灵宠模板 code
     * @param sourceTag  场景标签（DELVE_DEEP / SECRET_REALM_BOSS / RAID_SMALL_BOSS）
     * @param useRope    是否消耗缚灵索（概率×2）
     */
    @Transactional
    public CaptureResult capture(Long playerId, String petCode, String sourceTag, boolean useRope) {
        Player player = playerService.requirePlayer(playerId);
        PetTemplate template = petTemplateByCode(petCode);
        if (template == null || !Integer.valueOf(1).equals(template.getEnabled())) {
            throw new BusinessException("该妖兽无法降服");
        }
        if (!sourceAllows(template, sourceTag)) {
            throw new BusinessException("此处无法降服该妖兽");
        }
        int dailyLimit = Math.max(0, gameConfigService.intValue("pet.capture_daily_limit", 5));
        int used = captureUsedToday(playerId);
        if (used >= dailyLimit) {
            throw new BusinessException("今日降服次数已用尽（" + used + "/" + dailyLimit + "）");
        }
        int maxPets = Math.max(1, gameConfigService.intValue("pet.max_per_player", 8));
        long owned = playerPetMapper.selectCount(new LambdaQueryWrapper<PlayerPet>().eq(PlayerPet::getPlayerId, playerId));
        if (owned >= maxPets) {
            throw new BusinessException("兽栏已满（" + owned + "/" + maxPets + "），请先放生再降服");
        }

        boolean ropeConsumed = false;
        if (useRope) {
            ropeConsumed = consumeIfPresent(playerId, CAPTURE_ROPE, 1);
        }
        int basePercent = basePercentFor(template.getRarity());
        int multiplier = ropeConsumed ? Math.max(1, gameConfigService.intValue("pet.capture_rope_multiplier", 2)) : 1;
        int chance = Math.min(100, basePercent * multiplier);

        // 计入每日尝试（无论成败）。
        incrementCaptureUsed(playerId);
        boolean success = ThreadLocalRandom.current().nextInt(100) < chance;
        if (!success) {
            return new CaptureResult(false, null, chance, ropeConsumed, used + 1, dailyLimit,
                    template.getName() + " 挣脱了束缚，遁走了。" + (ropeConsumed ? "（缚灵索已消耗）" : ""));
        }

        PlayerPet pet = new PlayerPet();
        pet.setId(IdWorker.getId());
        pet.setPlayerId(playerId);
        pet.setPetCode(template.getCode());
        pet.setNickname(null);
        pet.setLevel(1);
        pet.setExp(0L);
        pet.setSkillJson(rollSkills(template));
        pet.setActive(0);
        pet.setCapturedAt(LocalDateTime.now());
        playerPetMapper.insert(pet);
        // 万物志埋点：收服灵宠解锁该灵宠图鉴条目。
        if (spiritCodexService != null) {
            spiritCodexService.unlock(playerId, "PET", template.getCode());
        }
        return new CaptureResult(true, pet.getId(), chance, ropeConsumed, used + 1, dailyLimit,
                "成功降服 " + template.getName() + "！已收入兽栏。");
    }

    // ===== 喂养升级 =====

    @Transactional
    public PetView feed(Long playerId, Long petId, long exp) {
        Player player = playerService.requirePlayer(playerId);
        PlayerPet pet = requireOwnedPet(playerId, petId);
        PetTemplate template = petTemplateByCode(pet.getPetCode());
        if (template == null) {
            throw new BusinessException("灵宠模板缺失");
        }
        int cap = levelCap(player);
        long gained = Math.max(0, exp);
        long curExp = (pet.getExp() == null ? 0 : pet.getExp()) + gained;
        int level = Math.max(1, pet.getLevel() == null ? 1 : pet.getLevel());
        // 升级经验 = 100 × 等级²（与路线/副业同公式）。
        while (level < cap) {
            long need = 100L * level * level;
            if (curExp < need) {
                break;
            }
            curExp -= need;
            level++;
        }
        if (level >= cap) {
            curExp = 0; // 满级不再累积
        }
        pet.setLevel(level);
        pet.setExp(curExp);
        playerPetMapper.updateById(pet);
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        return toView(pet, template, stats, player);
    }

    @Transactional
    public PetView setActive(Long playerId, Long petId) {
        playerService.requirePlayer(playerId);
        PlayerPet pet = requireOwnedPet(playerId, petId);
        // 取消其它出战。
        List<PlayerPet> actives = playerPetMapper.selectList(new LambdaQueryWrapper<PlayerPet>()
                .eq(PlayerPet::getPlayerId, playerId)
                .eq(PlayerPet::getActive, 1));
        for (PlayerPet other : actives) {
            if (!other.getId().equals(petId)) {
                other.setActive(0);
                playerPetMapper.updateById(other);
            }
        }
        boolean nowActive = !Integer.valueOf(1).equals(pet.getActive());
        pet.setActive(nowActive ? 1 : 0);
        playerPetMapper.updateById(pet);
        Player player = playerService.requirePlayer(playerId);
        return toView(pet, petTemplateByCode(pet.getPetCode()), playerService.effectiveStats(player), player);
    }

    @Transactional
    public PetView rename(Long playerId, Long petId, String nickname) {
        Player player = playerService.requirePlayer(playerId);
        PlayerPet pet = requireOwnedPet(playerId, petId);
        String trimmed = nickname == null ? "" : nickname.trim();
        if (trimmed.length() > 16) {
            throw new BusinessException("灵宠昵称过长");
        }
        pet.setNickname(trimmed.isBlank() ? null : trimmed);
        playerPetMapper.updateById(pet);
        return toView(pet, petTemplateByCode(pet.getPetCode()), playerService.effectiveStats(player), player);
    }

    @Transactional
    public PetView rerollSkill(Long playerId, Long petId) {
        Player player = playerService.requirePlayer(playerId);
        PlayerPet pet = requireOwnedPet(playerId, petId);
        PetTemplate template = petTemplateByCode(pet.getPetCode());
        if (template == null) {
            throw new BusinessException("灵宠模板缺失");
        }
        if (!consumeIfPresent(playerId, SKILL_PILL, 1)) {
            throw new BusinessException("缺少易兽丹，无法重置技能");
        }
        pet.setSkillJson(rollSkills(template));
        playerPetMapper.updateById(pet);
        return toView(pet, template, playerService.effectiveStats(player), player);
    }

    @Transactional
    public void release(Long playerId, Long petId) {
        playerService.requirePlayer(playerId);
        PlayerPet pet = requireOwnedPet(playerId, petId);
        playerPetMapper.deleteById(pet.getId());
    }

    // ===== 出战快照（供战斗引擎构造我方第 2 单位） =====

    /** 当前出战灵宠（无则 null）。 */
    public PlayerPet activePet(Long playerId) {
        return playerPetMapper.selectOne(new LambdaQueryWrapper<PlayerPet>()
                .eq(PlayerPet::getPlayerId, playerId)
                .eq(PlayerPet::getActive, 1)
                .last("LIMIT 1"));
    }

    /** 灵宠战斗面板快照：主人面板 × 占比 × (1 + 成长% × 等级)。 */
    public PetCombatSnapshot combatSnapshot(Player owner, PlayerPet pet) {
        PetTemplate template = petTemplateByCode(pet.getPetCode());
        if (template == null) {
            return null;
        }
        EffectivePlayerStats stats = playerService.effectiveStats(owner);
        double growth = 1.0 + growthPerLevel() * Math.max(0, (pet.getLevel() == null ? 1 : pet.getLevel()) - 1) / 100.0;
        JsonNode pct = readJson(template.getStatPercentJson());
        int hpPct = pct.path("hp").asInt(30);
        int atkPct = pct.path("attack").asInt(30);
        int defPct = pct.path("defense").asInt(30);
        int hp = scale(stats.maxHp(), hpPct, growth);
        int mp = scale(stats.maxMp(), hpPct, growth);
        int atk = scale(stats.attack(), atkPct, growth);
        int def = scale(stats.defense(), defPct, growth);
        return new PetCombatSnapshot(
                petDisplayName(pet, template), template.getElement(), template.getRarity(),
                Math.max(1, hp), Math.max(0, mp), Math.max(1, atk), Math.max(0, def),
                skillCodes(pet.getSkillJson()));
    }

    // ===== 派遣加成 =====

    /** 出战灵宠的派遣奖励加成百分比（无出战或不随派遣时为 0）。 */
    public int longTaskBonusPercent(Long playerId) {
        PlayerPet pet = activePet(playerId);
        if (pet == null) {
            return 0;
        }
        PetTemplate template = petTemplateByCode(pet.getPetCode());
        if (template == null) {
            return 0;
        }
        return switch (rarity(template)) {
            case "EPIC" -> gameConfigService.intValue("pet.longtask_bonus_percent_epic", 10);
            case "RARE" -> gameConfigService.intValue("pet.longtask_bonus_percent_rare", 8);
            default -> gameConfigService.intValue("pet.longtask_bonus_percent_common", 5);
        };
    }

    // ===== 内部辅助 =====

    private PetView toView(PlayerPet pet, PetTemplate template, EffectivePlayerStats stats, Player player) {
        if (template == null) {
            return null;
        }
        double growth = 1.0 + growthPerLevel() * Math.max(0, (pet.getLevel() == null ? 1 : pet.getLevel()) - 1) / 100.0;
        JsonNode pct = readJson(template.getStatPercentJson());
        int hp = scale(stats.maxHp(), pct.path("hp").asInt(30), growth);
        int atk = scale(stats.attack(), pct.path("attack").asInt(30), growth);
        int def = scale(stats.defense(), pct.path("defense").asInt(30), growth);
        int level = Math.max(1, pet.getLevel() == null ? 1 : pet.getLevel());
        int cap = levelCap(player);
        long need = level >= cap ? 0 : 100L * level * level;
        return new PetView(
                pet.getId(), template.getCode(), petDisplayName(pet, template), template.getElement(),
                template.getRarity(), level, cap, pet.getExp() == null ? 0 : pet.getExp(), need,
                Integer.valueOf(1).equals(pet.getActive()), hp, atk, def,
                skillCodes(pet.getSkillJson()));
    }

    private String petDisplayName(PlayerPet pet, PetTemplate template) {
        if (pet.getNickname() != null && !pet.getNickname().isBlank()) {
            return pet.getNickname();
        }
        return template.getName();
    }

    private int levelCap(Player player) {
        int realmIndex = playerService.realmIndex(player.getRealm());
        // 练气 0→10, 筑基 1→20, 金丹 2→30, 元婴 3→40, 更高顺延 +10。
        return 10 * Math.max(1, realmIndex + 1);
    }

    private double growthPerLevel() {
        return gameConfigService.doubleValue("pet.stat_growth_percent_per_level", 0.6);
    }

    private int scale(int base, int percent, double growth) {
        return (int) Math.round(Math.max(0, base) * Math.max(0, percent) / 100.0 * growth);
    }

    private int basePercentFor(String rarity) {
        return switch (rarity == null ? "" : rarity.toUpperCase()) {
            case "EPIC" -> gameConfigService.intValue("pet.capture_base_percent_epic", 3);
            case "RARE" -> gameConfigService.intValue("pet.capture_base_percent_rare", 8);
            default -> gameConfigService.intValue("pet.capture_base_percent_common", 15);
        };
    }

    private String rarity(PetTemplate template) {
        return template.getRarity() == null ? "COMMON" : template.getRarity().toUpperCase();
    }

    private boolean sourceAllows(PetTemplate template, String sourceTag) {
        if (sourceTag == null || sourceTag.isBlank()) {
            return false;
        }
        JsonNode arr = readJson(template.getCaptureSourceJson());
        if (arr == null || !arr.isArray()) {
            return false;
        }
        for (JsonNode n : arr) {
            if (sourceTag.equalsIgnoreCase(n.asText(""))) {
                return true;
            }
        }
        return false;
    }

    /** 从模板技能池随机 1~2 个，捕获/重 roll 时定型。 */
    private String rollSkills(PetTemplate template) {
        List<String> pool = skillCodes(template.getSkillPoolJson());
        if (pool.isEmpty()) {
            return "[]";
        }
        List<String> shuffled = new ArrayList<>(pool);
        java.util.Collections.shuffle(shuffled, ThreadLocalRandom.current());
        int count = pool.size() == 1 ? 1 : 1 + ThreadLocalRandom.current().nextInt(2); // 1~2
        List<String> picked = new ArrayList<>(shuffled.subList(0, Math.min(count, shuffled.size())));
        try {
            return objectMapper.writeValueAsString(picked);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> skillCodes(String json) {
        List<String> codes = new ArrayList<>();
        JsonNode arr = readJson(json);
        if (arr != null && arr.isArray()) {
            for (JsonNode n : arr) {
                String c = n.asText("");
                if (!c.isBlank()) {
                    codes.add(c);
                }
            }
        }
        return codes;
    }

    private PlayerPet requireOwnedPet(Long playerId, Long petId) {
        PlayerPet pet = petId == null ? null : playerPetMapper.selectById(petId);
        if (pet == null || !pet.getPlayerId().equals(playerId)) {
            throw new BusinessException("灵宠不存在");
        }
        return pet;
    }

    private PetTemplate petTemplateByCode(String code) {
        return petTemplateMapper.selectOne(new LambdaQueryWrapper<PetTemplate>()
                .eq(PetTemplate::getCode, code)
                .last("LIMIT 1"));
    }

    private boolean consumeIfPresent(Long playerId, String code, int quantity) {
        ItemTemplate template = itemTemplateMapper.selectOne(new LambdaQueryWrapper<ItemTemplate>()
                .eq(ItemTemplate::getCode, code)
                .last("LIMIT 1"));
        if (template == null) {
            return false;
        }
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, playerId)
                .eq(PlayerItem::getItemTemplateId, template.getId())
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() == null || owned.getQuantity() < quantity) {
            return false;
        }
        return playerItemMapper.decrementQuantity(owned.getId(), playerId, quantity) == 1;
    }

    private int captureUsedToday(Long playerId) {
        String v = redisTemplate.opsForValue().get(captureKey(playerId));
        try {
            return v == null ? 0 : Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void incrementCaptureUsed(Long playerId) {
        String key = captureKey(playerId);
        Long next = redisTemplate.opsForValue().increment(key);
        if (next != null && next == 1L) {
            long secondsToEndOfDay = Duration.between(LocalTime.now(), LocalTime.MAX).getSeconds() + 1;
            redisTemplate.expire(key, Duration.ofSeconds(Math.max(60, secondsToEndOfDay)));
        }
    }

    private String captureKey(Long playerId) {
        return "pet:capture:" + LocalDate.now() + ":" + playerId;
    }

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    // ===== DTO =====

    public record PetView(
            Long id, String petCode, String name, String element, String rarity,
            int level, int levelCap, long exp, long expToNext, boolean active,
            int hp, int attack, int defense, List<String> skills
    ) {
    }

    public record CaptureResult(
            boolean success, Long petId, int chancePercent, boolean ropeConsumed,
            int dailyUsed, int dailyLimit, String message
    ) {
    }

    public record PetCombatSnapshot(
            String name, String element, String rarity,
            int hp, int mp, int attack, int defense, List<String> skillCodes
    ) {
    }
}
