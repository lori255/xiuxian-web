package com.xiuxian.game.player.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.dto.CultivationPathResponse;
import com.xiuxian.game.player.entity.PathTemplate;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerPath;
import com.xiuxian.game.player.mapper.PathTemplateMapper;
import com.xiuxian.game.player.mapper.PlayerPathMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CultivationPathService {

    private static final String UNLOCK_TEXT = "练气 3 层后开启";

    private final PlayerService playerService;
    private final PathTemplateMapper pathTemplateMapper;
    private final PlayerPathMapper playerPathMapper;
    private final ObjectMapper objectMapper;

    public CultivationPathService(
            PlayerService playerService,
            PathTemplateMapper pathTemplateMapper,
            PlayerPathMapper playerPathMapper,
            ObjectMapper objectMapper
    ) {
        this.playerService = playerService;
        this.pathTemplateMapper = pathTemplateMapper;
        this.playerPathMapper = playerPathMapper;
        this.objectMapper = objectMapper;
    }

    public List<CultivationPathResponse> list(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        PlayerPath selectedPath = playerPathMapper.selectById(playerId);
        return templates().stream()
                .map(template -> toResponse(player, selectedPath, template))
                .toList();
    }

    public Optional<CultivationPathResponse> current(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        PlayerPath selectedPath = playerPathMapper.selectById(playerId);
        if (selectedPath == null) {
            return Optional.empty();
        }
        PathTemplate template = pathTemplateMapper.selectById(selectedPath.getPathCode());
        if (template == null || template.getEnabled() == null || template.getEnabled() != 1) {
            return Optional.empty();
        }
        return Optional.of(toResponse(player, selectedPath, template));
    }

    public boolean canSelectPath(Player player) {
        int realmIndex = playerService.realmIndex(player.getRealm());
        int realmLevel = player.getRealmLevel() == null ? 1 : player.getRealmLevel();
        return realmIndex > 0 || ("QI_REFINING".equals(player.getRealm()) && realmLevel >= 3);
    }

    /**
     * 获取战斗准备提示
     * 从数据库配置读取，替代硬编码
     */
    public List<String> battlePreparationHints(Long playerId) {
        return current(playerId)
                .flatMap(path -> {
                    PathTemplate template = pathTemplateMapper.selectById(path.pathCode());
                    if (template == null || template.getBattleHintsJson() == null) {
                        return Optional.empty();
                    }
                    return Optional.of(parseJsonArray(template.getBattleHintsJson()));
                })
                .orElse(List.of());
    }

    /**
     * 获取世界行动提示（保留原有逻辑，未来可配置化）
     *
     * @deprecated 未来可通过数据库配置替代
     */
    @Deprecated
    public List<String> worldActionHints(CultivationPathResponse path, String actionCode) {
        if (path == null) {
            return List.of();
        }
        return switch (path.pathCode()) {
            case "SWORD" -> switch (actionCode) {
                case "CHALLENGE", "SEARCH" -> List.of("剑修路线：遗迹、剑痕和敌踪更适合作为下一步目标。");
                default -> List.of();
            };
            case "BODY" -> switch (actionCode) {
                case "CHALLENGE", "CAMP" -> List.of("体修路线：高风险行动前先扎营，能减少连续失败压力。");
                default -> List.of();
            };
            case "ALCHEMY" -> switch (actionCode) {
                case "GATHER", "SCOUT" -> List.of("丹修路线：优先辨认灵草和毒瘴线索，材料可用于丹药与坊市。");
                default -> List.of();
            };
            case "SPELL" -> switch (actionCode) {
                case "SEARCH", "ENTER_LOCATION" -> List.of("法修路线：阵法、五行地形和秘境入口值得优先排查。");
                default -> List.of();
            };
            default -> List.of();
        };
    }

    @Transactional
    public List<CultivationPathResponse> select(Long playerId, String pathCode) {
        Player player = playerService.requirePlayer(playerId);
        PathTemplate template = pathTemplateMapper.selectById(pathCode == null ? "" : pathCode.trim().toUpperCase());
        if (template == null || template.getEnabled() == null || template.getEnabled() != 1) {
            throw new BusinessException("修行路线不存在");
        }
        if (!canSelectPath(player)) {
            throw new BusinessException("达到练气 3 层后才能选择修行路线");
        }
        PlayerPath existing = playerPathMapper.selectById(playerId);
        if (existing != null) {
            if (template.getCode().equals(existing.getPathCode())) {
                return list(playerId);
            }
            throw new BusinessException("重修路线功能尚未开放");
        }
        PlayerPath selected = new PlayerPath();
        selected.setPlayerId(playerId);
        selected.setPathCode(template.getCode());
        selected.setLevel(1);
        selected.setExp(0L);
        selected.setSelectedAt(LocalDateTime.now());
        playerPathMapper.insert(selected);
        return list(playerId);
    }

    @Transactional
    public List<CultivationPathResponse> upgrade(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        PlayerPath playerPath = playerPathMapper.selectById(playerId);
        if (playerPath == null) {
            throw new BusinessException("尚未选择修行路线");
        }
        PathTemplate template = pathTemplateMapper.selectById(playerPath.getPathCode());
        if (template == null || template.getEnabled() == null || template.getEnabled() != 1) {
            throw new BusinessException("修行路线不存在");
        }
        int currentLevel = Math.max(1, playerPath.getLevel() == null ? 1 : playerPath.getLevel());
        long currentExp = Math.max(0L, playerPath.getExp() == null ? 0L : playerPath.getExp());
        int maxLevel = 50;
        if (currentLevel >= maxLevel) {
            throw new BusinessException("修行路线已达最高等级");
        }
        long requiredExp = 100L * currentLevel * currentLevel;
        if (currentExp < requiredExp) {
            throw new BusinessException("路线经验不足，需要 " + requiredExp + "，当前 " + currentExp);
        }
        playerPath.setLevel(currentLevel + 1);
        playerPath.setExp(currentExp - requiredExp);
        playerPathMapper.updateById(playerPath);
        return list(playerId);
    }

    @Transactional
    public void addExp(Long playerId, long exp) {
        if (exp <= 0) {
            return;
        }
        PlayerPath playerPath = playerPathMapper.selectById(playerId);
        if (playerPath == null) {
            return;
        }
        long currentExp = Math.max(0L, playerPath.getExp() == null ? 0L : playerPath.getExp());
        playerPath.setExp(currentExp + exp);
        playerPathMapper.updateById(playerPath);
    }

    private List<PathTemplate> templates() {
        return pathTemplateMapper.selectList(new LambdaQueryWrapper<PathTemplate>()
                .eq(PathTemplate::getEnabled, 1)
                .orderByAsc(PathTemplate::getCode));
    }

    private CultivationPathResponse toResponse(Player player, PlayerPath selectedPath, PathTemplate template) {
        boolean selected = selectedPath != null && template.getCode().equals(selectedPath.getPathCode());
        boolean hasSelected = selectedPath != null;
        boolean unlocked = canSelectPath(player);
        boolean selectable = !hasSelected && unlocked;
        String lockedReason = "";
        if (selected) {
            lockedReason = "当前路线";
        } else if (hasSelected) {
            lockedReason = "已选择" + pathName(selectedPath.getPathCode());
        } else if (!unlocked) {
            lockedReason = UNLOCK_TEXT;
        }
        return new CultivationPathResponse(
                template.getCode(),
                template.getName(),
                template.getDescription(),
                selected ? Math.max(1, selectedPath.getLevel() == null ? 1 : selectedPath.getLevel()) : 0,
                selected ? Math.max(0L, selectedPath.getExp() == null ? 0L : selectedPath.getExp()) : 0L,
                selected,
                selectable,
                lockedReason,
                bonusText(template.getCode()),
                explorationText(template.getCode()),
                recommendedSkillPaths(template.getCode()),
                nextNode(template.getCode(), selected),
                selected ? selectedPath.getSelectedAt() : null
        );
    }

    private String pathName(String code) {
        return switch (code == null ? "" : code) {
            case "SWORD" -> "剑修";
            case "BODY" -> "体修";
            case "ALCHEMY" -> "丹修";
            case "SPELL" -> "法修";
            default -> "既有路线";
        };
    }

    private List<String> bonusText(String code) {
        return switch (code == null ? "" : code) {
            case "SWORD" -> List.of("攻击倾向 +6%", "战斗准备更重视破防和爆发");
            case "BODY" -> List.of("气血倾向 +8%", "防御倾向 +4%");
            case "ALCHEMY" -> List.of("灵力倾向 +4%", "补给、丹毒和灵草目标优先");
            case "SPELL" -> List.of("灵力倾向 +8%", "五行术法和控制策略优先");
            default -> List.of("路线加成待定");
        };
    }

    private List<String> explorationText(String code) {
        return switch (code == null ? "" : code) {
            case "SWORD" -> List.of("遗迹、剑痕和残影事件优先推荐");
            case "BODY" -> List.of("高风险地块、荒原和秘境容错优先推荐");
            case "ALCHEMY" -> List.of("灵草、毒瘴、炼丹材料和坊市供给优先推荐");
            case "SPELL" -> List.of("阵法、五行地形和控场战斗优先推荐");
            default -> List.of("探索偏好待定");
        };
    }

    private List<String> recommendedSkillPaths(String code) {
        return switch (code == null ? "" : code) {
            case "SWORD" -> List.of("COMBAT");
            case "BODY" -> List.of("BODY", "DEFENSE");
            case "ALCHEMY" -> List.of("HEAL", "TUNA");
            case "SPELL" -> List.of("COMBAT", "CONTROL", "DEFENSE");
            default -> List.of();
        };
    }

    private String nextNode(String code, boolean selected) {
        if (!selected) {
            return "选择后会改变目标推荐和功法搭配提示";
        }
        return switch (code == null ? "" : code) {
            case "SWORD" -> "下一节点：完成一次遗迹或强敌斗法";
            case "BODY" -> "下一节点：完成一次高风险地块行动";
            case "ALCHEMY" -> "下一节点：完成一次灵草或丹药相关目标";
            case "SPELL" -> "下一节点：完成一次五行或阵法相关目标";
            default -> "下一节点：继续修行";
        };
    }

    /**
     * 解析 JSON 数组为字符串列表
     */
    private List<String> parseJsonArray(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
