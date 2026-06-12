package com.xiuxian.game.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.admin.entity.ConfigDraft;
import com.xiuxian.game.admin.entity.ConfigVersion;
import com.xiuxian.game.admin.mapper.ConfigDraftMapper;
import com.xiuxian.game.admin.mapper.ConfigVersionMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.service.GameConfigService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cache.CacheManager;

class AdminConfigWorkflowServiceTest {

    private static final long OP = 1001L;
    private static final String TYPE = "items";
    private static final String CODE = "VERIFY_ITEM";

    private AdminResourceService adminResourceService;
    private ConfigDraftMapper configDraftMapper;
    private ConfigVersionMapper configVersionMapper;
    private AdminAuditService auditService;
    private CacheManager cacheManager;
    private GameConfigService gameConfigService;
    private AdminConfigWorkflowService service;

    @BeforeEach
    void setUp() {
        adminResourceService = mock(AdminResourceService.class);
        configDraftMapper = mock(ConfigDraftMapper.class);
        configVersionMapper = mock(ConfigVersionMapper.class);
        auditService = mock(AdminAuditService.class);
        cacheManager = mock(CacheManager.class);
        gameConfigService = mock(GameConfigService.class);
        service = new AdminConfigWorkflowService(
                adminResourceService, configDraftMapper, configVersionMapper,
                auditService, new ObjectMapper(), cacheManager, gameConfigService);
        when(adminResourceService.exists(TYPE)).thenReturn(true);
        when(adminResourceService.isWritable(TYPE)).thenReturn(true);
    }

    @Test
    void publishWritesLiveTableAndGeneratesVersion() {
        ConfigDraft draft = draft("{\"code\":\"VERIFY_ITEM\",\"name\":\"丹\",\"enabled\":1}");
        when(configDraftMapper.selectOne(any())).thenReturn(draft);
        when(adminResourceService.currentPayload(TYPE, CODE)).thenReturn(null); // 新建场景
        when(configVersionMapper.getLatestVersionNumber(TYPE, CODE)).thenReturn(0);
        when(configVersionMapper.insert(any(ConfigVersion.class))).thenReturn(1);
        when(configDraftMapper.updateById(any(ConfigDraft.class))).thenReturn(1);

        service.publish(OP, TYPE, CODE, "首次发布", "127.0.0.1", "ua");

        // 写生效表（新建走 create）
        verify(adminResourceService).create(eq(TYPE), any());
        // 生成版本 v1 / PUBLISH
        ArgumentCaptor<ConfigVersion> versionCaptor = ArgumentCaptor.forClass(ConfigVersion.class);
        verify(configVersionMapper).insert(versionCaptor.capture());
        assertThat(versionCaptor.getValue().getVersionNumber()).isEqualTo(1);
        assertThat(versionCaptor.getValue().getOperationType()).isEqualTo("PUBLISH");
        // 草稿状态变为 PUBLISHED
        ArgumentCaptor<ConfigDraft> draftCaptor = ArgumentCaptor.forClass(ConfigDraft.class);
        verify(configDraftMapper).updateById(draftCaptor.capture());
        assertThat(draftCaptor.getValue().getStatus()).isEqualTo("PUBLISHED");
        // 审计成功
        verify(auditService).logSuccess(eq(OP), eq(AdminAuditActions.PUBLISH_CONFIG), eq(TYPE), any(), eq(CODE),
                anyString(), any(), any(), eq("127.0.0.1"), eq("ua"));
    }

    @Test
    void publishExistingUsesUpdate() {
        ConfigDraft draft = draft("{\"code\":\"VERIFY_ITEM\",\"name\":\"丹\"}");
        when(configDraftMapper.selectOne(any())).thenReturn(draft);
        when(adminResourceService.currentPayload(TYPE, CODE)).thenReturn(Map.of("code", CODE, "name", "旧"));
        when(configVersionMapper.getLatestVersionNumber(TYPE, CODE)).thenReturn(2);
        when(configVersionMapper.insert(any(ConfigVersion.class))).thenReturn(1);
        when(configDraftMapper.updateById(any(ConfigDraft.class))).thenReturn(1);

        service.publish(OP, TYPE, CODE, "更新", "ip", "ua");

        verify(adminResourceService).update(eq(TYPE), eq(CODE), any());
        verify(adminResourceService, never()).create(anyString(), any());
        ArgumentCaptor<ConfigVersion> v = ArgumentCaptor.forClass(ConfigVersion.class);
        verify(configVersionMapper).insert(v.capture());
        assertThat(v.getValue().getVersionNumber()).isEqualTo(3);
    }

