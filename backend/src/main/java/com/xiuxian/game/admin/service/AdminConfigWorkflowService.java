package com.xiuxian.game.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.admin.dto.ConfigDiffResponse;
import com.xiuxian.game.admin.dto.ConfigDraftResponse;
import com.xiuxian.game.admin.dto.ConfigVersionResponse;
import com.xiuxian.game.admin.dto.ValidateResponse;
import com.xiuxian.game.admin.entity.ConfigDraft;
import com.xiuxian.game.admin.entity.ConfigVersion;
import com.xiuxian.game.admin.mapper.ConfigDraftMapper;
import com.xiuxian.game.admin.mapper.ConfigVersionMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.service.GameConfigService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 配置草稿 → 校验 → 发布 → 版本 → 回滚 → diff 工作流。
 *
 * <p>不重写生效逻辑：发布/回滚最终都委托 {@link AdminResourceService} 的 create/update 写生效表，
 * 并生成 config_version 版本记录。写生效表 + 写版本 + 改草稿状态在同一事务；
 * 缓存清理放事务提交后（afterCommit），避免回滚后旧值被回填。
 */
@Service
public class AdminConfigWorkflowService {

    private static final String OP_PUBLISH = "PUBLISH";
    private static final String OP_ROLLBACK = "ROLLBACK";

    // 配置类型 -> 受影响的 Spring Cache 名（发布/回滚后精准清理）。
    private static final Map<String, List<String>> CACHE_NAMES_BY_TYPE = Map.of(
            "items", List.of("itemSources", "itemEffectRules")
    );

    private final AdminResourceService adminResourceService;
    private final ConfigDraftMapper configDraftMapper;
    private final ConfigVersionMapper configVersionMapper;
    private final AdminAuditService auditService;
    private final ObjectMapper objectMapper;
    private final CacheManager cacheManager;
    private final GameConfigService gameConfigService;

    public AdminConfigWorkflowService(
            AdminResourceService adminResourceService,
            ConfigDraftMapper configDraftMapper,
            ConfigVersionMapper configVersionMapper,
            AdminAuditService auditService,
            ObjectMapper objectMapper,
            CacheManager cacheManager,
            GameConfigService gameConfigService
    ) {
        this.adminResourceService = adminResourceService;
        this.configDraftMapper = configDraftMapper;
        this.configVersionMapper = configVersionMapper;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.cacheManager = cacheManager;
        this.gameConfigService = gameConfigService;
    }

    // ---- 草稿 ----

    public ConfigDraftResponse getDraft(String type, String code) {
        requireType(type);
        ConfigDraft draft = findDraft(type, code);
        if (draft == null) {
            throw new BusinessException("草稿不存在");
        }
        return toDraftResponse(draft);
    }

    @Transactional
    public ConfigDraftResponse saveDraft(Long operatorId, String type, String code, Map<String, Object> data,
                                         String ip, String userAgent) {
        requireWritableType(type);
        String json = writeJson(data);
        ConfigDraft existing = findDraft(type, code);
        ConfigDraft draft;
        if (existing == null) {
            draft = new ConfigDraft();
            draft.setId(IdWorker.getId());
            draft.setConfigType(type);
            draft.setConfigCode(code);
            draft.setDraftData(json);
            draft.setStatus("DRAFT");
            draft.setCreatedBy(operatorId);
            draft.setUpdatedBy(operatorId);
            draft.setCreatedAt(LocalDateTime.now());
            draft.setUpdatedAt(LocalDateTime.now());
            configDraftMapper.insert(draft);
        } else {
            existing.setDraftData(json);
            existing.setStatus("DRAFT");
            existing.setUpdatedBy(operatorId);
            existing.setUpdatedAt(LocalDateTime.now());
            configDraftMapper.updateById(existing);
            draft = existing;
        }
        auditService.logSuccess(operatorId, AdminAuditActions.SAVE_DRAFT, type, null, code,
                "保存配置草稿", null, data, ip, userAgent);
        return toDraftResponse(draft);
    }

    // ---- 校验 ----

