package com.xiuxian.game.support;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xiuxian.game.meta.service.GameConfigService;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单元测试用的 {@link GameConfigService} 桩。返回与迁移脚本一致的默认调参值，
 * 这样依赖 game_config 的服务在测试中无需逐键打桩。
 */
public final class GameConfigStub {

    private GameConfigStub() {
    }

    private static Map<String, String> defaults() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("player.max_active_skills", "3");
        values.put("player.max_passive_skills", "4");
        values.put("player.max_skill_level", "10");
        values.put("equipment.max_level", "10");
        values.put("player.natural_hp_recovery_ratio_per_hour", "0.20");
        values.put("player.natural_mp_recovery_ratio_per_hour", "0.15");
        values.put("cultivation.offline_settlement_max_hours", "10");
        values.put("cultivation.hp_recovery_ratio_per_hour", "0.50");
        values.put("cultivation.mp_recovery_ratio_per_hour", "0.35");
        values.put("cultivation.rest_hp_recovery_ratio_per_hour", "2.00");
        values.put("cultivation.rest_mp_recovery_ratio_per_hour", "1.50");
        values.put("exploration.daily_limit", "5");
        values.put("exploration.cooldown_seconds", "60");
        values.put("exploration.intel.default_history_limit", "8");
        values.put("exploration.intel.cost_spirit_stone", "18");
        values.put("exploration.intel.risk_reduction", "12");
        values.put("exploration.max_supplies", "1");
        values.put("battle.max_supplies", "3");
        values.put("battle.retreat_talisman_code", "SHADOW_RETREAT_TALISMAN");
        values.put("battle.winrate.safe_threshold", "75");
        values.put("battle.winrate.even_threshold", "50");
        values.put("battle.winrate.danger_threshold", "30");
        values.put("sect.discovery_contribution", "3");
        values.put("sect.report_contribution", "1");
        values.put("sect.max_notice_length", "80");
        values.put("sect.daily_task_limit", "5");
        values.put("sect.max_level", "10");
        values.put("sect.upgrade_costs", "2400,7200,15000,30000,54000,90000,140000,210000,300000");
        values.put("sect.shop.daily_equipment_per_level", "2");
        values.put("sect.shop.daily_pills_per_level", "3");
        values.put("sect.shop.daily_materials_per_level", "2");
        values.put("sect.shop.daily_talismans_per_level", "1");
        values.put("skill.forget_refund_percent", "30");
        values.put("profession.max_level", "10");
        values.put("profession.level_exp_base", "100");
        values.put("worldboss.daily_attack_limit", "10");
        values.put("worldboss.top_limit", "10");
        values.put("world.delve.ttl_minutes", "30");
        values.put("world.delve.setback_keep_ratio", "0.65");
        values.put("world.delve.daily_yield", "100,70,50,30,30");
        values.put("world.delve.archetype.default", "STEADY");
        values.put("world.delve.archetype.node_type_map",
                "HERB_FIELD=STEADY,FIELD=STEADY,MARSH=STEADY,MINE=STEADY,ICE_FIELD=STEADY,"
                + "FOREST=JACKPOT,BEAST_DEN=JACKPOT,WASTELAND=JACKPOT,VOLCANO=JACKPOT,THUNDER=JACKPOT,ABYSS=JACKPOT,REEF=JACKPOT,"
                + "RUINS=SET_COLLECT,NECROPOLIS=SET_COLLECT,STAR_SEA=SET_COLLECT,VOID_RIFT=SET_COLLECT,"
                + "SKY_CITY=MILESTONE");
        values.put("world.delve.jackpot.yield", "100,100,95,90,90");
        values.put("world.delve.jackpot.rare_chance_percent", "8");
        values.put("world.delve.jackpot.rare_stone_per_depth", "30");
        values.put("world.delve.milestone.yield", "100,60,40,40,40");
        values.put("world.delve.dynamic.yield", "100,90,80,70,70");
        values.put("world.delve.dynamic.sky_bonus_percent", "20");
        values.put("world.delve.set_collect.yield", "100,90,80,70,70");
        values.put("world.delve.mine.cave_in_percent", "18");
        values.put("delve.same_realm_base_risk", "30");
        values.put("delve.depth_risk_step", "3");
        values.put("delve.risk_per_realm_diff", "5");
        values.put("delve.risk_min", "5");
        values.put("delve.risk_max", "95");
        values.put("monster.level.per_danger", "2.3");
        values.put("monster.level.base", "0");
        values.put("delve.risk_base", "30");
        values.put("delve.risk_per_level", "3");
        values.put("material.weekly_auxiliary_cap", "20");
        values.put("material.auxiliary_overcap_spirit_stone", "25");
        values.put("natal.grandmaster_title_code", "NATAL_GRAND_MASTER");
        values.put("sky.daily_count", "2");
        values.put("sky.effect_percent_cap", "15");
        values.put("tower.level.per_floor", "1.0");
        values.put("tower.level.base", "0");
        values.put("tower.auto_resolve_max_rounds", "200");
        values.put("tower.overflow.hp_growth_percent", "15");
        values.put("tower.overflow.attack_growth_percent", "10");
        values.put("tower.overflow.defense_growth_percent", "8");
        values.put("account.max_nickname_length", "20");
        values.put("chat.max_content_length", "500");
        values.put("chat.max_history_limit", "100");
        values.put("market.list_limit", "50");
        values.put("merchant.trade_record_limit", "20");
        values.put("merchant.default_merchant_code", "QINGYUN_MERCHANT");
        values.put("ranking.list_limit", "50");
        values.put("records.per_source_limit", "20");
        values.put("records.timeline_limit", "50");
        values.put("equipment.repair.material_code", "SPIRIT_HERB");
        values.put("equipment.repair.durability_per_material", "20");
        values.put("equipment.upgrade.material_code", "WOLF_FANG");
        values.put("pill.toxin.per_pill.common", "5");
        values.put("pill.toxin.per_pill.uncommon", "3");
        values.put("pill.toxin.per_pill.rare", "2");
        values.put("pill.toxin.per_pill.epic", "1");
        values.put("pill.toxin.per_pill.legendary", "0");
        values.put("pill.toxin.breakthrough_penalty_per_stack", "2");
        values.put("pill.toxin.breakthrough_penalty_cap", "30");
        return values;
    }

    /** 创建一个已按默认调参打桩的 GameConfigService mock。 */
    public static GameConfigService create() {
        Map<String, String> values = defaults();
        GameConfigService service = mock(GameConfigService.class);
        when(service.requiredValue(anyString())).thenAnswer(invocation -> required(values, invocation.getArgument(0)));
        when(service.value(anyString(), anyString())).thenAnswer(invocation -> {
            String value = values.get(invocation.<String>getArgument(0));
            return value == null ? invocation.getArgument(1) : value;
        });
        when(service.requiredInt(anyString())).thenAnswer(invocation -> Integer.parseInt(required(values, invocation.getArgument(0))));
        when(service.requiredPositiveInt(anyString())).thenAnswer(invocation -> Integer.parseInt(required(values, invocation.getArgument(0))));
        when(service.requiredLong(anyString())).thenAnswer(invocation -> Long.parseLong(required(values, invocation.getArgument(0))));
        when(service.requiredDouble(anyString())).thenAnswer(invocation -> Double.parseDouble(required(values, invocation.getArgument(0))));
        when(service.requiredIntList(anyString())).thenAnswer(invocation -> {
            String value = required(values, invocation.getArgument(0));
            return Arrays.stream(value.split(",")).map(String::trim).map(Integer::parseInt).toList();
        });
        // 可选读取：命中默认表则用配置值，否则回退到调用方传入的 default
        when(service.intValue(anyString(), anyInt())).thenAnswer(invocation -> {
            String value = values.get(invocation.<String>getArgument(0));
            return value == null ? invocation.<Integer>getArgument(1) : Integer.parseInt(value);
        });
        when(service.longValue(anyString(), anyLong())).thenAnswer(invocation -> {
            String value = values.get(invocation.<String>getArgument(0));
            return value == null ? invocation.<Long>getArgument(1) : Long.parseLong(value);
        });
        when(service.doubleValue(anyString(), anyDouble())).thenAnswer(invocation -> {
            String value = values.get(invocation.<String>getArgument(0));
            return value == null ? invocation.<Double>getArgument(1) : Double.parseDouble(value);
        });
        return service;
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null) {
            throw new IllegalStateException("GameConfigStub 缺少测试默认值：" + key);
        }
        return value;
    }

    /** 暴露默认键集合，便于断言或扩展。 */
    public static List<String> keys() {
        return List.copyOf(defaults().keySet());
    }
}
