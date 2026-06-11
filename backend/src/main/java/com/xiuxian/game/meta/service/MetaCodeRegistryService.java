package com.xiuxian.game.meta.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.meta.dto.MetaCodeOptionVO;
import com.xiuxian.game.meta.entity.MetaCodeRegistry;
import com.xiuxian.game.meta.mapper.MetaCodeRegistryMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class MetaCodeRegistryService {

    public static final String CATEGORY_SOURCE_TYPE = "SOURCE_TYPE";
    public static final String CATEGORY_USAGE_TYPE = "USAGE_TYPE";
    public static final String CATEGORY_ITEM_TYPE = "ITEM_TYPE";
    public static final String CATEGORY_RARITY = "RARITY";
    public static final String CATEGORY_REALM = "REALM";
    public static final String CATEGORY_DROP_MODE = "DROP_MODE";
    public static final String CATEGORY_TARGET_TYPE = "TARGET_TYPE";
    public static final String CATEGORY_BIND_TYPE = "BIND_TYPE";
    public static final String CATEGORY_REWARD_SOURCE_TYPE = "REWARD_SOURCE_TYPE";
    public static final String CATEGORY_RECORD_STATUS = "RECORD_STATUS";
    public static final String CATEGORY_ACTION_TYPE = "ACTION_TYPE";
    public static final String CATEGORY_DROP_CHANNEL = "DROP_CHANNEL";

    private static final long DEFAULT_CACHE_MILLIS = 60_000L;

    private final MetaCodeRegistryMapper metaCodeRegistryMapper;
    private final long cacheMillis;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private Map<String, List<MetaCodeRegistry>> cachedByCategory = Map.of();
    private long cachedAtMillis = 0L;

    @Autowired
    public MetaCodeRegistryService(MetaCodeRegistryMapper metaCodeRegistryMapper) {
        this(metaCodeRegistryMapper, DEFAULT_CACHE_MILLIS);
    }

    MetaCodeRegistryService(MetaCodeRegistryMapper metaCodeRegistryMapper, long cacheMillis) {
        this.metaCodeRegistryMapper = metaCodeRegistryMapper;
        this.cacheMillis = cacheMillis;
    }

    public void invalidate() {
        lock.writeLock().lock();
        try {
            cachedAtMillis = 0L;
            cachedByCategory = Map.of();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public String name(String category, String code) {
        if (code == null || code.isBlank()) {
            return "";
        }
        String normalizedCategory = normalize(category);
        String normalizedCode = normalize(code);
        return names(normalizedCategory).getOrDefault(normalizedCode, code);
    }

    public Map<String, String> names(String category) {
        String normalizedCategory = normalize(category);
        if (normalizedCategory.isBlank()) {
            return Map.of();
        }
        Map<String, String> names = new LinkedHashMap<>();
        for (MetaCodeRegistry row : snapshot().getOrDefault(normalizedCategory, List.of())) {
            if (row.getCode() != null && !row.getCode().isBlank() && row.getName() != null && !row.getName().isBlank()) {
                names.put(row.getCode(), row.getName());
            }
        }
        return Map.copyOf(names);
    }

    public Map<String, Map<String, String>> namesByCategory(Collection<String> categories) {
        if (categories == null || categories.isEmpty()) {
            return Map.of();
        }
        Set<String> requested = categories.stream()
                .map(this::normalize)
                .filter(category -> !category.isBlank())
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
        Map<String, Map<String, String>> result = new LinkedHashMap<>();
        for (String category : requested) {
            result.put(category, names(category));
        }
        return Map.copyOf(result);
    }

    public List<MetaCodeOptionVO> options(String category) {
        String normalizedCategory = normalize(category);
        if (normalizedCategory.isBlank()) {
            return List.of();
        }
        return snapshot().getOrDefault(normalizedCategory, List.of()).stream()
                .sorted(Comparator
                        .comparingInt((MetaCodeRegistry row) -> safeSortOrder(row.getSortOrder()))
                        .thenComparing(row -> row.getCode() == null ? "" : row.getCode()))
                .map(row -> new MetaCodeOptionVO(
                        row.getCategory(),
                        row.getCode(),
                        row.getName(),
                        row.getDescription(),
                        safeSortOrder(row.getSortOrder())
                ))
                .toList();
    }

    private Map<String, List<MetaCodeRegistry>> snapshot() {
        long now = System.currentTimeMillis();
        lock.readLock().lock();
        try {
            if (cachedAtMillis != 0L && now - cachedAtMillis < cacheMillis) {
                return cachedByCategory;
            }
        } finally {
            lock.readLock().unlock();
        }

        lock.writeLock().lock();
        try {
            now = System.currentTimeMillis();
            if (cachedAtMillis != 0L && now - cachedAtMillis < cacheMillis) {
                return cachedByCategory;
            }
            List<MetaCodeRegistry> rows = metaCodeRegistryMapper.selectList(new LambdaQueryWrapper<MetaCodeRegistry>()
                    .eq(MetaCodeRegistry::getEnabled, 1)
                    .orderByAsc(MetaCodeRegistry::getCategory)
                    .orderByAsc(MetaCodeRegistry::getSortOrder)
                    .orderByAsc(MetaCodeRegistry::getCode));
            Map<String, List<MetaCodeRegistry>> byCategory = new LinkedHashMap<>();
            for (MetaCodeRegistry row : rows) {
                if (row == null || !Integer.valueOf(1).equals(row.getEnabled()) || row.getCategory() == null || row.getCategory().isBlank()) {
                    continue;
                }
                byCategory.computeIfAbsent(row.getCategory(), ignored -> new ArrayList<>()).add(row);
            }
            Map<String, List<MetaCodeRegistry>> immutable = new LinkedHashMap<>();
            byCategory.forEach((category, values) -> immutable.put(category, List.copyOf(values)));
            cachedByCategory = Map.copyOf(immutable);
            cachedAtMillis = now;
            return cachedByCategory;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private int safeSortOrder(Integer sortOrder) {
        return sortOrder == null ? 0 : sortOrder;
    }
}
