package com.xiuxian.game.tower.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.mapper.NpcTemplateMapper;
import com.xiuxian.game.world.service.MonsterThreatScaling;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 心魔塔逐层敌人生成：从现有 npc_template 池按层数选取一只基础模板，
 * 再用 {@link MonsterThreatScaling} 把属性沿玩家四维曲线按"目标战斗等级"线性放大。
 *
 * <p>纯选池 + 缩放，无下游业务依赖（不引用 BattleService / TowerService），
 * 因此可被 BattleService（快照开战）与 TowerService（一键速结）共同复用而不形成循环依赖。
 *
 * <p>层数 → 目标战斗等级 g：g = clamp(round(level.per_floor * floor + level.base), 1, 36)，
 * 与威胁度缩放同轴（g = 境界序号*9 + 层数，练气1=1 … 元婴9=36）。
 */
@Service
public class TowerEncounterService {

    /** 塔池可选的 npc_type（排除 BOSS / WORLD_BOSS：那是专属玩法的本体）。 */
    private static final List<String> POOL_TYPES = List.of("MONSTER", "GUARDIAN", "ELITE", "BEAST");
    private static final String HP_OVERFLOW_GROWTH_CONFIG = "tower.overflow.hp_growth_percent";
    private static final String ATTACK_OVERFLOW_GROWTH_CONFIG = "tower.overflow.attack_growth_percent";
    private static final String DEFENSE_OVERFLOW_GROWTH_CONFIG = "tower.overflow.defense_growth_percent";

    private final NpcTemplateMapper npcTemplateMapper;
    private final GameConfigService gameConfigService;
    private final com.xiuxian.game.realm.service.RealmService realmService;

    public TowerEncounterService(NpcTemplateMapper npcTemplateMapper, GameConfigService gameConfigService,
            com.xiuxian.game.realm.service.RealmService realmService) {
        this.npcTemplateMapper = npcTemplateMapper;
        this.gameConfigService = gameConfigService;
        this.realmService = realmService;
    }

    /** 第 floor 层的守关敌人（已缩放）。floor 从 1 起。 */
    public NpcTemplate encounterFor(int floor) {
        int safeFloor = Math.max(1, floor);
        com.xiuxian.game.realm.model.RealmAxis axis = realmService.axis();
        int maxCombatLevel = axis.maxCombatLevel();
        double perFloor = gameConfigService.doubleValue("tower.level.per_floor", 1.0);
        int base = gameConfigService.intValue("tower.level.base", 0);
        long rawLevel = Math.round(perFloor * safeFloor) + base;
        int targetLevel = (int) Math.max(1, Math.min(maxCombatLevel, rawLevel));
        // 超出战斗等级天花板（境界数×每境界层数）的层数：境界阶梯已封顶，改为按层纯加数值，让塔顶不再被白刷。
        int overflow = (int) Math.max(0, rawLevel - maxCombatLevel);
        NpcTemplate baseTemplate = pickBaseTemplate(axis, safeFloor, targetLevel);
        NpcTemplate scaled = scaleTemplate(axis, baseTemplate, targetLevel);
        if (overflow > 0) {
            applyOverflowGrowth(scaled, overflow);
        }
        return scaled;
    }

    /**
     * 过顶成长：到达战斗等级上限后，每多一层按配置百分比<strong>线性</strong>放大守关怪四维
     * （HP/MP 用 hp 系数、攻击用 attack 系数、防御用 defense 系数），直到满级玩家也刷不动。
     * 线性而非复利，避免几层就爆炸；要更陡只需调大对应 game_config 百分比。
     */
    private void applyOverflowGrowth(NpcTemplate npc, int overflow) {
        double hpRate = gameConfigService.doubleValue(HP_OVERFLOW_GROWTH_CONFIG, 15) / 100.0;
        double attackRate = gameConfigService.doubleValue(ATTACK_OVERFLOW_GROWTH_CONFIG, 10) / 100.0;
        double defenseRate = gameConfigService.doubleValue(DEFENSE_OVERFLOW_GROWTH_CONFIG, 8) / 100.0;
        npc.setMaxHp(grow(npc.getMaxHp(), hpRate, overflow));
        npc.setMaxMp(grow(npc.getMaxMp(), hpRate, overflow));
        npc.setAttack(grow(npc.getAttack(), attackRate, overflow));
        npc.setDefense(grow(npc.getDefense(), defenseRate, overflow));
    }