    public ValidateResponse validate(String type, String code, Map<String, Object> data) {
        requireWritableType(type);
        try {
            adminResourceService.validate(type, code, data);
            return ValidateResponse.ok();
        } catch (BusinessException e) {
            return ValidateResponse.invalid(e.getMessage());
        }
    }

    // ---- 发布 ----

    @Transactional
    public void publish(Long operatorId, String type, String code, String note, String ip, String userAgent) {
        requireWritableType(type);
        ConfigDraft draft = findDraft(type, code);
        if (draft == null) {
            throw new BusinessException("草稿不存在，无法发布");
        }
        Map<String, Object> payload = readJsonMap(draft.getDraftData());
        try {
            Map<String, Object> before = applyToLiveAndVersion(operatorId, type, code, payload, OP_PUBLISH);
            draft.setStatus("PUBLISHED");
            draft.setUpdatedAt(LocalDateTime.now());
            int updated = configDraftMapper.updateById(draft);
            if (updated != 1) {
                throw new BusinessException("草稿状态保存失败", "CONFIG_DRAFT_SAVE_FAILED");
            }
            scheduleCacheEvict(type);
            auditService.logSuccess(operatorId, AdminAuditActions.PUBLISH_CONFIG, type, null, code,
                    note, before, payload, ip, userAgent);
        } catch (RuntimeException e) {
            auditService.logFailure(operatorId, AdminAuditActions.PUBLISH_CONFIG, type, null, code,
                    note, e.getMessage(), ip, userAgent);
            throw e;
        }
    }

    // ---- 版本 ----

    public List<ConfigVersionResponse> listVersions(String type, String code) {
        requireType(type);
        return configVersionMapper.selectList(
                new LambdaQueryWrapper<ConfigVersion>()
                        .eq(ConfigVersion::getConfigType, type)
                        .eq(ConfigVersion::getConfigCode, code)
                        .orderByDesc(ConfigVersion::getVersionNumber)
                        .last("LIMIT 50")
        ).stream().map(v -> toVersionResponse(v, false)).toList();
    }

    public ConfigVersionResponse getVersion(String type, String code, Integer versionNumber) {
        requireType(type);
        ConfigVersion version = requireVersion(type, code, versionNumber);
        return toVersionResponse(version, true);
    }

    // ---- 回滚 ----

    @Transactional
    public void rollback(Long operatorId, String type, String code, Integer versionNumber, String ip, String userAgent) {
        requireWritableType(type);
        ConfigVersion version = requireVersion(type, code, versionNumber);
        Map<String, Object> payload = readJsonMap(version.getVersionData());
        try {
            Map<String, Object> before = applyToLiveAndVersion(operatorId, type, code, payload, OP_ROLLBACK);
            scheduleCacheEvict(type);
            auditService.logSuccess(operatorId, AdminAuditActions.ROLLBACK_CONFIG, type, null, code,
                    "回滚到版本 " + versionNumber, before, payload, ip, userAgent);
        } catch (RuntimeException e) {
            auditService.logFailure(operatorId, AdminAuditActions.ROLLBACK_CONFIG, type, null, code,
                    "回滚到版本 " + versionNumber, e.getMessage(), ip, userAgent);
            throw e;
        }
    }

    // ---- diff ----

    public ConfigDiffResponse diff(String type, String code) {
        requireType(type);
        ConfigDraft draft = findDraft(type, code);
        Map<String, Object> draftData = draft == null ? null : readJsonMap(draft.getDraftData());
        Map<String, Object> current = adminResourceService.currentPayload(type, code);
        return new ConfigDiffResponse(draftData, current);
    }

    // ---- 启停 ----

    @Transactional
    public void setEnabled(Long operatorId, String type, String code, boolean enabled, String ip, String userAgent) {
        requireWritableType(type);
        Map<String, Object> before = adminResourceService.currentPayload(type, code);
        try {
            adminResourceService.setEnabled(type, code, enabled);
            scheduleCacheEvict(type);
            auditService.logSuccess(operatorId, AdminAuditActions.TOGGLE_CONFIG, type, null, code,
                    enabled ? "启用" : "禁用", before, Map.of("enabled", enabled ? 1 : 0), ip, userAgent);
        } catch (RuntimeException e) {
            auditService.logFailure(operatorId, AdminAuditActions.TOGGLE_CONFIG, type, null, code,
                    enabled ? "启用" : "禁用", e.getMessage(), ip, userAgent);
            throw e;
        }
    }

