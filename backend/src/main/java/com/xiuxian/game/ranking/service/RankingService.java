package com.xiuxian.game.ranking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.world.mapper.PlayerNodeDiscoveryMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.dto.RankingEntryResponse;
import com.xiuxian.game.ranking.dto.RankingMetricRow;
import com.xiuxian.game.ranking.dto.RankingResponse;
import com.xiuxian.game.sect.mapper.SectMemberMapper;
import com.xiuxian.game.tower.entity.PlayerTowerProgress;
import com.xiuxian.game.tower.mapper.PlayerTowerProgressMapper;
import java.time.LocalDate;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RankingService {

    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final BattleRecordMapper battleRecordMapper;
    private final PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper;
    private final SectMemberMapper sectMemberMapper;
    private final PlayerTowerProgressMapper playerTowerProgressMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final GameConfigService gameConfigService;

    public RankingService(
            PlayerMapper playerMapper,
            PlayerService playerService,
            BattleRecordMapper battleRecordMapper,
            PlayerNodeDiscoveryMapper playerNodeDiscoveryMapper,
            SectMemberMapper sectMemberMapper,
            PlayerTowerProgressMapper playerTowerProgressMapper,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            GameConfigService gameConfigService
    ) {
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.battleRecordMapper = battleRecordMapper;
        this.playerNodeDiscoveryMapper = playerNodeDiscoveryMapper;
        this.sectMemberMapper = sectMemberMapper;
        this.playerTowerProgressMapper = playerTowerProgressMapper;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.gameConfigService = gameConfigService;
    }

    private int limit() {
        return gameConfigService.requiredPositiveInt("ranking.list_limit");
    }

    public RankingResponse ranking(String type) {
        RankingType rankingType = RankingType.from(type);
        String cacheKey = "ranking:" + rankingType.type();
        RankingResponse cached = readCache(cacheKey);
        if (cached != null) {
            return cached;
        }

        List<RankingEntryResponse> ranked = rankingType.metric()
                ? metricEntries(rankingType)
                : playerEntries(rankingType);
        RankingResponse response = new RankingResponse(rankingType.type(), rankingType.title(), ranked, LocalDateTime.now().toString());
        writeCache(cacheKey, response);
        return response;
    }

    public void evictAll() {
        for (RankingType rankingType : RankingType.values()) {
            evict(rankingType.type());
        }
    }

    public void evict(String type) {
        try {
            redisTemplate.delete("ranking:" + type);
        } catch (Exception ignored) {
            // Ranking cache is best-effort; failed eviction falls back to TTL.
        }
    }

    private List<RankingEntryResponse> playerEntries(RankingType rankingType) {
        List<Player> players = playerMapper.selectList(new LambdaQueryWrapper<Player>()
                .eq(Player::getDeleted, 0));
        List<RankingEntryResponse> entries = new ArrayList<>();
        for (Player player : players) {
            entries.add(toEntry(0, player, player.getUpdatedAt(), null, rankingType.metricLabel()));
        }
        List<RankingEntryResponse> sorted = entries.stream()
                .sorted(rankingType.comparator())
                .limit(limit())
                .toList();
        return rerank(sorted);
    }

    private List<RankingEntryResponse> metricEntries(RankingType rankingType) {
        List<RankingMetricRow> rows = switch (rankingType) {
            case BATTLE -> battleRecordMapper.topBattleWins(limit());
            case EXPLORE -> playerNodeDiscoveryMapper.topConquered(limit());
            case SECT -> sectMemberMapper.topContribution(limit());
            case TOWER -> towerRows();
            default -> List.of();
        };
        List<RankingEntryResponse> entries = new ArrayList<>();
        Set<Long> playerIds = rows.stream()
                .map(RankingMetricRow::playerId)
                .collect(Collectors.toSet());
        Map<Long, Player> playerById = playerIds.isEmpty()
                ? Map.of()
                : playerMapper.selectBatchIds(playerIds).stream()
                .collect(Collectors.toMap(Player::getId, Function.identity(), (left, right) -> left));
        for (RankingMetricRow row : rows) {
            if (row.metricValue() == null || row.metricValue() <= 0) {
                continue;
            }
            Player player = playerById.get(row.playerId());
            if (player != null && !Integer.valueOf(1).equals(player.getDeleted())) {
                entries.add(toEntry(0, player, row.updatedAt(), row.metricValue(), rankingType.metricLabel()));
            }
        }
        return rerank(entries);
    }

    private List<RankingMetricRow> towerRows() {
        if (playerTowerProgressMapper == null) {
            return List.of();
        }
        return playerTowerProgressMapper.topByWeek(currentWeekKey(), limit()).stream()
                .map(this::toTowerMetricRow)
                .toList();
    }

    private RankingMetricRow toTowerMetricRow(PlayerTowerProgress progress) {
        return new RankingMetricRow(
                progress.getPlayerId(),
                (long) Math.max(0, progress.getHighestFloor() == null ? 0 : progress.getHighestFloor()),
                progress.getUpdatedAt()
        );
    }

    private List<RankingEntryResponse> rerank(List<RankingEntryResponse> entries) {
        List<RankingEntryResponse> ranked = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            RankingEntryResponse entry = entries.get(i);
            ranked.add(new RankingEntryResponse(
                    i + 1,
                    entry.playerId(),
                    entry.nickname(),
                    entry.realm(),
                    entry.realmLevel(),
                    entry.exp(),
                    entry.spiritStone(),
                    entry.powerScore(),
                    entry.metricValue(),
                    entry.metricLabel(),
                    entry.updatedAt()
            ));
        }
        return ranked;
    }

    private RankingEntryResponse toEntry(Integer rank, Player player, LocalDateTime updatedAt, Long metricValue, String metricLabel) {
        EffectivePlayerStats stats = cachedEffectiveStats(player);
        return new RankingEntryResponse(
                rank,
                player.getId(),
                player.getNickname(),
                player.getRealm(),
                player.getRealmLevel(),
                player.getExp(),
                player.getSpiritStone(),
                stats.powerScore(),
                metricValue,
                metricLabel,
                updatedAt == null ? null : updatedAt.toString()
        );
    }

    private EffectivePlayerStats cachedEffectiveStats(Player player) {
        String cacheKey = "ranking:player-stats:" + player.getId();
        try {
            String raw = redisTemplate.opsForValue().get(cacheKey);
            if (raw != null && !raw.isBlank()) {
                return objectMapper.readValue(raw, EffectivePlayerStats.class);
            }
        } catch (Exception ignored) {
            // Stats cache is best-effort; fall through to recompute.
        }
        EffectivePlayerStats stats = playerService.effectiveStats(player);
        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(stats), Duration.ofSeconds(60));
        } catch (Exception ignored) {
            // Ranking can still be built without the per-player stats cache.
        }
        return stats;
    }

    private RankingResponse readCache(String cacheKey) {
        try {
            String raw = redisTemplate.opsForValue().get(cacheKey);
            if (raw == null || raw.isBlank()) {
                return null;
            }
            return objectMapper.readValue(raw, new TypeReference<RankingResponse>() {});
        } catch (Exception exception) {
            return null;
        }
    }

    private void writeCache(String cacheKey, RankingResponse response) {
        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(response), Duration.ofSeconds(60));
        } catch (Exception ignored) {
            // Ranking can be rebuilt from MySQL if Redis is temporarily unavailable.
        }
    }

    private enum RankingType {
        POWER("power", "战力榜", Comparator.comparing(RankingEntryResponse::powerScore).reversed()
                .thenComparing(Comparator.comparing(RankingEntryResponse::exp).reversed())),
        REALM("realm", "境界榜", Comparator
                .comparingInt((RankingEntryResponse entry) -> realmIndex(entry.realm())).reversed()
                .thenComparing(Comparator.comparing(RankingEntryResponse::realmLevel).reversed())
                .thenComparing(Comparator.comparing(RankingEntryResponse::exp).reversed())),
        WEALTH("wealth", "财富榜", Comparator.comparing(RankingEntryResponse::spiritStone).reversed()
                .thenComparing(Comparator.comparing(RankingEntryResponse::powerScore).reversed())),
        EXP("exp", "修为榜", false, "修为", Comparator.comparing(RankingEntryResponse::exp).reversed()
                .thenComparing(Comparator.comparing(RankingEntryResponse::powerScore).reversed())),
        BATTLE("battle", "战斗榜", true, "胜场", Comparator.comparing(RankingEntryResponse::metricValue).reversed()),
        EXPLORE("explore", "探幽榜", true, "征服地标", Comparator.comparing(RankingEntryResponse::metricValue).reversed()),
        SECT("sect", "宗门贡献榜", true, "贡献", Comparator.comparing(RankingEntryResponse::metricValue).reversed()),
        TOWER("tower", "试炼塔榜", true, "最高层", Comparator.comparing(RankingEntryResponse::metricValue).reversed());

        private final String type;
        private final String title;
        private final boolean metric;
        private final String metricLabel;
        private final Comparator<RankingEntryResponse> comparator;

        RankingType(String type, String title, Comparator<RankingEntryResponse> comparator) {
            this(type, title, false, title.replace("榜", ""), comparator);
        }

        RankingType(String type, String title, boolean metric, String metricLabel, Comparator<RankingEntryResponse> comparator) {
            this.type = type;
            this.title = title;
            this.metric = metric;
            this.metricLabel = metricLabel;
            this.comparator = comparator;
        }

        static RankingType from(String type) {
            String normalized = type == null ? "" : type.toLowerCase();
            for (RankingType rankingType : values()) {
                if (rankingType.type.equals(normalized)) {
                    return rankingType;
                }
            }
            throw new BusinessException("未知排行榜类型");
        }

        String type() {
            return type;
        }

        String title() {
            return title;
        }

        Comparator<RankingEntryResponse> comparator() {
            return comparator;
        }

        boolean metric() {
            return metric;
        }

        String metricLabel() {
            return metricLabel;
        }

        /**
         * 获取境界序号（用于排名比较）
         *
         * @deprecated 使用 {@link com.xiuxian.game.realm.service.RealmService#getRealmOrder(String)} 替代
         */
        @Deprecated
        private static int realmIndex(String realm) {
            // TODO: 重构为使用 RealmService，但当前内部类无法访问实例
            // 暂时保留硬编码逻辑
            return switch (realm == null ? "" : realm) {
                case "FOUNDATION" -> 1;
                case "GOLDEN_CORE" -> 2;
                case "NASCENT_SOUL" -> 3;
                case "NASCHANT_SOUL" -> 3;
                default -> 0;
            };
        }
    }

    private String currentWeekKey() {
        LocalDate today = LocalDate.now();
        WeekFields fields = WeekFields.ISO;
        return "%04d-W%02d".formatted(today.get(fields.weekBasedYear()), today.get(fields.weekOfWeekBasedYear()));
    }
}
