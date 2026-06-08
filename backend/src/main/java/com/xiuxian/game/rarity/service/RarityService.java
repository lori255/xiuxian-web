package com.xiuxian.game.rarity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.rarity.entity.RarityConfig;
import com.xiuxian.game.rarity.mapper.RarityConfigMapper;
import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * 稀有度管理服务
 *
 * 提供统一的稀有度配置管理，替代硬编码的稀有度判断、价格倍率等逻辑。
 * 使用缓存提高性能，定期刷新保证数据一致性。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RarityService {

    private final RarityConfigMapper rarityMapper;

    // 稀有度配置缓存：code -> RarityConfig
    private final Map<String, RarityConfig> rarityCache = new ConcurrentHashMap<>();

    /**
     * 获取稀有度价格倍率
     *
     * @param rarityCode 稀有度代码（如 COMMON, RARE）
     * @return 价格倍率
     */
    public double getPriceMultiplier(String rarityCode) {
        return getConfig(rarityCode)
            .map(RarityConfig::getPriceMultiplier)
            .map(BigDecimal::doubleValue)
            .orElse(1.0);
    }

    /**
     * 获取稀有度价格倍率（long类型，用于旧代码兼容）
     *
     * @param rarityCode 稀有度代码
     * @return 价格倍率（整数）
     */
    public long getPriceMultiplierLong(String rarityCode) {
        return getConfig(rarityCode)
            .map(RarityConfig::getPriceMultiplier)
            .map(BigDecimal::longValue)
            .orElse(1L);
    }

    /**
     * 获取稀有度显示序号
     *
     * @param rarityCode 稀有度代码
     * @return 显示序号，越大越稀有
     */
    public int getDisplayOrder(String rarityCode) {
        return getConfig(rarityCode)
            .map(RarityConfig::getDisplayOrder)
            .orElse(0);
    }

    /**
     * 获取稀有度中文名称
     *
     * @param rarityCode 稀有度代码
     * @return 稀有度名称（如 凡品、良品）
     */
    public String getRarityName(String rarityCode) {
        return getConfig(rarityCode)
            .map(RarityConfig::getName)
            .orElse(rarityCode);
    }

    /**
     * 获取稀有度颜色
     *
     * @param rarityCode 稀有度代码
     * @return 颜色十六进制值（如 #FF9900）
     */
    public String getColorHex(String rarityCode) {
        return getConfig(rarityCode)
            .map(RarityConfig::getColorHex)
            .orElse("#FFFFFF");
    }

    /**
     * 获取稀有度掉落权重
     *
     * @param rarityCode 稀有度代码
     * @return 掉落权重
     */
    public int getDropWeight(String rarityCode) {
        return getConfig(rarityCode)
            .map(RarityConfig::getDropWeight)
            .orElse(100);
    }

    /**
     * 判断稀有度1是否比稀有度2更稀有
     *
     * @param rarity1 稀有度1代码
     * @param rarity2 稀有度2代码
     * @return true 如果稀有度1更稀有
     */
    public boolean isRarer(String rarity1, String rarity2) {
        return getDisplayOrder(rarity1) > getDisplayOrder(rarity2);
    }

    /**
     * 获取所有启用的稀有度配置
     *
     * @return 稀有度列表，按序号排序
     */
    public List<RarityConfig> getAllRarities() {
        if (rarityCache.isEmpty()) {
            refreshCache();
        }
        return rarityCache.values().stream()
            .sorted((r1, r2) -> Integer.compare(r1.getDisplayOrder(), r2.getDisplayOrder()))
            .toList();
    }

    /**
     * 获取稀有度配置
     *
     * @param rarityCode 稀有度代码
     * @return 稀有度配置（可能为空）
     */
    public Optional<RarityConfig> getConfig(String rarityCode) {
        if (rarityCode == null || rarityCode.isBlank()) {
            return Optional.empty();
        }

        if (rarityCache.isEmpty()) {
            refreshCache();
        }

        return Optional.ofNullable(rarityCache.get(rarityCode));
    }

    /**
     * 刷新稀有度配置缓存
     *
     * 应用启动时和定期（每10分钟）自动刷新
     */
    @PostConstruct
    @Scheduled(fixedDelay = 600_000) // 10分钟刷新一次
    public void refreshCache() {
        try {
            List<RarityConfig> rarities = rarityMapper.selectList(
                new LambdaQueryWrapper<RarityConfig>()
                    .eq(RarityConfig::getEnabled, 1)
                    .orderByAsc(RarityConfig::getDisplayOrder)
            );

            rarityCache.clear();
            rarities.forEach(rarity -> rarityCache.put(rarity.getCode(), rarity));

            log.info("稀有度配置缓存已刷新，共加载 {} 个稀有度", rarities.size());
        } catch (Exception e) {
            log.error("刷新稀有度配置缓存失败", e);
        }
    }

    /**
     * 手动刷新缓存（供管理接口调用）
     */
    public void forceRefresh() {
        refreshCache();
    }
}