    @Test
    void publishWithoutDraftFails() {
        when(configDraftMapper.selectOne(any())).thenReturn(null);
        assertThatThrownBy(() -> service.publish(OP, TYPE, CODE, "x", "ip", "ua"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("草稿不存在");
        verify(configVersionMapper, never()).insert(any(ConfigVersion.class));
    }

    @Test
    void publishRejectsWhenVersionInsertFails() {
        ConfigDraft draft = draft("{\"code\":\"VERIFY_ITEM\",\"name\":\"丹\"}");
        when(configDraftMapper.selectOne(any())).thenReturn(draft);
        when(adminResourceService.currentPayload(TYPE, CODE)).thenReturn(null);
        when(configVersionMapper.getLatestVersionNumber(TYPE, CODE)).thenReturn(0);
        when(configVersionMapper.insert(any(ConfigVersion.class))).thenReturn(0);

        assertThatThrownBy(() -> service.publish(OP, TYPE, CODE, "首次发布", "ip", "ua"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("配置版本保存失败");

        verify(configDraftMapper, never()).updateById(any(ConfigDraft.class));
    }

    @Test
    void publishRejectsWhenDraftStatusUpdateFails() {
        ConfigDraft draft = draft("{\"code\":\"VERIFY_ITEM\",\"name\":\"丹\"}");
        when(configDraftMapper.selectOne(any())).thenReturn(draft);
        when(adminResourceService.currentPayload(TYPE, CODE)).thenReturn(null);
        when(configVersionMapper.getLatestVersionNumber(TYPE, CODE)).thenReturn(0);
        when(configVersionMapper.insert(any(ConfigVersion.class))).thenReturn(1);
        when(configDraftMapper.updateById(any(ConfigDraft.class))).thenReturn(0);

        assertThatThrownBy(() -> service.publish(OP, TYPE, CODE, "首次发布", "ip", "ua"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("草稿状态保存失败");
    }

    @Test
    void rollbackGeneratesRollbackVersion() {
        ConfigVersion v1 = new ConfigVersion();
        v1.setConfigType(TYPE);
        v1.setConfigCode(CODE);
        v1.setVersionNumber(1);
        v1.setVersionData("{\"code\":\"VERIFY_ITEM\",\"name\":\"v1\"}");
        when(configVersionMapper.selectOne(any())).thenReturn(v1);
        when(adminResourceService.currentPayload(TYPE, CODE)).thenReturn(Map.of("code", CODE, "name", "v2"));
        when(configVersionMapper.getLatestVersionNumber(TYPE, CODE)).thenReturn(2);
        when(configVersionMapper.insert(any(ConfigVersion.class))).thenReturn(1);

        service.rollback(OP, TYPE, CODE, 1, "ip", "ua");

        verify(adminResourceService).update(eq(TYPE), eq(CODE), any());
        ArgumentCaptor<ConfigVersion> v = ArgumentCaptor.forClass(ConfigVersion.class);
        verify(configVersionMapper).insert(v.capture());
        assertThat(v.getValue().getVersionNumber()).isEqualTo(3);
        assertThat(v.getValue().getOperationType()).isEqualTo("ROLLBACK");
        verify(auditService).logSuccess(eq(OP), eq(AdminAuditActions.ROLLBACK_CONFIG), eq(TYPE), any(), eq(CODE),
                anyString(), any(), any(), anyString(), anyString());
    }

    @Test
    void rollbackMissingVersionFails() {
        when(configVersionMapper.selectOne(any())).thenReturn(null);
        assertThatThrownBy(() -> service.rollback(OP, TYPE, CODE, 9, "ip", "ua"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("版本不存在");
    }

    @Test
    void nonWritableTypeRejectedForPublish() {
        when(adminResourceService.isWritable("shopItems")).thenReturn(false);
        when(adminResourceService.exists("shopItems")).thenReturn(true);
        assertThatThrownBy(() -> service.publish(OP, "shopItems", "1", "x", "ip", "ua"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("不支持");
    }

    @Test
    void validateDelegatesAndReportsErrors() {
        // 校验通过
        service.validate(TYPE, CODE, Map.of("code", CODE));
        verify(adminResourceService).validate(eq(TYPE), eq(CODE), any());
        // 校验失败转为 invalid
        AdminResourceService failing = mock(AdminResourceService.class);
        when(failing.exists(TYPE)).thenReturn(true);
        when(failing.isWritable(TYPE)).thenReturn(true);
        org.mockito.Mockito.doThrow(new BusinessException("code 不能为空"))
                .when(failing).validate(anyString(), anyString(), any());
        AdminConfigWorkflowService svc2 = new AdminConfigWorkflowService(
                failing, configDraftMapper, configVersionMapper, auditService,
                new ObjectMapper(), cacheManager, gameConfigService);
        var resp = svc2.validate(TYPE, CODE, Map.of());
        assertThat(resp.valid()).isFalse();
        assertThat(resp.errors()).isNotEmpty();
    }

    private ConfigDraft draft(String data) {
        ConfigDraft d = new ConfigDraft();
        d.setId(1L);
        d.setConfigType(TYPE);
        d.setConfigCode(CODE);
        d.setDraftData(data);
        d.setStatus("DRAFT");
        return d;
    }
}
