package com.xiuxian.game.cost.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.cost.model.CostConsumeSummary;
import com.xiuxian.game.cost.model.CostConsumeTargetCommand;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.longtask.entity.LongTaskTemplate;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.sect.entity.SectTaskTemplate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CostRuleConsumeServiceTest {

    private SecretRealmEntryCostRuleProvider entryProvider;
    private SectTaskCostRuleProvider sectTaskProvider;
    private LongTaskCostRuleProvider longTaskProvider;
    private PlayerMapper playerMapper;
    private CostRuleConsumeService service;

    @BeforeEach
    void setUp() {
        entryProvider = mock(SecretRealmEntryCostRuleProvider.class);
        sectTaskProvider = mock(SectTaskCostRuleProvider.class);
        longTaskProvider = mock(LongTaskCostRuleProvider.class);
        playerMapper = mock(PlayerMapper.class);
        service = new CostRuleConsumeService(entryProvider, sectTaskProvider, longTaskProvider, playerMapper);
    }

    @Test
    void consumesSpiritStoneWhenSecretRealmEntryRuleExists() {
        when(entryProvider.targetsForEntry(template())).thenReturn(List.of(target("CURRENCY", "SPIRIT_STONE", 12)));
        when(playerMapper.spendSpiritStone(1L, 12L)).thenReturn(1);

        CostConsumeSummary summary = service.consumeSecretRealmEntry(1L, template());

        assertThat(summary.messages()).containsExactly("消耗灵石 12");
        verify(playerMapper).spendSpiritStone(1L, 12L);
    }

    @Test
    void missingSecretRealmEntryRuleMeansZeroCost() {
        when(entryProvider.targetsForEntry(template())).thenReturn(List.of());

        CostConsumeSummary summary = service.consumeSecretRealmEntry(1L, template());

        assertThat(summary.messages()).isEmpty();
        verify(playerMapper, never()).spendSpiritStone(1L, 12L);
    }

    @Test
    void throwsWhenSpiritStoneInsufficient() {
        when(entryProvider.targetsForEntry(template())).thenReturn(List.of(target("CURRENCY", "SPIRIT_STONE", 12)));
        when(playerMapper.spendSpiritStone(1L, 12L)).thenReturn(0);

        assertThatThrownBy(() -> service.consumeSecretRealmEntry(1L, template()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("灵石不足，无法进入秘境");
    }

    @Test
    void skipsUnsupportedTargetsAndConsumesNothingWhenNoSupportedCostRemains() {
        when(entryProvider.targetsForEntry(template())).thenReturn(List.of(
                target("ITEM", "SPIRIT_HERB", 1),
                target("CURRENCY", "GOLD_COIN", 10),
                target("CURRENCY", "SPIRIT_STONE", 0)
        ));

        CostConsumeSummary summary = service.consumeSecretRealmEntry(1L, template());

        assertThat(summary.messages()).isEmpty();
        verify(playerMapper, never()).spendSpiritStone(1L, 12L);
    }

    @Test
    void consumesSpiritStoneWhenSectTaskRuleExists() {
        when(sectTaskProvider.targetsForTask(sectTask())).thenReturn(List.of(target("SECT_TASK", 9001L, "SECT_CORE_LIGHT_NOTES", "CURRENCY", "SPIRIT_STONE", 36)));
        when(playerMapper.spendSpiritStone(1L, 36L)).thenReturn(1);

        CostConsumeSummary summary = service.consumeSectTask(1L, sectTask());

        assertThat(summary.messages()).containsExactly("消耗灵石 36");
        verify(playerMapper).spendSpiritStone(1L, 36L);
    }

    @Test
    void throwsSectTaskMessageWhenSpiritStoneInsufficient() {
        when(sectTaskProvider.targetsForTask(sectTask())).thenReturn(List.of(target("SECT_TASK", 9001L, "SECT_CORE_LIGHT_NOTES", "CURRENCY", "SPIRIT_STONE", 36)));
        when(playerMapper.spendSpiritStone(1L, 36L)).thenReturn(0);

        assertThatThrownBy(() -> service.consumeSectTask(1L, sectTask()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("灵石不足，无法完成供奉");
    }

    @Test
    void consumesScaledSpiritStoneWhenLongTaskRuleExists() {
        when(longTaskProvider.targetsForLongTask(longTask(), 4, 1))
                .thenReturn(List.of(target("LONG_TASK", 10022L, "MINE_SWORD_BLANK_TEMPERING_150M", "CURRENCY", "SPIRIT_STONE", 192)));
        when(playerMapper.spendSpiritStone(1L, 192L)).thenReturn(1);

        CostConsumeSummary summary = service.consumeLongTask(1L, longTask(), 4, 1);

        assertThat(summary.messages()).containsExactly("消耗灵石 192");
        verify(playerMapper).spendSpiritStone(1L, 192L);
    }

    @Test
    void throwsLongTaskMessageWhenSpiritStoneInsufficient() {
        when(longTaskProvider.targetsForLongTask(longTask(), 1, 1))
                .thenReturn(List.of(target("LONG_TASK", 10022L, "MINE_SWORD_BLANK_TEMPERING_150M", "CURRENCY", "SPIRIT_STONE", 48)));
        when(playerMapper.spendSpiritStone(1L, 48L)).thenReturn(0);

        assertThatThrownBy(() -> service.consumeLongTask(1L, longTask(), 1, 1))
                .isInstanceOf(BusinessException.class)
                .hasMessage("灵石不足，无法开始长期任务");
    }

    @Test
    void providerFailurePropagates() {
        when(longTaskProvider.targetsForLongTask(longTask(), 1, 1)).thenThrow(new IllegalStateException("temporary failure"));

        assertThatThrownBy(() -> service.consumeLongTask(1L, longTask(), 1, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("temporary failure");
        verify(playerMapper, never()).spendSpiritStone(1L, 48L);
    }

    private SecretRealmTemplate template() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9301L);
        template.setCode("HERB_GARDEN_REALM");
        template.setName("灵圃小境");
        return template;
    }

    private SectTaskTemplate sectTask() {
        SectTaskTemplate template = new SectTaskTemplate();
        template.setId(9001L);
        template.setCode("SECT_CORE_LIGHT_NOTES");
        template.setName("护送丹光札记");
        return template;
    }

    private LongTaskTemplate longTask() {
        LongTaskTemplate template = new LongTaskTemplate();
        template.setId(10022L);
        template.setCode("MINE_SWORD_BLANK_TEMPERING_150M");
        template.setName("剑坯温养");
        return template;
    }

    private CostConsumeTargetCommand target(String targetType, String targetCode, Integer quantity) {
        return target("SECRET_REALM_ENTRY", 9301L, "HERB_GARDEN_REALM", targetType, targetCode, quantity);
    }

    private CostConsumeTargetCommand target(String ownerType, Long ownerId, String ownerCode, String targetType, String targetCode, Integer quantity) {
        return new CostConsumeTargetCommand(
                ownerType,
                ownerId,
                ownerCode,
                targetType,
                null,
                targetCode,
                quantity,
                null,
                760000000000000001L,
                761000000000000001L,
                "CONSUME_ALL"
        );
    }
}
