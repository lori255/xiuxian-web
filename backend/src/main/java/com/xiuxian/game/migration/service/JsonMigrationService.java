package com.xiuxian.game.migration.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.service.DropTableParser;
import com.xiuxian.game.exploration.entity.SecretRealmDrop;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.exploration.mapper.SecretRealmDropMapper;
import com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.npc.entity.NpcDrop;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcDropMapper;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import java.math.BigDecimal;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * JSON字段数据迁移服务
 * 用于将JSON列数据迁移到关系表
 */
@Slf4j
@Service
public class JsonMigrationService {

    private final SecretRealmTemplateMapper realmTemplateMapper;
    private final SecretRealmDropMapper realmDropMapper;
    private final NpcTemplateMapper npcTemplateMapper;
    private final NpcDropMapper npcDropMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final DropTableParser dropTableParser;
    private final ObjectMapper objectMapper;

    public JsonMigrationService(
            SecretRealmTemplateMapper realmTemplateMapper,
            SecretRealmDropMapper realmDropMapper,
            NpcTemplateMapper npcTemplateMapper,
            NpcDropMapper npcDropMapper,
            ItemTemplateMapper itemTemplateMapper,
            DropTableParser dropTableParser,
            ObjectMapper objectMapper) {
        this.realmTemplateMapper = realmTemplateMapper;
        this.realmDropMapper = realmDropMapper;
        this.npcTemplateMapper = npcTemplateMapper;
        this.npcDropMapper = npcDropMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.dropTableParser = dropTableParser;
        this.objectMapper = objectMapper;
    }

    /**
     * 迁移秘境掉落表
     */
    @Transactional
    public MigrationResult migrateSecretRealmDrops() {
        List<SecretRealmTemplate> realms = realmTemplateMapper.selectList(null);
        int success = 0;
        int failed = 0;
        int skipped = 0;

        for (SecretRealmTemplate realm : realms) {
            try {
                String json = realm.getDropTableJson();
                if (json == null || json.isBlank()) {
                    skipped++;
                    continue;
                }

                JsonNode root = objectMapper.readTree(json);
                if (!root.isArray()) {
                    log.warn("秘境 {} 掉落表不是数组格式", realm.getCode());
                    failed++;
                    continue;
                }

                for (JsonNode item : root) {
                    String itemTemplateId = item.get("itemTemplateId").asText();
                    Long itemId = Long.parseLong(itemTemplateId);

                    // 验证物品存在
                    ItemTemplate itemTemplate = itemTemplateMapper.selectById(itemId);
                    if (itemTemplate == null) {
                        log.warn("物品不存在: {}", itemTemplateId);
                        continue;
                    }

                    SecretRealmDrop drop = new SecretRealmDrop();
                    drop.setId(IdWorker.getId());
                    drop.setRealmId(realm.getId());
                    drop.setItemTemplateId(itemId);
                    drop.setDropChance(BigDecimal.valueOf(item.get("chance").asDouble()));
                    drop.setMinQuantity(item.has("minQuantity") ? item.get("minQuantity").asInt() : 1);
                    drop.setMaxQuantity(item.has("maxQuantity") ? item.get("maxQuantity").asInt() : 1);
                    drop.setWeight(100);
                    drop.setEnabled(1);

                    realmDropMapper.insert(drop);
                }

                success++;
                log.info("迁移秘境掉落成功: {} ({})", realm.getName(), realm.getCode());

            } catch (Exception e) {
                failed++;
                log.error("迁移秘境掉落失败: {} ({})", realm.getName(), realm.getCode(), e);
            }
        }

        return new MigrationResult("SecretRealmDrop", success, failed, skipped);
    }

    /**
     * 迁移NPC掉落表
     */
    @Transactional
    public MigrationResult migrateNpcDrops() {
        List<NpcTemplate> npcs = npcTemplateMapper.selectList(null);
        int success = 0;
        int failed = 0;
        int skipped = 0;

        for (NpcTemplate npc : npcs) {
            try {
                String json = npc.getDropTableJson();
                if (json == null || json.isBlank()) {
                    skipped++;
                    continue;
                }

                JsonNode root = objectMapper.readTree(json);
                if (!root.isArray()) {
                    log.warn("NPC {} 掉落表不是数组格式", npc.getCode());
                    failed++;
                    continue;
                }

                for (JsonNode item : root) {
                    String itemTemplateId = item.get("itemTemplateId").asText();
                    Long itemId = Long.parseLong(itemTemplateId);

                    // 验证物品存在
                    ItemTemplate itemTemplate = itemTemplateMapper.selectById(itemId);
                    if (itemTemplate == null) {
                        log.warn("物品不存在: {}", itemTemplateId);
                        continue;
                    }

                    NpcDrop drop = new NpcDrop();
                    drop.setId(IdWorker.getId());
                    drop.setNpcTemplateId(npc.getId());
                    drop.setItemTemplateId(itemId);
                    drop.setDropChance(BigDecimal.valueOf(item.get("chance").asDouble()));
                    drop.setMinQuantity(item.has("minQuantity") ? item.get("minQuantity").asInt() : 1);
                    drop.setMaxQuantity(item.has("maxQuantity") ? item.get("maxQuantity").asInt() : 1);
                    drop.setWeight(100);
                    drop.setEnabled(1);

                    npcDropMapper.insert(drop);
                }

                success++;
                log.info("迁移NPC掉落成功: {} ({})", npc.getName(), npc.getCode());

            } catch (Exception e) {
                failed++;
                log.error("迁移NPC掉落失败: {} ({})", npc.getName(), npc.getCode(), e);
            }
        }

        return new MigrationResult("NpcDrop", success, failed, skipped);
    }

    /**
     * 执行所有迁移
     */
    public List<MigrationResult> migrateAll() {
        log.info("开始JSON数据迁移...");

        List<MigrationResult> results = List.of(
            migrateSecretRealmDrops(),
            migrateNpcDrops()
            // 后续添加其他迁移...
        );

        log.info("JSON数据迁移完成");
        return results;
    }

    /**
     * 迁移结果记录
     */
    public record MigrationResult(
        String tableName,
        int success,
        int failed,
        int skipped
    ) {
        @Override
        public String toString() {
            return String.format("%s: 成功=%d, 失败=%d, 跳过=%d",
                tableName, success, failed, skipped);
        }
    }
}
