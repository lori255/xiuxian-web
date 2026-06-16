package com.xiuxian.game.drop.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.drop.entity.DropRule;
import com.xiuxian.game.drop.entity.DropRuleItem;
import com.xiuxian.game.drop.mapper.DropRuleItemMapper;
import com.xiuxian.game.drop.mapper.DropRuleMapper;
import com.xiuxian.game.drop.model.DropRollContext;
import com.xiuxian.game.drop.model.DropRollItemResult;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.drop.random.DropRandomSource;
import com.xiuxian.game.sky.service.SkyPhenomenonEffect;
import com.xiuxian.game.sky.service.SkyPhenomenonService;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import org.junit.jupiter.api.Test;

class DropServiceTest {

    @Test
    void independentProbabilityOneAlwaysDrops() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "1.000000", null, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.empty()).isFalse();
        assertThat(result.rewards()).hasSize(1);
        DropRollItemResult reward = result.rewards().get(0);
        assertThat(reward.targetType()).isEqualTo("ITEM");
        assertThat(reward.targetCode()).isEqualTo("IRONWOOD_SWORD");
        assertThat(reward.quantity()).isEqualTo(1);
        assertThat(reward.sourceRuleId()).isEqualTo(101L);
        assertThat(reward.sourceRuleItemId()).isEqualTo(201L);
        assertThat(reward.sourceDropMode()).isEqualTo("INDEPENDENT");
    }

    @Test
    void independentProbabilityZeroDoesNotDrop() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "0.000000", null, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.empty()).isTrue();
    }

    @Test
    void independentProbabilityAboveOneIsRejected() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "1.250000", null, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        assertThatThrownBy(() -> service.roll("NPC", 3001L, DropRollContext.empty()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("掉落概率配置非法");
    }

    @Test
    void independentProbabilityBelowZeroIsRejected() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "-0.100000", null, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        assertThatThrownBy(() -> service.roll("NPC", 3001L, DropRollContext.empty()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("掉落概率配置非法");
    }

    @Test
    void independentProbabilityUsesInjectedRandomSourcePredictably() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem hit = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "0.250000", null, 1, 1, 1);
        DropRuleItem miss = item(202L, 101L, "ITEM", 6102L, "BONE_BLADE", "0.250000", null, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(hit, miss)), random().doubles(0.10, 0.30));

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.rewards())
                .extracting(DropRollItemResult::targetCode)
                .containsExactly("IRONWOOD_SWORD");
    }

    @Test
    void independentProbabilityAppliesActiveAllDropRateSkyEffect() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "0.200000", null, 1, 1, 1);
        SkyPhenomenonService skyPhenomenonService = org.mockito.Mockito.mock(SkyPhenomenonService.class);
        org.mockito.Mockito.when(skyPhenomenonService.activeEffects("DROP_RATE"))
                .thenReturn(List.of(new SkyPhenomenonEffect("SPIRIT_FOG", "DROP_RATE", "", "", "ALL", 15, null)));
        DropService service = new DropService(dropRuleMapper(List.of(rule)), dropRuleItemMapper(Map.of(101L, List.of(item))), random().doubles(0.22), skyPhenomenonService);

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.rewards())
                .extracting(DropRollItemResult::targetCode)
                .containsExactly("IRONWOOD_SWORD");
    }

    @Test
    void independentQuantityRangeUsesInjectedRandomSource() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "1.000000", null, 2, 5, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random().ints(4));

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.rewards()).hasSize(1);
        assertThat(result.rewards().get(0).quantity()).isEqualTo(4);
    }

    @Test
    void weightedOnlySelectsEntriesWithPositiveWeight() {
        DropRule rule = rule(101L, "MAP_NODE", 15003L, "SPIRIT_FIELD_NODE", "WEIGHTED", 1, 1, 1);
        DropRuleItem zero = item(201L, 101L, "ITEM", 6001L, "ZERO_WEIGHT", null, 0, 1, 1, 1);
        DropRuleItem negative = item(202L, 101L, "ITEM", 6002L, "NEGATIVE_WEIGHT", null, -1, 1, 1, 1);
        DropRuleItem valid = item(203L, 101L, "ITEM", 6003L, "SPIRIT_HERB", null, 10, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(zero, negative, valid)), random().ints(1));

        DropRollResult result = service.roll("MAP_NODE", 15003L, DropRollContext.empty());

        assertThat(result.rewards())
                .extracting(DropRollItemResult::targetCode)
                .containsExactly("SPIRIT_HERB");
    }

    @Test
    void weightedSelectionUsesInjectedRandomSourcePredictably() {
        DropRule rule = rule(101L, "MAP_NODE", 15003L, "SPIRIT_FIELD_NODE", "WEIGHTED", 1, 1, 1);
        DropRuleItem first = item(201L, 101L, "ITEM", 6001L, "FIRST", null, 2, 1, 1, 1);
        DropRuleItem second = item(202L, 101L, "ITEM", 6002L, "SECOND", null, 3, 1, 1, 1);
        DropRuleItem third = item(203L, 101L, "ITEM", 6003L, "THIRD", null, 5, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(first, second, third)), random().ints(4));

        DropRollResult result = service.roll("MAP_NODE", 15003L, DropRollContext.empty());

        assertThat(result.rewards())
                .extracting(DropRollItemResult::targetCode)
                .containsExactly("SECOND");
    }

    @Test
    void disabledDropRuleDoesNotParticipate() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 0);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "1.000000", null, 1, 1, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.empty()).isTrue();
    }

    @Test
    void disabledDropRuleItemDoesNotParticipate() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "1.000000", null, 1, 1, 0);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.empty()).isTrue();
    }

    @Test
    void currencyTargetCanEnterRollResult() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "CURRENCY", null, "SPIRIT_STONE", "1.000000", null, 5, 5, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.rewards()).hasSize(1);
        DropRollItemResult reward = result.rewards().get(0);
        assertThat(reward.targetType()).isEqualTo("CURRENCY");
        assertThat(reward.targetId()).isNull();
        assertThat(reward.targetCode()).isEqualTo("SPIRIT_STONE");
        assertThat(reward.quantity()).isEqualTo(5);
    }

    @Test
    void noDropRuleReturnsEmptyResult() {
        DropService service = service(List.of(), Map.of(), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.ownerType()).isEqualTo("NPC");
        assertThat(result.ownerId()).isEqualTo(3001L);
        assertThat(result.ownerCode()).isNull();
        assertThat(result.rewards()).isEmpty();
        assertThat(result.empty()).isTrue();
    }

    @Test
    void illegalDropModeSkipsOnlyThatRule() {
        DropRule invalid = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "UNKNOWN_MODE", 1, 1, 1);
        DropRule valid = rule(102L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem invalidItem = item(201L, 101L, "ITEM", 6101L, "INVALID_RULE_ITEM", "1.000000", null, 1, 1, 1);
        DropRuleItem validItem = item(202L, 102L, "ITEM", 6102L, "VALID_RULE_ITEM", "1.000000", null, 1, 1, 1);
        DropService service = service(List.of(invalid, valid), Map.of(101L, List.of(invalidItem), 102L, List.of(validItem)), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.rewards())
                .extracting(DropRollItemResult::targetCode)
                .containsExactly("VALID_RULE_ITEM");
    }

    @Test
    void quantityMaxLessThanMinUsesQuantityMin() {
        DropRule rule = rule(101L, "NPC", 3001L, "WILD_WOLF_DEMON", "INDEPENDENT", 1, 1, 1);
        DropRuleItem item = item(201L, 101L, "ITEM", 6101L, "IRONWOOD_SWORD", "1.000000", null, 5, 2, 1);
        DropService service = service(List.of(rule), Map.of(101L, List.of(item)), random());

        DropRollResult result = service.roll("NPC", 3001L, DropRollContext.empty());

        assertThat(result.rewards()).hasSize(1);
        assertThat(result.rewards().get(0).quantity()).isEqualTo(5);
    }

    @Test
    void dropChannelFiltersRulesWhenContextSpecifiesGather() {
        DropRule gather = rule(101L, "MAP_NODE", 15003L, "SPIRIT_FIELD_NODE", "WEIGHTED", "GATHER", 1, 1, 1);
        DropRule skillManual = rule(102L, "MAP_NODE", 15003L, "SPIRIT_FIELD_NODE", "WEIGHTED", "SKILL_MANUAL", 1, 1, 1);
        DropRuleItem herb = item(201L, 101L, "ITEM", 6003L, "SPIRIT_HERB", null, 10, 1, 1, 1);
        DropRuleItem manual = item(202L, 102L, "ITEM", 6201L, "SKILL_MANUAL_BASIC_SWORD_QI", null, 10, 1, 1, 1);
        DropService service = service(List.of(gather, skillManual), Map.of(101L, List.of(herb), 102L, List.of(manual)), random());

        DropRollResult result = service.roll("MAP_NODE", 15003L, new DropRollContext(null, null, "GATHER", null));

        assertThat(result.rewards())
                .extracting(DropRollItemResult::targetCode)
                .containsExactly("SPIRIT_HERB");
    }

    @Test
    void dropChannelFiltersRulesWhenContextSpecifiesSkillManual() {
        DropRule gather = rule(101L, "MAP_NODE", 15003L, "SPIRIT_FIELD_NODE", "WEIGHTED", "GATHER", 1, 1, 1);
        DropRule skillManual = rule(102L, "MAP_NODE", 15003L, "SPIRIT_FIELD_NODE", "WEIGHTED", "SKILL_MANUAL", 1, 1, 1);
        DropRuleItem herb = item(201L, 101L, "ITEM", 6003L, "SPIRIT_HERB", null, 10, 1, 1, 1);
        DropRuleItem manual = item(202L, 102L, "ITEM", 6201L, "SKILL_MANUAL_BASIC_SWORD_QI", null, 10, 1, 1, 1);
        DropService service = service(List.of(gather, skillManual), Map.of(101L, List.of(herb), 102L, List.of(manual)), random());

        DropRollResult result = service.roll("MAP_NODE", 15003L, new DropRollContext(null, null, "SKILL_MANUAL", null));

        assertThat(result.rewards())
                .extracting(DropRollItemResult::targetCode)
                .containsExactly("SKILL_MANUAL_BASIC_SWORD_QI");
    }

    @Test
    void unknownDropChannelReturnsEmptyResult() {
        DropRule gather = rule(101L, "MAP_NODE", 15003L, "SPIRIT_FIELD_NODE", "WEIGHTED", "GATHER", 1, 1, 1);
        DropRuleItem herb = item(201L, 101L, "ITEM", 6003L, "SPIRIT_HERB", null, 10, 1, 1, 1);
        DropService service = service(List.of(gather), Map.of(101L, List.of(herb)), random());

        DropRollResult result = service.roll("MAP_NODE", 15003L, new DropRollContext(null, null, "SKILL_MANUAL", null));

        assertThat(result.empty()).isTrue();
    }

    @Test
    void realmBoundedDropsOnlyForMatchingPlayerRealm() {
        DropRule rule = rule(101L, "MAP_NODE", 16001L, "ANY", "INDEPENDENT", "SKILL_MANUAL", 1, 1, 1);
        DropRuleItem foundationManual = item(201L, 101L, "ITEM", 1001L, "SKILL_MANUAL_FOUNDATION", "1.000000", null, 1, 1, 1);
        foundationManual.setRealmMin("FOUNDATION");
        foundationManual.setRealmMax("FOUNDATION");
        DropRuleItem goldenCoreManual = item(202L, 101L, "ITEM", 1002L, "SKILL_MANUAL_GOLDEN_CORE", "1.000000", null, 1, 1, 1);
        goldenCoreManual.setRealmMin("GOLDEN_CORE");
        goldenCoreManual.setRealmMax("GOLDEN_CORE");

        DropService service = realmAwareService(List.of(rule), Map.of(101L, List.of(foundationManual, goldenCoreManual)));

        // 金丹玩家：只应掉落金丹玉简，筑基玉简被境界过滤。
        DropRollResult goldenResult = service.roll("MAP_NODE", 16001L,
                new DropRollContext(1L, "GOLDEN_CORE", "SKILL_MANUAL", random()));
        assertThat(goldenResult.rewards()).extracting(DropRollItemResult::targetCode)
                .containsExactly("SKILL_MANUAL_GOLDEN_CORE");

        // 筑基玩家：只应掉落筑基玉简。
        DropRollResult foundationResult = service.roll("MAP_NODE", 16001L,
                new DropRollContext(2L, "FOUNDATION", "SKILL_MANUAL", random()));
        assertThat(foundationResult.rewards()).extracting(DropRollItemResult::targetCode)
                .containsExactly("SKILL_MANUAL_FOUNDATION");
    }

    @Test
    void unboundedDropsIgnoreRealmFilter() {
        DropRule rule = rule(101L, "MAP_NODE", 16001L, "ANY", "INDEPENDENT", "GATHER", 1, 1, 1);
        // 无 realm_min/max 的普通材料：任何境界玩家都应掉落（材料/装备不受境界门控）。
        DropRuleItem material = item(201L, 101L, "ITEM", 6003L, "SPIRIT_HERB", "1.000000", null, 1, 1, 1);
        DropService service = realmAwareService(List.of(rule), Map.of(101L, List.of(material)));

        DropRollResult result = service.roll("MAP_NODE", 16001L,
                new DropRollContext(1L, "GOLDEN_CORE", "GATHER", random()));
        assertThat(result.rewards()).extracting(DropRollItemResult::targetCode).containsExactly("SPIRIT_HERB");
    }

    private DropService realmAwareService(List<DropRule> rules, Map<Long, List<DropRuleItem>> items) {
        com.xiuxian.game.realm.service.RealmService realmService =
                org.mockito.Mockito.mock(com.xiuxian.game.realm.service.RealmService.class);
        org.mockito.Mockito.when(realmService.getRealmOrder("QI_REFINING")).thenReturn(0);
        org.mockito.Mockito.when(realmService.getRealmOrder("FOUNDATION")).thenReturn(1);
        org.mockito.Mockito.when(realmService.getRealmOrder("GOLDEN_CORE")).thenReturn(2);
        return new DropService(dropRuleMapper(rules), dropRuleItemMapper(items), null, null, realmService);
    }

    private DropService service(List<DropRule> rules, Map<Long, List<DropRuleItem>> items, DropRandomSource randomSource) {
        return new DropService(dropRuleMapper(rules), dropRuleItemMapper(items), randomSource);
    }

    private DropRuleMapper dropRuleMapper(List<DropRule> rules) {
        return (DropRuleMapper) Proxy.newProxyInstance(
                DropRuleMapper.class.getClassLoader(),
                new Class<?>[]{DropRuleMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectEnabledRulesByOwner" -> rules;
                    case "selectEnabledRulesByOwnerAndChannel" -> rules.stream()
                            .filter(rule -> args[2].equals(rule.getDropChannel()))
                            .toList();
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    private DropRuleItemMapper dropRuleItemMapper(Map<Long, List<DropRuleItem>> items) {
        return (DropRuleItemMapper) Proxy.newProxyInstance(
                DropRuleItemMapper.class.getClassLoader(),
                new Class<?>[]{DropRuleItemMapper.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "selectEnabledItemsByRuleId" -> items.getOrDefault((Long) args[0], List.of());
                    default -> throw new UnsupportedOperationException(method.getName());
                }
        );
    }

    private DropRule rule(Long id, String ownerType, Long ownerId, String ownerCode, String mode, Integer min, Integer max, Integer enabled) {
        return rule(id, ownerType, ownerId, ownerCode, mode, null, min, max, enabled);
    }

    private DropRule rule(Long id, String ownerType, Long ownerId, String ownerCode, String mode, String channel, Integer min, Integer max, Integer enabled) {
        DropRule rule = new DropRule();
        rule.setId(id);
        rule.setOwnerType(ownerType);
        rule.setOwnerId(ownerId);
        rule.setOwnerCode(ownerCode);
        rule.setDropMode(mode);
        rule.setDropChannel(channel);
        rule.setRollCountMin(min);
        rule.setRollCountMax(max);
        rule.setEnabled(enabled);
        return rule;
    }

    private DropRuleItem item(Long id, Long ruleId, String targetType, Long targetId, String targetCode, String probability, Integer weight, Integer quantityMin, Integer quantityMax, Integer enabled) {
        DropRuleItem item = new DropRuleItem();
        item.setId(id);
        item.setDropRuleId(ruleId);
        item.setTargetType(targetType);
        item.setTargetId(targetId);
        item.setTargetCode(targetCode);
        item.setProbability(probability == null ? null : new BigDecimal(probability));
        item.setWeight(weight);
        item.setQuantityMin(quantityMin);
        item.setQuantityMax(quantityMax);
        item.setEnabled(enabled);
        return item;
    }

    private FixedDropRandomSource random() {
        return new FixedDropRandomSource();
    }

    private static class FixedDropRandomSource implements DropRandomSource {
        private final Queue<Double> doubles = new ArrayDeque<>();
        private final Queue<Integer> ints = new ArrayDeque<>();

        private FixedDropRandomSource doubles(double... values) {
            for (double value : values) {
                doubles.add(value);
            }
            return this;
        }

        private FixedDropRandomSource ints(int... values) {
            for (int value : values) {
                ints.add(value);
            }
            return this;
        }

        @Override
        public double nextDouble() {
            return doubles.isEmpty() ? 0.0 : doubles.remove();
        }

        @Override
        public int nextIntInclusive(int min, int max) {
            if (max <= min) {
                return min;
            }
            return ints.isEmpty() ? min : ints.remove();
        }
    }
}