    private int grow(Integer base, double perFloorRate, int overflow) {
        int safeBase = nullToOne(base);
        return (int) Math.max(1, Math.round(safeBase * (1.0 + perFloorRate * overflow)));
    }

    /** 该层守关敌人展示名（用于战斗 sourceName / 预览）。 */
    public String encounterName(int floor) {
        return "心魔塔·第 " + Math.max(1, floor) + " 层";
    }

    /**
     * 选基础模板：取池中战斗等级 ≤ 目标等级里最接近的一只（让缩放尽量"抬"而非凭空造），
     * 没有更低的就取池中最低的一只。同层全服一致（按 id 排序后取确定性的一只）。
     */
    private NpcTemplate pickBaseTemplate(com.xiuxian.game.realm.model.RealmAxis axis, int floor, int targetLevel) {
        List<NpcTemplate> pool = npcTemplateMapper.selectList(new LambdaQueryWrapper<NpcTemplate>()
                .in(NpcTemplate::getNpcType, POOL_TYPES)
                .orderByAsc(NpcTemplate::getId));
        if (pool.isEmpty()) {
            throw new BusinessException("心魔塔敌人池为空，请检查 npc_template 配置", "TOWER_NPC_POOL_EMPTY");
        }
        List<NpcTemplate> atOrBelow = new ArrayList<>();
        NpcTemplate lowest = pool.get(0);
        int lowestLevel = combatLevel(axis, lowest);
        for (NpcTemplate npc : pool) {
            int level = combatLevel(axis, npc);
            if (level < lowestLevel) {
                lowest = npc;
                lowestLevel = level;
            }
            if (level <= targetLevel) {
                atOrBelow.add(npc);
            }
        }
        if (atOrBelow.isEmpty()) {
            return lowest;
        }
        // 取 ≤ 目标等级中等级最高的一只；同等级用层数做确定性轮换，保证全服一致又不千层一面。
        atOrBelow.sort((a, b) -> Integer.compare(combatLevel(axis, b), combatLevel(axis, a)));
        int topLevel = combatLevel(axis, atOrBelow.get(0));
        List<NpcTemplate> top = new ArrayList<>();
        for (NpcTemplate npc : atOrBelow) {
            if (combatLevel(axis, npc) == topLevel) {
                top.add(npc);
            }
        }
        return top.get(floor % top.size());
    }

    private NpcTemplate scaleTemplate(com.xiuxian.game.realm.model.RealmAxis axis, NpcTemplate base, int targetLevel) {
        int templateLevel = combatLevel(axis, base);
        MonsterThreatScaling.ScaledStats stats = MonsterThreatScaling.scale(
                axis, templateLevel, targetLevel,
                nullToOne(base.getMaxHp()), nullToOne(base.getMaxMp()),
                nullToOne(base.getAttack()), nullToOne(base.getDefense()));
        NpcTemplate scaled = copyNpcTemplate(base);
        scaled.setRealm(stats.realm());
        scaled.setRealmLevel(stats.realmLevel());
        scaled.setMaxHp(stats.maxHp());
        scaled.setMaxMp(stats.maxMp());
        scaled.setAttack(stats.attack());
        scaled.setDefense(stats.defense());
        return scaled;
    }

    private int combatLevel(com.xiuxian.game.realm.model.RealmAxis axis, NpcTemplate npc) {
        return axis.combatLevel(npc.getRealm(), npc.getRealmLevel());
    }

    private int nullToOne(Integer value) {
        return value == null ? 1 : Math.max(1, value);
    }

    private NpcTemplate copyNpcTemplate(NpcTemplate source) {
        NpcTemplate copy = new NpcTemplate();
        copy.setId(source.getId());
        copy.setCode(source.getCode());
        copy.setName(source.getName());
        copy.setNpcType(source.getNpcType());
        copy.setRealm(source.getRealm());
        copy.setRealmLevel(source.getRealmLevel());
        copy.setMaxHp(source.getMaxHp());
        copy.setMaxMp(source.getMaxMp());
        copy.setAttack(source.getAttack());
        copy.setDefense(source.getDefense());
        copy.setDecisionTreeJson(source.getDecisionTreeJson());
        copy.setProfileText(source.getProfileText());
        copy.setOpeningLine(source.getOpeningLine());
        copy.setDefeatLine(source.getDefeatLine());
        copy.setVictoryLine(source.getVictoryLine());
        copy.setRespawnSeconds(source.getRespawnSeconds());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }
}
