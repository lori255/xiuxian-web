package com.xiuxian.game.world.service.delve;

import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.world.entity.MapNode;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 按 map_node.archetype_code ?? (node_type → 原型 映射) ?? 全局默认 ?? STEADY 解析节点产出原型。
 * 映射来自 game_config: world.delve.archetype.node_type_map = "HERB_FIELD=STEADY,FOREST=JACKPOT,..."。
 */
@Service
public class DelveArchetypeRegistry {

    private final Map<String, DelveArchetype> byCode = new HashMap<>();
    private final GameConfigService config;

    public DelveArchetypeRegistry(List<DelveArchetype> archetypes, GameConfigService config) {
        for (DelveArchetype archetype : archetypes) {
            byCode.put(archetype.code().toUpperCase(Locale.ROOT), archetype);
        }
        this.config = config;
    }

    public DelveArchetype resolve(MapNode node) {
        String code = node == null ? null : node.getArchetypeCode();
        if (code == null || code.isBlank()) {
            code = byNodeType(node == null ? null : node.getNodeType());
        }
        DelveArchetype resolved = code == null ? null : byCode.get(code.toUpperCase(Locale.ROOT));
        if (resolved != null) {
            return resolved;
        }
        DelveArchetype steady = byCode.get("STEADY");
        if (steady == null) {
            throw new IllegalStateException("STEADY 原型未注册");
        }
        return steady;
    }

    private String byNodeType(String nodeType) {
        String dflt = config.value("world.delve.archetype.default", "STEADY");
        if (nodeType == null || nodeType.isBlank()) {
            return dflt;
        }
        for (String pair : config.value("world.delve.archetype.node_type_map", "").split(",")) {
            String trimmed = pair.trim();
            int eq = trimmed.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            if (trimmed.substring(0, eq).trim().equalsIgnoreCase(nodeType)) {
                return trimmed.substring(eq + 1).trim();
            }
        }
        return dflt;
    }
}