    // ---- 内部：发布/回滚共用 ----

    /** 写生效表 + 生成版本记录，返回写之前的生效值（before）。发布/回滚共用，保证一致。 */
    private Map<String, Object> applyToLiveAndVersion(Long operatorId, String type, String code,
                                                      Map<String, Object> payload, String opType) {
        Map<String, Object> before = adminResourceService.currentPayload(type, code);
        if (before == null) {
            adminResourceService.create(type, payload);
        } else {
            adminResourceService.update(type, code, payload);
        }
        int next = configVersionMapper.getLatestVersionNumber(type, code) + 1;
        ConfigVersion version = new ConfigVersion();
        version.setId(IdWorker.getId());
        version.setConfigType(type);
        version.setConfigCode(code);
        version.setVersionNumber(next);
        version.setVersionData(writeJson(payload));
        version.setOperationType(opType);
        version.setPublishedBy(operatorId);
        version.setPublishedAt(LocalDateTime.now());
        int inserted = configVersionMapper.insert(version);
        if (inserted != 1) {
            throw new BusinessException("配置版本保存失败", "CONFIG_VERSION_SAVE_FAILED");
        }
        return before;
    }

    /** 缓存清理注册到事务提交后；无事务时直接清。 */
    private void scheduleCacheEvict(String type) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    evictCaches(type);
                }
            });
        } else {
            evictCaches(type);
        }
    }

    private void evictCaches(String type) {
        for (String cacheName : CACHE_NAMES_BY_TYPE.getOrDefault(type, List.of())) {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        }
        gameConfigService.invalidate();
    }

    // ---- 内部工具 ----

    private void requireType(String type) {
        if (!adminResourceService.exists(type)) {
            throw new BusinessException("未知资源类型", "ADMIN_RESOURCE_TYPE_UNKNOWN");
        }
    }

    private void requireWritableType(String type) {
        requireType(type);
        if (!adminResourceService.isWritable(type)) {
            throw new BusinessException("该资源类型暂不支持配置发布流程", "ADMIN_RESOURCE_READONLY");
        }
    }

    private ConfigDraft findDraft(String type, String code) {
        return configDraftMapper.selectOne(
                new LambdaQueryWrapper<ConfigDraft>()
                        .eq(ConfigDraft::getConfigType, type)
                        .eq(ConfigDraft::getConfigCode, code));
    }

    private ConfigVersion requireVersion(String type, String code, Integer versionNumber) {
        ConfigVersion version = configVersionMapper.selectOne(
                new LambdaQueryWrapper<ConfigVersion>()
                        .eq(ConfigVersion::getConfigType, type)
                        .eq(ConfigVersion::getConfigCode, code)
                        .eq(ConfigVersion::getVersionNumber, versionNumber));
        if (version == null) {
            throw new BusinessException("版本不存在");
        }
        return version;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException("配置数据序列化失败");
        }
    }

    private Map<String, Object> readJsonMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new BusinessException("配置数据解析失败");
        }
    }

    private ConfigDraftResponse toDraftResponse(ConfigDraft d) {
        return new ConfigDraftResponse(d.getId(), d.getConfigType(), d.getConfigCode(), d.getDraftData(),
                d.getStatus(), d.getCreatedBy(), d.getUpdatedBy(), d.getCreatedAt(), d.getUpdatedAt());
    }

    private ConfigVersionResponse toVersionResponse(ConfigVersion v, boolean includeData) {
        return new ConfigVersionResponse(v.getId(), v.getConfigType(), v.getConfigCode(), v.getVersionNumber(),
                includeData ? v.getVersionData() : null, v.getOperationType(), v.getPublishedBy(), v.getPublishedAt());
    }
}
