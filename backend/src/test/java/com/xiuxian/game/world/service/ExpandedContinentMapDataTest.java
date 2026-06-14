package com.xiuxian.game.world.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ExpandedContinentMapDataTest {

    private static final Path RELEASE_BASELINE = Path.of("src/main/resources/db/migration/V1__release_baseline.sql");
    private static final Path MAP_DROP_TUNING = Path.of("src/main/resources/db/migration/V113__align_map_drop_archetypes.sql");
    private static final Pattern NODE_ROW = Pattern.compile(
            "\\((\\d+), '([^']+)', (\\d+), (?:NULL|\\d+), '([^']+)', '([^']+)', '([^']*)', '([^']+)', '([^']+)', (\\d+), (\\d+),"
    );
    private static final Pattern ROUTE_ROW = Pattern.compile(
            "\\((\\d+), (\\d+), (\\d+), '([^']+)', (\\d+), (\\d+), '([^']+)',"
    );

    @Test
    void expandedMapAddsFiveDistinctContinentsWithAtLeastTenNodesEach() throws IOException {
        List<NodeSeed> nodes = nodeSeeds();

        assertThat(nodes).hasSize(53);
        assertThat(nodes).filteredOn(node -> node.continent().equals("沧澜海洲")).hasSize(10);
        assertThat(nodes).filteredOn(node -> node.continent().equals("北溟雪原")).hasSize(11);
        assertThat(nodes).filteredOn(node -> node.continent().equals("雷火云陆")).hasSize(10);
        assertThat(nodes).filteredOn(node -> node.continent().equals("星陨海")).hasSize(12);
        assertThat(nodes).filteredOn(node -> node.continent().equals("幽冥边境")).hasSize(10);
    }

    @Test
    void expandedMapKeepsRealmRiskAndAuraProgressionReadable() throws IOException {
        List<NodeSeed> nodes = nodeSeeds();

        assertThat(nodes).filteredOn(node -> node.continent().equals("沧澜海洲"))
                .allSatisfy(node -> {
                    assertThat(node.dangerLevel()).isBetween(3, 7);
                    assertThat(node.spiritDensity()).isBetween(62, 88);
                });
        assertThat(nodes).filteredOn(node -> node.continent().equals("北溟雪原"))
                .allSatisfy(node -> {
                    assertThat(node.dangerLevel()).isBetween(5, 9);
                    assertThat(node.spiritDensity()).isBetween(72, 108);
                });
        assertThat(nodes).filteredOn(node -> node.continent().equals("雷火云陆"))
                .allSatisfy(node -> {
                    assertThat(node.dangerLevel()).isBetween(7, 10);
                    assertThat(node.spiritDensity()).isBetween(84, 112);
                });
        assertThat(nodes).filteredOn(node -> node.continent().equals("星陨海"))
                .allSatisfy(node -> {
                    assertThat(node.dangerLevel()).isBetween(8, 12);
                    assertThat(node.spiritDensity()).isBetween(104, 140);
                });
        assertThat(nodes).filteredOn(node -> node.continent().equals("幽冥边境"))
                .allSatisfy(node -> {
                    assertThat(node.dangerLevel()).isBetween(10, 14);
                    assertThat(node.spiritDensity()).isBetween(118, 158);
                });
    }

    @Test
    void expandedMapHasBidirectionalCrossContinentGateRoutes() throws IOException {
        List<RouteSeed> routes = routeSeeds();

        assertRoute(routes, 15007, 16001, "QI_REFINING", 80, 15);
        assertRoute(routes, 16001, 15007, "QI_REFINING", 80, 15);
        assertRoute(routes, 15009, 16101, "FOUNDATION", 95, 18);
        assertRoute(routes, 16101, 15009, "FOUNDATION", 95, 18);
        assertRoute(routes, 15009, 16201, "FOUNDATION", 90, 20);
        assertRoute(routes, 16201, 15009, "FOUNDATION", 90, 20);
        assertRoute(routes, 15010, 16301, "GOLDEN_CORE", 110, 32);
        assertRoute(routes, 16301, 15010, "GOLDEN_CORE", 110, 32);
        assertRoute(routes, 16312, 16401, "NASCHANT_SOUL", 140, 68);
        assertRoute(routes, 16401, 16312, "NASCHANT_SOUL", 140, 68);
    }

    @Test
    void stormlightGateCoreUsesDedicatedHighTierThunderGuardian() throws IOException {
        String sql = Files.readString(Path.of("src/main/resources/db/migration/V94__align_secret_realm_entry_and_boss_difficulty.sql"));

        assertThat(sql).contains("3027, 'STORMLIGHT_GATE_WARDEN'");
        assertThat(sql).contains("'GOLDEN_CORE', 7");
        assertThat(sql).contains("'STORMLIGHT_GATE_NODE'");
        assertThat(sql).contains("'WORLD_NODE_CORE'");
        assertThat(sql).contains("JOIN npc_template npc ON npc.code = 'STORMLIGHT_GATE_WARDEN'");
        assertThat(sql).contains("INSERT INTO npc_skill");
        assertThat(sql).contains("'CORE_PATTERN_GUARD'");
        assertThat(sql).contains("'GOLDEN_CORE_PRESSURE'");
        assertThat(sql).contains("'THUNDER_STRIKE'");
        assertThat(sql).contains("INSERT INTO drop_rule");
        assertThat(sql).contains("'NPC'");
        assertThat(sql).contains("'BATTLE'");
        assertThat(sql).contains("INSERT INTO drop_rule_item");
        assertThat(sql).doesNotContain("'STORMLIGHT_GATE_NODE', 'WORLD_NODE_CORE', 3016");
    }

    @Test
    void mapDropTuningKeepsArchetypeDropsConcrete() throws IOException {
        String sql = Files.readString(MAP_DROP_TUNING);

        List<DropFixSeed> fixes = dropFixSeeds(sql);

        assertThat(fixes).filteredOn(fix -> fix.archetypeCode().equals("SET_COLLECT"))
                .extracting(DropFixSeed::nodeCode)
                .containsExactlyInAnyOrder(
                        "DROWNED_BELL_REEF_NODE",
                        "TIDE_KING_SHRINE_NODE",
                        "SILVER_SAND_BELT_NODE",
                        "FALLEN_MAST_RUINS_NODE",
                        "BROKEN_STAR_GATE_NODE",
                        "YELLOW_SPRING_GATE_NODE"
                );
        assertThat(fixes).filteredOn(fix -> fix.archetypeCode().equals("SET_COLLECT"))
                .allSatisfy(fix -> {
                    assertThat(fix.priority()).isEqualTo(1);
                    assertThat(fix.itemCode()).isNotIn("SPIRIT_HERB", "BLACK_IRON_ORE", "WATER_SPIRIT_SHELL");
                });

        assertThat(fixes).filteredOn(fix -> fix.archetypeCode().equals("JACKPOT"))
                .extracting(DropFixSeed::nodeCode)
                .contains(
                        "MIST_FOREST_NODE",
                        "FROST_MOSS_VALLEY_NODE",
                        "EARTHFIRE_FORGE_NODE",
                        "THUNDER_TRIAL_ALTAR_NODE",
                        "KING_OF_GHOSTS_TERRACE_NODE"
                );
        assertThat(fixes).filteredOn(fix -> fix.archetypeCode().equals("JACKPOT"))
                .allSatisfy(fix -> {
                    assertThat(fix.priority()).isGreaterThanOrEqualTo(2);
                    assertThat(fix.weight()).isBetween(1, 30);
                });
    }

    private static void assertRoute(List<RouteSeed> routes, long fromNodeId, long toNodeId, String minRealm, int seconds, int cost) {
        assertThat(routes).filteredOn(route -> route.fromNodeId() == fromNodeId && route.toNodeId() == toNodeId)
                .singleElement()
                .satisfies(route -> {
                    assertThat(route.minRealm()).isEqualTo(minRealm);
                    assertThat(route.travelSeconds()).isEqualTo(seconds);
                    assertThat(route.spiritStoneCost()).isEqualTo(cost);
                });
    }

    private static List<NodeSeed> nodeSeeds() throws IOException {
        String sql = Files.readString(RELEASE_BASELINE);
        Matcher matcher = NODE_ROW.matcher(sql);
        Map<Long, NodeSeed> rows = new LinkedHashMap<>();
        while (matcher.find()) {
            long id = Long.parseLong(matcher.group(1));
            if (id < 16001 || id > 16410) {
                continue;
            }
            rows.put(id, new NodeSeed(
                    id,
                    matcher.group(2),
                    Long.parseLong(matcher.group(3)),
                    matcher.group(4),
                    matcher.group(5),
                    matcher.group(7),
                    matcher.group(8),
                    Integer.parseInt(matcher.group(9)),
                    Integer.parseInt(matcher.group(10))
            ));
        }
        return new ArrayList<>(rows.values());
    }

    private static List<RouteSeed> routeSeeds() throws IOException {
        String sql = Files.readString(RELEASE_BASELINE);
        Matcher matcher = ROUTE_ROW.matcher(sql);
        Map<Long, RouteSeed> rows = new LinkedHashMap<>();
        while (matcher.find()) {
            long id = Long.parseLong(matcher.group(1));
            if (id < 16101 || id > 16212) {
                continue;
            }
            rows.put(id, new RouteSeed(
                    id,
                    Long.parseLong(matcher.group(2)),
                    Long.parseLong(matcher.group(3)),
                    matcher.group(4),
                    Integer.parseInt(matcher.group(5)),
                    Integer.parseInt(matcher.group(6)),
                    matcher.group(7)
            ));
        }
        return new ArrayList<>(rows.values());
    }

    private static List<DropFixSeed> dropFixSeeds(String sql) {
        Pattern pattern = Pattern.compile(
                "SELECT '([^']+)', '([^']+)', '([^']+)', (\\d+), (\\d+), (\\d+), (\\d+)"
        );
        Matcher matcher = pattern.matcher(sql);
        List<DropFixSeed> rows = new ArrayList<>();
        while (matcher.find()) {
            rows.add(new DropFixSeed(
                    matcher.group(1),
                    matcher.group(2),
                    matcher.group(3),
                    Integer.parseInt(matcher.group(4)),
                    Integer.parseInt(matcher.group(5)),
                    Integer.parseInt(matcher.group(6)),
                    Integer.parseInt(matcher.group(7))
            ));
        }
        return rows.stream().distinct().toList();
    }

    private record NodeSeed(
            long id,
            String code,
            long regionId,
            String name,
            String nodeType,
            String continent,
            String zone,
            int dangerLevel,
            int spiritDensity
    ) {
    }

    private record RouteSeed(
            long id,
            long fromNodeId,
            long toNodeId,
            String routeType,
            int travelSeconds,
            int spiritStoneCost,
            String minRealm
    ) {
    }

    private record DropFixSeed(
            String archetypeCode,
            String nodeCode,
            String itemCode,
            int weight,
            int priority,
            int quantityMin,
            int quantityMax
    ) {
    }
}
