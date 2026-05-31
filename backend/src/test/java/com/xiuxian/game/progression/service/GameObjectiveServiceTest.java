package com.xiuxian.game.progression.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.entity.PlayerEventChain;
import com.xiuxian.game.exploration.mapper.PlayerEventChainMapper;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.market.entity.MarketBuyOrder;
import com.xiuxian.game.market.mapper.MarketBuyOrderMapper;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.service.CultivationPathService;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.profession.dto.ProfessionOverviewResponse;
import com.xiuxian.game.profession.dto.RecipeMaterialResponse;
import com.xiuxian.game.profession.dto.RecipeOutputResponse;
import com.xiuxian.game.profession.dto.RecipeResponse;
import com.xiuxian.game.profession.service.ProfessionService;
import com.xiuxian.game.progression.dto.GameObjectiveResponse;
import com.xiuxian.game.progression.dto.RecommendationResponse;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class GameObjectiveServiceTest {

    private static final long PLAYER_ID = 1L;

    private PlayerService playerService;
    private GoalService goalService;
    private PlayerIntelService playerIntelService;
    private PlayerEventChainMapper playerEventChainMapper;
    private PlayerPositionMapper playerPositionMapper;
    private WorldTileMapper worldTileMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private MarketListingMapper marketListingMapper;
    private MarketBuyOrderMapper marketBuyOrderMapper;
    private BattleRecordMapper battleRecordMapper;
    private CultivationPathService cultivationPathService;
    private ProfessionService professionService;
    private GameObjectiveService service;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        goalService = mock(GoalService.class);
        playerIntelService = mock(PlayerIntelService.class);
        playerEventChainMapper = mock(PlayerEventChainMapper.class);
        playerPositionMapper = mock(PlayerPositionMapper.class);
        worldTileMapper = mock(WorldTileMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        marketListingMapper = mock(MarketListingMapper.class);
        marketBuyOrderMapper = mock(MarketBuyOrderMapper.class);
        battleRecordMapper = mock(BattleRecordMapper.class);
        cultivationPathService = mock(CultivationPathService.class);
        professionService = mock(ProfessionService.class);
        service = new GameObjectiveService(playerService, goalService, playerIntelService, playerEventChainMapper, playerPositionMapper, worldTileMapper, itemTemplateMapper, marketListingMapper, marketBuyOrderMapper, battleRecordMapper, cultivationPathService, professionService);
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("测试修士");
        player.setExp(10L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(100L);
        when(goalService.recommendations(PLAYER_ID)).thenReturn(new RecommendationResponse("EXPLORE", "前往当前地块", "查看脚下地块。", "/world"));
        when(itemTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(marketBuyOrderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(cultivationPathService.current(PLAYER_ID)).thenReturn(Optional.empty());
        when(professionService.overview(PLAYER_ID)).thenReturn(new ProfessionOverviewResponse(List.of(), List.of()));
    }

    @Test
    void listMergesGoalWorldEventChainAndIntelObjectives() {
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(worldTileMapper.selectById(100L)).thenReturn(tile());
        when(playerEventChainMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(chain()));
        when(playerIntelService.recent(PLAYER_ID, 3)).thenReturn(List.of(intel()));
        when(itemTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(material()));
        when(marketListingMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(marketBuyOrderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(buyOrder()));
        when(itemTemplateMapper.selectById(6003L)).thenReturn(material());
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(battleLoss());
        when(professionService.overview(PLAYER_ID)).thenReturn(professionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).extracting(GameObjectiveResponse::sourceType)
                .contains("GOAL", "WORLD_TILE", "EVENT_CHAIN", "BATTLE", "MARKET_DEMAND", "PROFESSION_RECIPE", "MARKET_BUY_ORDER");
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.title()).isEqualTo("发现敌踪：山林妖兽");
            assertThat(objective.routeTarget()).isEqualTo("/battle?npc=3001");
            assertThat(objective.reason()).isEqualTo("来自近期情报");
        });
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MARKET_DEMAND");
            assertThat(objective.title()).isEqualTo("补充坊市：凝露草");
            assertThat(objective.reason()).isEqualTo("来自坊市供给缺口");
            assertThat(objective.routeTarget()).isEqualTo("/world");
        });
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("BATTLE_HELP");
            assertThat(objective.routeTarget()).isEqualTo("/sect");
        });
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_CRAFT");
            assertThat(objective.title()).isEqualTo("炼制补给：炼制小还丹");
            assertThat(objective.reason()).isEqualTo("来自副业可制作配方");
            assertThat(objective.routeTarget()).isEqualTo("/professions");
        });
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_MATERIAL");
            assertThat(objective.title()).isEqualTo("补齐材料：凝露草");
            assertThat(objective.reason()).isEqualTo("来自副业配方缺口");
            assertThat(objective.routeTarget()).isEqualTo("/world");
        });
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MARKET_BUY_ORDER");
            assertThat(objective.title()).isEqualTo("响应求购：凝露草");
            assertThat(objective.reason()).isEqualTo("求购意图：炼丹缺药材");
            assertThat(objective.routeTarget()).isEqualTo("/market");
        });
    }

    private PlayerPosition position() {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setTileId(100L);
        return position;
    }

    private WorldTile tile() {
        WorldTile tile = new WorldTile();
        tile.setId(100L);
        tile.setTerrainType("forest");
        tile.setRiskLevel(3);
        tile.setSpecialLocationType("HERB_FIELD");
        return tile;
    }

    private PlayerEventChain chain() {
        PlayerEventChain chain = new PlayerEventChain();
        chain.setId(9001L);
        chain.setPlayerId(PLAYER_ID);
        chain.setCurrentStep(2);
        chain.setStatus("ACTIVE");
        chain.setExpiresAt(LocalDateTime.now().plusHours(1));
        return chain;
    }

    private PlayerIntelResponse intel() {
        return new PlayerIntelResponse(
                8001L,
                "ENCOUNTER",
                "敌踪情报",
                "WORLD_TILE",
                "世界地块",
                "100:SCOUT",
                "青木林",
                "发现敌踪：山林妖兽",
                "敌踪在青木林边缘出现",
                "/battle?npc=3001",
                "PRIVATE",
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now()
        );
    }

    private ItemTemplate material() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6003L);
        item.setCode("SPIRIT_HERB");
        item.setName("凝露草");
        item.setItemType("MATERIAL");
        item.setRarity("COMMON");
        item.setSourceText("灵田、迷雾林");
        item.setEnabled(1);
        return item;
    }

    private MarketBuyOrder buyOrder() {
        MarketBuyOrder order = new MarketBuyOrder();
        order.setId(6601L);
        order.setBuyerPlayerId(2L);
        order.setItemTemplateId(6003L);
        order.setQuantity(3);
        order.setUnitPrice(22L);
        order.setStatus("OPEN");
        order.setIntentText("炼丹缺药材");
        order.setCreatedAt(LocalDateTime.now());
        return order;
    }

    private ProfessionOverviewResponse professionOverview() {
        return new ProfessionOverviewResponse(List.of(), List.of(
                new RecipeResponse(
                        "LOW_HEAL_PILL_RECIPE",
                        "ALCHEMY",
                        "炼丹",
                        "炼制小还丹",
                        1,
                        true,
                        true,
                        "",
                        List.of(new RecipeMaterialResponse("SPIRIT_HERB", "凝露草", "MATERIAL", "COMMON", 2, 2, true, "灵田、迷雾林")),
                        List.of(new RecipeOutputResponse("LOW_HEAL_PILL", "小还丹", "PILL", "COMMON", 1, "恢复少量气血")),
                        List.of("探索补给", "战斗恢复"),
                        100
                ),
                new RecipeResponse(
                        "LOW_QI_PILL_RECIPE",
                        "ALCHEMY",
                        "炼丹",
                        "炼制凝气丹",
                        1,
                        true,
                        false,
                        "材料不足",
                        List.of(new RecipeMaterialResponse("SPIRIT_HERB", "凝露草", "MATERIAL", "COMMON", 3, 1, false, "灵田、迷雾林")),
                        List.of(new RecipeOutputResponse("LOW_QI_PILL", "凝气丹", "PILL", "UNCOMMON", 1, "补充灵力并提供少量修为")),
                        List.of("战斗补给", "突破准备"),
                        100
                )
        ));
    }

    private com.xiuxian.game.battle.model.BattleRecord battleLoss() {
        com.xiuxian.game.battle.model.BattleRecord record = new com.xiuxian.game.battle.model.BattleRecord();
        record.setId(7001L);
        record.setAttackerId(PLAYER_ID);
        record.setWinnerId(999L);
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }
}
