package com.xiuxian.game.meta.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiuxian.game.meta.entity.MetaCodeRegistry;
import com.xiuxian.game.meta.mapper.MetaCodeRegistryMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MetaCodeRegistryServiceTest {

    @Test
    void nameReturnsEnabledRegistryNameByCategoryAndCode() {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("ITEM_TYPE", "PILL", "丹药", 10, 1),
                registry("ITEM_TYPE", "MATERIAL", "材料", 20, 1)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 60_000L);

        String name = service.name("ITEM_TYPE", "PILL");

        assertThat(name).isEqualTo("丹药");
    }

    @Test
    void disabledRegistryEntriesAreIgnored() {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("ITEM_TYPE", "PILL", "旧丹药", 10, 0)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 60_000L);

        String name = service.name("ITEM_TYPE", "PILL");

        assertThat(name).isEqualTo("PILL");
    }

    @Test
    void unknownCodeFallsBackToCode() {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("ITEM_TYPE", "PILL", "丹药", 10, 1)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 60_000L);

        String name = service.name("ITEM_TYPE", "UNKNOWN_TYPE");

        assertThat(name).isEqualTo("UNKNOWN_TYPE");
    }

    @Test
    void namesReturnsEnabledEntriesForSingleCategory() {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("ITEM_TYPE", "PILL", "丹药", 10, 1),
                registry("ITEM_TYPE", "MATERIAL", "材料", 20, 1),
                registry("RARITY", "COMMON", "凡品", 10, 1)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 60_000L);

        Map<String, String> names = service.names("ITEM_TYPE");

        assertThat(names)
                .containsEntry("PILL", "丹药")
                .containsEntry("MATERIAL", "材料")
                .doesNotContainKey("COMMON");
    }

    @Test
    void namesByCategoryReturnsGroupedEnabledEntries() {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("ITEM_TYPE", "PILL", "丹药", 10, 1),
                registry("RARITY", "COMMON", "凡品", 10, 1),
                registry("REALM", "QI_REFINING", "练气", 10, 1)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 60_000L);

        Map<String, Map<String, String>> grouped = service.namesByCategory(List.of("ITEM_TYPE", "RARITY"));

        assertThat(grouped).containsOnlyKeys("ITEM_TYPE", "RARITY");
        assertThat(grouped.get("ITEM_TYPE")).containsEntry("PILL", "丹药");
        assertThat(grouped.get("RARITY")).containsEntry("COMMON", "凡品");
    }

    @Test
    void optionsAreSortedBySortOrderThenCode() {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("RARITY", "EPIC", "极品", 40, 1),
                registry("RARITY", "COMMON", "凡品", 10, 1),
                registry("RARITY", "RARE", "上品", 30, 1)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 60_000L);

        List<String> codes = service.options("RARITY").stream()
                .map(option -> option.code())
                .toList();

        assertThat(codes).containsExactly("COMMON", "RARE", "EPIC");
    }

    @Test
    void cacheHitDoesNotReloadMapperBeforeTtlExpires() {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("ITEM_TYPE", "PILL", "丹药", 10, 1)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 60_000L);

        assertThat(service.name("ITEM_TYPE", "PILL")).isEqualTo("丹药");
        assertThat(service.name("ITEM_TYPE", "PILL")).isEqualTo("丹药");

        verify(mapper, times(1)).selectList(any(Wrapper.class));
    }

    @Test
    void cacheExpiresAndReloadsMapper() throws InterruptedException {
        MetaCodeRegistryMapper mapper = mapperReturning(List.of(
                registry("ITEM_TYPE", "PILL", "丹药", 10, 1)
        ));
        MetaCodeRegistryService service = new MetaCodeRegistryService(mapper, 1L);

        assertThat(service.name("ITEM_TYPE", "PILL")).isEqualTo("丹药");
        Thread.sleep(3L);
        assertThat(service.name("ITEM_TYPE", "PILL")).isEqualTo("丹药");

        verify(mapper, times(2)).selectList(any(Wrapper.class));
    }

    private MetaCodeRegistryMapper mapperReturning(List<MetaCodeRegistry> rows) {
        MetaCodeRegistryMapper mapper = mock(MetaCodeRegistryMapper.class);
        when(mapper.selectList(any(Wrapper.class))).thenReturn(rows);
        return mapper;
    }

    private MetaCodeRegistry registry(String category, String code, String name, int sortOrder, int enabled) {
        MetaCodeRegistry registry = new MetaCodeRegistry();
        registry.setCategory(category);
        registry.setCode(code);
        registry.setName(name);
        registry.setSortOrder(sortOrder);
        registry.setEnabled(enabled);
        return registry;
    }
}
