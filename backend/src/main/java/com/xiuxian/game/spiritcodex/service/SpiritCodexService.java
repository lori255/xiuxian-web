package com.xiuxian.game.spiritcodex.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.pet.entity.PetTemplate;
import com.xiuxian.game.pet.mapper.PetTemplateMapper;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.spiritcodex.entity.PlayerCodexEntry;
import com.xiuxian.game.spiritcodex.mapper.PlayerCodexEntryMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 图鉴·万物志：把物品/灵宠/事件链/秘境/地标纳入统一收集度。
 *
 * <p>解锁埋点（{@link #unlock}）由各业务在既有事件位调用：首次获得物品、收服灵宠、事件链完成、
 * 秘境首通、地标探明全层。幂等（唯一约束兜底），跨越完成度档位（30%/60%/100%）时发灵石奖励。</p>
 *
 * <p>各类完成度分母：ITEM/PET 默认按模板表动态统计（config 为 0 时）；其余类用 game_config 配置总数。</p>
 */
@Service
public class SpiritCodexService {

    public static final String TYPE_ITEM = "ITEM";
    public static final String TYPE_PET = "PET";
    public static final String TYPE_EVENT_CHAIN = "EVENT_CHAIN";
    public static final String TYPE_SECRET_REALM = "SECRET_REALM";
    public static final String TYPE_MAP_NODE = "MAP_NODE";
    private static final List<String> TYPES = List.of(
            TYPE_ITEM, TYPE_PET, TYPE_EVENT_CHAIN, TYPE_SECRET_REALM, TYPE_MAP_NODE);

    private final PlayerCodexEntryMapper codexEntryMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final PetTemplateMapper petTemplateMapper;
    private final PlayerMapper playerMapper;
    private final GameConfigService gameConfigService;

    public SpiritCodexService(
            PlayerCodexEntryMapper codexEntryMapper,
            ItemTemplateMapper itemTemplateMapper,
            PetTemplateMapper petTemplateMapper,
            PlayerMapper playerMapper,
            GameConfigService gameConfigService
    ) {
        this.codexEntryMapper = codexEntryMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.petTemplateMapper = petTemplateMapper;
        this.playerMapper = playerMapper;
        this.gameConfigService = gameConfigService;
    }

    /**
     * 解锁一个万物志条目（埋点入口，幂等）。跨越完成度档位时发灵石奖励。
     * 失败不抛出（埋点不应阻断主流程）。
     */
    @Transactional
    public void unlock(Long playerId, String codexType, String refCode) {
        if (playerId == null || codexType == null || refCode == null || refCode.isBlank()) {
            return;
        }
        String type = codexType.trim().toUpperCase();
        if (!TYPES.contains(type)) {
            return;
        }
        try {
            long before = unlockedCount(playerId, type);
            PlayerCodexEntry entry = new PlayerCodexEntry();
            entry.setId(IdWorker.getId());
            entry.setPlayerId(playerId);
            entry.setCodexType(type);
            entry.setRefCode(refCode.trim());
            entry.setUnlockedAt(LocalDateTime.now());
            // 唯一约束兜底：已解锁则忽略。
            int inserted = codexEntryMapper.insert(entry);
            if (inserted != 1) {
                return;
            }
            long after = before + 1;
            int total = totalFor(type);
            if (total > 0) {
                maybeAwardMilestone(playerId, type, before, after, total);
            }
        } catch (Exception ignored) {
            // 唯一约束冲突（重复解锁）或其它异常：埋点静默，不阻断主流程。
        }
    }

    /** 万物志总览：各类已解锁/总数/完成度百分比。 */
    public CodexOverview overview(Long playerId) {
        List<CodexTypeProgress> list = new ArrayList<>();
        long totalUnlocked = 0;
        long totalAll = 0;
        for (String type : TYPES) {
            long unlocked = unlockedCount(playerId, type);
            int total = totalFor(type);
            int percent = total <= 0 ? 0 : (int) Math.min(100, Math.round(unlocked * 100.0 / total));
            list.add(new CodexTypeProgress(type, typeName(type), unlocked, total, percent));
            totalUnlocked += unlocked;
            totalAll += Math.max(0, total);
        }
        int overallPercent = totalAll <= 0 ? 0 : (int) Math.min(100, Math.round(totalUnlocked * 100.0 / totalAll));
        return new CodexOverview(overallPercent, totalUnlocked, totalAll, list);
    }

    /** 某类已解锁的 refCode 列表（前端图鉴页展示已解锁/未解锁剪影用）。 */
    public List<String> unlockedCodes(Long playerId, String codexType) {
        return codexEntryMapper.selectList(new LambdaQueryWrapper<PlayerCodexEntry>()
                        .eq(PlayerCodexEntry::getPlayerId, playerId)
                        .eq(PlayerCodexEntry::getCodexType, codexType == null ? "" : codexType.trim().toUpperCase()))
                .stream().map(PlayerCodexEntry::getRefCode).toList();
    }

    // ===== 内部 =====

    private long unlockedCount(Long playerId, String type) {
        Long c = codexEntryMapper.selectCount(new LambdaQueryWrapper<PlayerCodexEntry>()
                .eq(PlayerCodexEntry::getPlayerId, playerId)
                .eq(PlayerCodexEntry::getCodexType, type));
        return c == null ? 0 : c;
    }

    private int totalFor(String type) {
        int configured = gameConfigService.intValue("codex.total." + type, 0);
        if (configured > 0) {
            return configured;
        }
        // 0 = 动态统计：ITEM/PET 按模板表 enabled 计数；其余无现成统计则返回 0（完成度暂为 0，待后台配置）。
        return switch (type) {
            case TYPE_ITEM -> Math.toIntExact(itemTemplateMapper.selectCount(new LambdaQueryWrapper<ItemTemplate>()
                    .eq(ItemTemplate::getEnabled, 1)));
            case TYPE_PET -> Math.toIntExact(petTemplateMapper.selectCount(new LambdaQueryWrapper<PetTemplate>()
                    .eq(PetTemplate::getEnabled, 1)));
            default -> 0;
        };
    }

    /** 跨越档位（铜/银/金）时发对应灵石奖励（仅在本次解锁恰好跨过阈值时发一次）。 */
    private void maybeAwardMilestone(Long playerId, String type, long before, long after, int total) {
        int[] percents = {
                gameConfigService.intValue("codex.milestone.bronze_percent", 30),
                gameConfigService.intValue("codex.milestone.silver_percent", 60),
                gameConfigService.intValue("codex.milestone.gold_percent", 100)
        };
        long[] stones = {
                gameConfigService.intValue("codex.milestone.bronze_stone", 500),
                gameConfigService.intValue("codex.milestone.silver_stone", 1500),
                gameConfigService.intValue("codex.milestone.gold_stone", 4000)
        };
        for (int i = 0; i < percents.length; i++) {
            int threshold = (int) Math.ceil(total * percents[i] / 100.0);
            if (before < threshold && after >= threshold && stones[i] > 0) {
                playerMapper.addRewardStats(playerId, 0L, stones[i]);
            }
        }
    }

    private String typeName(String type) {
        return switch (type) {
            case TYPE_ITEM -> "物品";
            case TYPE_PET -> "灵宠";
            case TYPE_EVENT_CHAIN -> "事件链";
            case TYPE_SECRET_REALM -> "秘境";
            case TYPE_MAP_NODE -> "地标";
            default -> type;
        };
    }

    public record CodexOverview(int overallPercent, long totalUnlocked, long totalAll, List<CodexTypeProgress> types) {
    }

    public record CodexTypeProgress(String codexType, String name, long unlocked, int total, int percent) {
    }
}
