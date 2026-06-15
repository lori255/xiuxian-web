package com.xiuxian.game.realm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.mapper.RealmTemplateMapper;
import com.xiuxian.game.realm.model.RealmAxis;
import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * 境界管理服务
 *
 * 提供统一的境界配置管理，替代分散在各Service中的硬编码境界判断逻辑。
 * 使用缓存提高性能，定期刷新保证数据一致性。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RealmService {

    /** 每个境界的子层数（练气1-9 … 元婴1-9）。是固定游戏规则，新增境界同样 9 层。 */
    public static final int LEVELS_PER_REALM = 9;

    /** 元婴拼写别名：库内规范是 NASCHANT_SOUL（历史 typo），兼容正确拼写 NASCENT_SOUL。 */
    private static final Map<String, String> SPELLING_ALIASES = Map.of(
            "NASCENT_SOUL", "NASCHANT_SOUL",
            "NASCHANT_SOUL", "NASCENT_SOUL");

    private final RealmTemplateMapper realmMapper;

    // 境界配置缓存：code -> RealmTemplate
    private final Map<String, RealmTemplate> realmCache = new ConcurrentHashMap<>();

    /**
     * 获取境界序号（用于境界比较）
     *
     * @param realmCode 境界代码（如 QI_REFINING）
     * @return 境界序号，越大境界越高
     */
    public int getRealmOrder(String realmCode) {
        return getTemplate(realmCode)
            .map(RealmTemplate::getDisplayOrder)
            .orElse(0);
    }

    /**
     * 获取境界中文名称
     *
     * @param realmCode 境界代码
     * @return 境界名称（如 练气、筑基）
     */
    public String getRealmName(String realmCode) {
        return getTemplate(realmCode)
            .map(RealmTemplate::getName)
            .orElse(realmCode);
    }

    /**
     * 判断境界1是否高于境界2
     *
     * @param realm1 境界1代码
     * @param realm2 境界2代码
     * @return true 如果境界1更高
     */
    public boolean isHigherRealm(String realm1, String realm2) {
        return getRealmOrder(realm1) > getRealmOrder(realm2);
    }

    /**
     * 判断境界1是否高于或等于境界2
     *
     * @param realm1 境界1代码
     * @param realm2 境界2代码
     * @return true 如果境界1>=境界2
     */
    public boolean isHigherOrEqualRealm(String realm1, String realm2) {
        return getRealmOrder(realm1) >= getRealmOrder(realm2);
    }

    /**
     * 获取所有启用的境界配置
     *
     * @return 境界列表，按序号排序
     */
    public List<RealmTemplate> getAllRealms() {
        if (realmCache.isEmpty()) {
            refreshCache();
        }
        return realmCache.values().stream()
            .sorted((r1, r2) -> Integer.compare(r1.getDisplayOrder(), r2.getDisplayOrder()))
            .toList();
    }

    /**
     * 获取境界配置
     *
     * @param realmCode 境界代码
     * @return 境界配置（可能为空）
     */
    public Optional<RealmTemplate> getTemplate(String realmCode) {
        if (realmCode == null || realmCode.isBlank()) {
            return Optional.empty();
        }

        if (realmCache.isEmpty()) {
            refreshCache();
        }

        RealmTemplate template = realmCache.get(realmCode);
        if (template == null) {
            // 拼写别名兜底（NASCENT_SOUL ↔ NASCHANT_SOUL），避免正确拼写解析失败被当成最低境界。
            String alias = SPELLING_ALIASES.get(realmCode);
            if (alias != null) {
                template = realmCache.get(alias);
            }
        }
        return Optional.ofNullable(template);
    }

    /** 结伴狩猎该境界敌人基础修为奖励（缺列回退 fallback）。 */
    public long getHuntBaseExp(String realmCode, long fallback) {
        return getTemplate(realmCode).map(RealmTemplate::getHuntBaseExp)
                .filter(v -> v != null && v > 0).orElse(fallback);
    }

    /** 结伴狩猎该境界敌人基础灵石奖励（缺列回退 fallback）。 */
    public long getHuntBaseStone(String realmCode, long fallback) {
        return getTemplate(realmCode).map(RealmTemplate::getHuntBaseStone)
                .filter(v -> v != null && v > 0).orElse(fallback);
    }

    /** 该境界本命法宝可锻造的最大阶数（缺列回退 fallback）。 */
    public int getNatalMaxStage(String realmCode, int fallback) {
        return getTemplate(realmCode).map(RealmTemplate::getNatalMaxStage)
                .filter(v -> v != null && v > 0).orElse(fallback);
    }

    /** 每境界层数（固定 9）。 */
    public int getLevelsPerRealm() {
        return LEVELS_PER_REALM;
    }

    /** 当前启用的境界数量。 */
    public int getRealmCount() {
        return getAllRealms().size();
    }

    /** 战斗等级天花板 = 境界数 × 每境界层数（加新境界自动抬高，取代写死的 36）。 */
    public int getMaxCombatLevel() {
        return Math.max(LEVELS_PER_REALM, getRealmCount() * LEVELS_PER_REALM);
    }

    /** 序号 → 境界 code。 */
    public String getRealmCodeByOrder(int order) {
        return axis().realmCodeByOrder(order);
    }

    /** 战斗等级 g = 境界序号 × 每境界层数 + 子层级。 */
    public int combatLevel(String realm, Integer realmLevel) {
        return axis().combatLevel(realm, realmLevel);
    }

    /**
     * 构造境界轴快照（纯数据）：把当前 realm_template 的 code↔序号、每境界层数、天花板打包，
     * 供 MonsterThreatScaling / BattleEngine 等纯函数取代散落 switch 与写死的 9/36 使用。
     */
    public RealmAxis axis() {
        Map<String, Integer> orderByCode = new HashMap<>();
        Map<Integer, String> codeByOrder = new HashMap<>();
        for (RealmTemplate realm : getAllRealms()) {
            orderByCode.put(realm.getCode(), realm.getDisplayOrder());
            codeByOrder.put(realm.getDisplayOrder(), realm.getCode());
        }
        // 别名兜底：让正确拼写也能解析到同一序号。
        SPELLING_ALIASES.forEach((alias, canonical) -> {
            if (!orderByCode.containsKey(alias) && orderByCode.containsKey(canonical)) {
                orderByCode.put(alias, orderByCode.get(canonical));
            }
        });
        int count = codeByOrder.size();
        int maxCombatLevel = Math.max(LEVELS_PER_REALM, count * LEVELS_PER_REALM);
        return new RealmAxis(LEVELS_PER_REALM, maxCombatLevel, orderByCode, codeByOrder);
    }

    /**
     * 刷新境界配置缓存
     *
     * 应用启动时和定期（每10分钟）自动刷新
     */
    @PostConstruct
    @Scheduled(fixedDelay = 600_000) // 10分钟刷新一次
    public void refreshCache() {
        try {
            List<RealmTemplate> realms = realmMapper.selectList(
                new LambdaQueryWrapper<RealmTemplate>()
                    .eq(RealmTemplate::getEnabled, 1)
                    .orderByAsc(RealmTemplate::getDisplayOrder)
            );

            realmCache.clear();
            realms.forEach(realm -> realmCache.put(realm.getCode(), realm));

            log.info("境界配置缓存已刷新，共加载 {} 个境界", realms.size());
        } catch (Exception e) {
            log.error("刷新境界配置缓存失败", e);
        }
    }

    /**
     * 手动刷新缓存（供管理接口调用）
     */
    public void forceRefresh() {
        refreshCache();
    }
}
