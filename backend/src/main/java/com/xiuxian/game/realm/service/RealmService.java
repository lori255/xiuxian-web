package com.xiuxian.game.realm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.realm.entity.RealmTemplate;
import com.xiuxian.game.realm.mapper.RealmTemplateMapper;
import jakarta.annotation.PostConstruct;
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

        return Optional.ofNullable(realmCache.get(realmCode));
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
