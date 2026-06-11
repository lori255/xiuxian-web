package com.xiuxian.game.reward.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.xiuxian.game.drop.model.DropRollItemResult;
import com.xiuxian.game.drop.model.DropRollResult;
import com.xiuxian.game.reward.model.RewardGrantTargetCommand;
import java.lang.reflect.Modifier;
import java.util.List;
import org.junit.jupiter.api.Test;

class DropRewardAdapterTest {

    private final DropRewardAdapter adapter = new DropRewardAdapter();

    @Test
    void convertsItemDropToItemRewardTarget() {
        DropRollResult result = result(List.of(
                reward("ITEM", 6101L, "IRONWOOD_SWORD", 2, "BOUND", 101L, 201L, "INDEPENDENT")
        ));

        List<RewardGrantTargetCommand> commands = adapter.toRewardTargets(result);

        assertThat(commands).hasSize(1);
        RewardGrantTargetCommand command = commands.get(0);
        assertThat(command.targetType()).isEqualTo("ITEM");
        assertThat(command.targetId()).isEqualTo(6101L);
        assertThat(command.targetCode()).isEqualTo("IRONWOOD_SWORD");
        assertThat(command.quantity()).isEqualTo(2);
        assertThat(command.bindType()).isEqualTo("BOUND");
    }

    @Test
    void convertsSpiritStoneCurrencyDropToCurrencyRewardTarget() {
        DropRollResult result = result(List.of(
                reward("CURRENCY", null, "SPIRIT_STONE", 30, null, 101L, 201L, "INDEPENDENT")
        ));

        List<RewardGrantTargetCommand> commands = adapter.toRewardTargets(result);

        assertThat(commands).hasSize(1);
        RewardGrantTargetCommand command = commands.get(0);
        assertThat(command.targetType()).isEqualTo("CURRENCY");
        assertThat(command.targetId()).isNull();
        assertThat(command.targetCode()).isEqualTo("SPIRIT_STONE");
        assertThat(command.quantity()).isEqualTo(30);
    }

    @Test
    void preservesRewardOrder() {
        DropRollResult result = result(List.of(
                reward("ITEM", 6101L, "FIRST_ITEM", 1, null, 101L, 201L, "INDEPENDENT"),
                reward("CURRENCY", null, "SPIRIT_STONE", 10, null, 101L, 202L, "INDEPENDENT"),
                reward("ITEM", 6102L, "SECOND_ITEM", 1, null, 102L, 203L, "WEIGHTED")
        ));

        List<RewardGrantTargetCommand> commands = adapter.toRewardTargets(result);

        assertThat(commands)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("FIRST_ITEM", "SPIRIT_STONE", "SECOND_ITEM");
    }

    @Test
    void skipsNonPositiveQuantity() {
        DropRollResult result = result(List.of(
                reward("ITEM", 6101L, "ZERO_ITEM", 0, null, 101L, 201L, "INDEPENDENT"),
                reward("ITEM", 6102L, "NEGATIVE_ITEM", -1, null, 101L, 202L, "INDEPENDENT"),
                reward("ITEM", 6103L, "VALID_ITEM", 1, null, 101L, 203L, "INDEPENDENT")
        ));

        List<RewardGrantTargetCommand> commands = adapter.toRewardTargets(result);

        assertThat(commands)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("VALID_ITEM");
    }

    @Test
    void skipsBlankTargetCode() {
        DropRollResult result = result(List.of(
                reward("ITEM", 6101L, "", 1, null, 101L, 201L, "INDEPENDENT"),
                reward("ITEM", 6102L, "  ", 1, null, 101L, 202L, "INDEPENDENT"),
                reward("ITEM", 6103L, "VALID_ITEM", 1, null, 101L, 203L, "INDEPENDENT")
        ));

        List<RewardGrantTargetCommand> commands = adapter.toRewardTargets(result);

        assertThat(commands)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("VALID_ITEM");
    }

    @Test
    void skipsUnknownTargetType() {
        DropRollResult result = result(List.of(
                reward("RESOURCE", null, "WOOD", 1, null, 101L, 201L, "INDEPENDENT"),
                reward("ITEM", 6101L, "VALID_ITEM", 1, null, 101L, 202L, "INDEPENDENT")
        ));

        List<RewardGrantTargetCommand> commands = adapter.toRewardTargets(result);

        assertThat(commands)
                .extracting(RewardGrantTargetCommand::targetCode)
                .containsExactly("VALID_ITEM");
    }

    @Test
    void preservesDropSourceFields() {
        DropRollResult result = result(List.of(
                reward("ITEM", 6101L, "IRONWOOD_SWORD", 2, "BOUND", 101L, 201L, "INDEPENDENT")
        ));

        RewardGrantTargetCommand command = adapter.toRewardTargets(result).get(0);

        assertThat(command.dropOwnerType()).isEqualTo("NPC");
        assertThat(command.dropOwnerId()).isEqualTo(3001L);
        assertThat(command.dropOwnerCode()).isEqualTo("WILD_WOLF_DEMON");
        assertThat(command.sourceRuleId()).isEqualTo(101L);
        assertThat(command.sourceRuleItemId()).isEqualTo(201L);
        assertThat(command.sourceDropMode()).isEqualTo("INDEPENDENT");
    }

    @Test
    void emptyDropRollResultConvertsToEmptyList() {
        assertThat(adapter.toRewardTargets(DropRollResult.empty("NPC", 3001L))).isEmpty();
    }

    @Test
    void nullDropRollResultConvertsToEmptyList() {
        assertThat(adapter.toRewardTargets(null)).isEmpty();
    }

    @Test
    void adapterDoesNotDependOnRewardServiceOrMappers() {
        assertThat(DropRewardAdapter.class.getDeclaredConstructors())
                .allSatisfy(constructor -> assertThat(constructor.getParameterCount()).isZero());
        assertThat(DropRewardAdapter.class.getDeclaredFields())
                .filteredOn(field -> !Modifier.isStatic(field.getModifiers()))
                .isEmpty();
    }

    private DropRollResult result(List<DropRollItemResult> rewards) {
        return new DropRollResult("NPC", 3001L, "WILD_WOLF_DEMON", rewards);
    }

    private DropRollItemResult reward(
            String targetType,
            Long targetId,
            String targetCode,
            Integer quantity,
            String bindType,
            Long sourceRuleId,
            Long sourceRuleItemId,
            String sourceDropMode
    ) {
        return new DropRollItemResult(
                targetType,
                targetId,
                targetCode,
                quantity,
                bindType,
                sourceRuleId,
                sourceRuleItemId,
                sourceDropMode
        );
    }
}
