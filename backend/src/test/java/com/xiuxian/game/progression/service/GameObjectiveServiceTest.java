package com.xiuxian.game.progression.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.achievement.entity.PlayerAchievement;
import com.xiuxian.game.achievement.mapper.PlayerAchievementMapper;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.entity.PlayerEventChain;
import com.xiuxian.game.exploration.entity.PlayerSecretRun;
import com.xiuxian.game.exploration.mapper.PlayerEventChainMapper;
import com.xiuxian.game.exploration.mapper.PlayerSecretRunMapper;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.service.ItemCatalogSourceService;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.longtask.entity.PlayerLongTask;
import com.xiuxian.game.longtask.mapper.PlayerLongTaskMapper;
import com.xiuxian.game.market.entity.MarketBuyOrder;
import com.xiuxian.game.market.mapper.MarketBuyOrderMapper;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.player.dto.SkillResponse;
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
import com.xiuxian.game.world.entity.MapNode;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.mapper.MapNodeMapper;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class GameObjectiveServiceTest {

    private static final long PLAYER_ID = 1L;

    private PlayerService playerService;
    private GoalService goalService;
    private PlayerIntelService playerIntelService;
    private PlayerEventChainMapper playerEventChainMapper;
    private PlayerSecretRunMapper playerSecretRunMapper;
    private PlayerPositionMapper playerPositionMapper;
    private MapNodeMapper mapNodeMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private MarketListingMapper marketListingMapper;
    private MarketBuyOrderMapper marketBuyOrderMapper;
    private BattleRecordMapper battleRecordMapper;
    private PlayerLongTaskMapper playerLongTaskMapper;
    private PlayerAchievementMapper playerAchievementMapper;
    private CultivationPathService cultivationPathService;
    private ProfessionService professionService;
    private GameObjectiveService service;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        goalService = mock(GoalService.class);
        playerIntelService = mock(PlayerIntelService.class);
        playerEventChainMapper = mock(PlayerEventChainMapper.class);
        playerSecretRunMapper = mock(PlayerSecretRunMapper.class);
        playerPositionMapper = mock(PlayerPositionMapper.class);
        mapNodeMapper = mock(MapNodeMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        marketListingMapper = mock(MarketListingMapper.class);
        marketBuyOrderMapper = mock(MarketBuyOrderMapper.class);
        battleRecordMapper = mock(BattleRecordMapper.class);
        playerLongTaskMapper = mock(PlayerLongTaskMapper.class);
        playerAchievementMapper = mock(PlayerAchievementMapper.class);
        cultivationPathService = mock(CultivationPathService.class);
        professionService = mock(ProfessionService.class);
        service = new GameObjectiveService(playerService, goalService, playerIntelService, playerEventChainMapper, playerSecretRunMapper, playerPositionMapper, mapNodeMapper, itemTemplateMapper, marketListingMapper, marketBuyOrderMapper, battleRecordMapper, playerLongTaskMapper, playerAchievementMapper, cultivationPathService, professionService, mock(ItemCatalogSourceService.class));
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
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of());
    }

    @Test
    void listMergesGoalWorldEventChainAndIntelObjectives() {
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(100L)).thenReturn(node());
        when(playerEventChainMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(chain()));
        when(playerSecretRunMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(secretRun());
        when(playerIntelService.recent(PLAYER_ID, 3)).thenReturn(List.of(intel()));
        when(itemTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(material()));
        when(marketListingMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(marketBuyOrderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(buyOrder()));
        when(itemTemplateMapper.selectById(6003L)).thenReturn(material());
        when(itemTemplateMapper.selectBatchIds(any())).thenReturn(List.of(material()));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(battleLoss());
        when(professionService.overview(PLAYER_ID)).thenReturn(professionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).extracting(GameObjectiveResponse::sourceType)
                .contains("GOAL", "WORLD_TILE", "EVENT_CHAIN", "SECRET_REALM", "BATTLE", "MARKET_DEMAND", "PROFESSION_RECIPE", "MARKET_BUY_ORDER");
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("SECRET_REALM");
            assertThat(objective.title()).isEqualTo("继续秘境：灵矿心窟");
            assertThat(objective.routeTarget()).isEqualTo("/world?intent=SECRET_REALM");
        });
        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.title()).isEqualTo("发现敌踪：山林妖兽");
            assertThat(objective.routeTarget()).isEqualTo("/world?intent=ENCOUNTER");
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

    @Test
    void listDoesNotOverflowMarketBuyOrderTotalText() {
        MarketBuyOrder order = buyOrder();
        order.setQuantity(Integer.MAX_VALUE);
        order.setUnitPrice(Long.MAX_VALUE);
        when(marketBuyOrderMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(order));
        when(itemTemplateMapper.selectBatchIds(any())).thenReturn(List.of(material()));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MARKET_BUY_ORDER");
            assertThat(objective.description()).contains("总价超过可显示上限");
            assertThat(objective.description()).doesNotContain("-" + Long.MAX_VALUE);
        });
    }

    @Test
    void listAddsGoldenCoreStageObjectiveWhenNoSecretRealmIsRunning() {
        Player player = goldenCorePlayer();
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(playerPositionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(mapNodeMapper.selectById(100L)).thenReturn(node());
        when(playerSecretRunMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("REALM_STAGE");
            assertThat(objective.title()).isEqualTo("开启金丹照影台");
            assertThat(objective.description()).contains("丹光碎片", "丹压丸");
            assertThat(objective.routeTarget()).isEqualTo("/world");
        });
    }

    @Test
    void listUsesCoreLightDaisNameAndSkipsStageObjectiveWhenSecretRealmIsRunning() {
        Player player = goldenCorePlayer();
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player);
        when(playerService.nextBreakthroughExp(player)).thenReturn(1_000L);
        when(playerSecretRunMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(coreLightRun());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("SECRET_REALM");
            assertThat(objective.title()).isEqualTo("继续秘境：金丹照影台");
            assertThat(objective.routeTarget()).isEqualTo("/world?intent=SECRET_REALM");
        });
        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("REALM_STAGE");
    }

    @Test
    void listHighlightsCoreLightFragmentMarketDemandAsGoldenCoreMaterial() {
        when(itemTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(coreLightFragment()));
        when(marketListingMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MARKET_DEMAND");
            assertThat(objective.sourceName()).isEqualTo("丹光碎片");
            assertThat(objective.description()).contains("丹压丸", "金丹照影台");
            assertThat(objective.reason()).isEqualTo("来自金丹材料缺口");
            assertThat(objective.routeTarget()).isEqualTo("/world?intent=SECRET_REALM");
        });
    }

    @Test
    void listHighlightsBrineInkMarketDemandAsGoldenCorePatternMaterial() {
        when(itemTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(brineSpiritInk()));
        when(marketListingMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MARKET_DEMAND");
            assertThat(objective.sourceName()).isEqualTo("潮灵墨");
            assertThat(objective.description()).contains("丹纹护符", "丹纹复描");
            assertThat(objective.reason()).isEqualTo("来自金丹材料缺口");
            assertThat(objective.routeTarget()).isEqualTo("/world");
            assertThat(objective.priority()).isEqualTo(78);
        });
    }

    @Test
    void listPrioritizesCraftableGoldenCoreArtifactRecipe() {
        when(professionService.overview(PLAYER_ID)).thenReturn(goldenCoreCraftableProfessionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_CRAFT");
            assertThat(objective.sourceId()).isEqualTo("CORE_LIGHT_SWORD_RECIPE");
            assertThat(objective.title()).isEqualTo("锻造装备：锻造丹光小剑");
            assertThat(objective.description()).contains("锻造 丹光小剑 x1");
            assertThat(objective.priority()).isEqualTo(86);
            assertThat(objective.routeTarget()).isEqualTo("/professions");
        });
    }

    @Test
    void listPrioritizesCraftableCorePatternTalismanRecipe() {
        when(professionService.overview(PLAYER_ID)).thenReturn(corePatternCraftableProfessionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_CRAFT");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_TALISMAN_RECIPE");
            assertThat(objective.title()).isEqualTo("绘制符箓：绘制丹纹护符");
            assertThat(objective.description()).contains("绘制 丹纹护符 x1");
            assertThat(objective.priority()).isEqualTo(87);
            assertThat(objective.routeTarget()).isEqualTo("/professions");
        });
    }

    @Test
    void listPrioritizesCraftableCorePatternSettledCharmRecipe() {
        when(professionService.overview(PLAYER_ID)).thenReturn(corePatternSettledCraftableProfessionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_CRAFT");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_SETTLED_CHARM_RECIPE");
            assertThat(objective.title()).isEqualTo("绘制符箓：重调丹纹定佩");
            assertThat(objective.description()).contains("绘制 丹纹定佩 x1");
            assertThat(objective.priority()).isEqualTo(88);
            assertThat(objective.routeTarget()).isEqualTo("/professions");
        });
    }

    @Test
    void listRoutesCoreLightFragmentRecipeGapToSecretRealm() {
        when(professionService.overview(PLAYER_ID)).thenReturn(goldenCoreMissingMaterialProfessionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_MATERIAL");
            assertThat(objective.sourceId()).isEqualTo("CORE_LIGHT_SWORD_RECIPE");
            assertThat(objective.title()).isEqualTo("补齐材料：丹光碎片");
            assertThat(objective.description()).contains("丹光碎片 x2");
            assertThat(objective.routeTarget()).isEqualTo("/world?intent=SECRET_REALM");
        });
    }

    @Test
    void listRoutesBrineInkRecipeGapToSectTaskSource() {
        when(professionService.overview(PLAYER_ID)).thenReturn(corePatternMissingInkProfessionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_MATERIAL");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_TALISMAN_RECIPE");
            assertThat(objective.title()).isEqualTo("补齐材料：潮灵墨");
            assertThat(objective.description()).contains("潮灵墨 x2");
            assertThat(objective.routeTarget()).isEqualTo("/sect");
        });
    }

    @Test
    void listRoutesCorePatternTalismanRecipeGapToProfessionSource() {
        when(professionService.overview(PLAYER_ID)).thenReturn(corePatternSettledMissingTalismanProfessionOverview());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("PROFESSION_MATERIAL");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_SETTLED_CHARM_RECIPE");
            assertThat(objective.title()).isEqualTo("补齐材料：丹纹护符");
            assertThat(objective.description()).contains("丹纹护符 x1");
            assertThat(objective.routeTarget()).isEqualTo("/professions");
        });
    }

    @Test
    void listAddsCorePatternGuardSkillObjectiveWhenLearnable() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(false)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("LEARN_SKILL");
            assertThat(objective.sourceType()).isEqualTo("SKILL");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_GUARD");
            assertThat(objective.title()).isEqualTo("参悟功法：丹纹护身");
            assertThat(objective.description()).contains("丹纹护符", "丹纹复描");
            assertThat(objective.riskText()).isEqualTo("消耗：760 修为 / 190 灵石");
            assertThat(objective.routeTarget()).isEqualTo("/skills");
            assertThat(objective.priority()).isEqualTo(88);
        });
    }

    @Test
    void listAddsCorePatternReflowSkillObjectiveWhenGuardAlreadyLearned() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true), corePatternReflowSkill(false)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("LEARN_SKILL");
            assertThat(objective.sourceType()).isEqualTo("SKILL");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_REFLOW");
            assertThat(objective.title()).isEqualTo("参悟功法：丹纹回息");
            assertThat(objective.description()).contains("定佩巡纹", "探索风险");
            assertThat(objective.riskText()).isEqualTo("消耗：820 修为 / 205 灵石");
            assertThat(objective.routeTarget()).isEqualTo("/skills");
            assertThat(objective.priority()).isEqualTo(86);
        });
    }

    @Test
    void listSkipsCorePatternGuardSkillObjectiveWhenAlreadyLearned() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .filteredOn(objective -> "SKILL".equals(objective.sourceType()))
                .isEmpty();
    }

    @Test
    void listAddsMineSwordBlankTemperingObjectiveAfterFragmentAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                null
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_BLANK_TEMPERING");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_BLANK_TEMPERING_150M");
            assertThat(objective.title()).isEqualTo("安排剑坯温养");
            assertThat(objective.description()).contains("矿槽引锋", "遗迹剑片", "丹光小剑");
            assertThat(objective.riskText()).isEqualTo("需要炼器台 3 级");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(84);
        });
    }

    @Test
    void listSkipsMineSwordBlankTemperingObjectiveAfterTemperingAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_BLANK_TEMPERING");
    }

    @Test
    void listShowsWaitingMineSwordBlankTemperingObjectiveWhenRunning() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                null
        );
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordBlankTemperingTask("RUNNING", LocalDateTime.now().plusMinutes(30)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_BLANK_TEMPERING");
            assertThat(objective.title()).isEqualTo("等待剑坯温养");
            assertThat(objective.description()).contains("正在炼器台", "矿槽锋意");
            assertThat(objective.riskText()).isEqualTo("派遣进行中");
            assertThat(objective.priority()).isEqualTo(81);
        });
    }

    @Test
    void listShowsClaimMineSwordBlankTemperingObjectiveWhenFinished() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                null
        );
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordBlankTemperingTask("RUNNING", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_BLANK_TEMPERING");
            assertThat(objective.title()).isEqualTo("领取剑坯温养");
            assertThat(objective.description()).contains("已经完成", "今日目标", "剑坯温炉");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(89);
        });
    }

    @Test
    void listSkipsMineSwordBlankTemperingObjectiveAfterClaimedLongTask() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                null
        );
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordBlankTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_BLANK_TEMPERING");
    }

    @Test
    void listAddsMineSwordBlankEdgeObjectiveAfterTemperingAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                null
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_BLANK_EDGE");
            assertThat(objective.objectiveTypeName()).isEqualTo("副业目标");
            assertThat(objective.sourceType()).isEqualTo("PROFESSION_RECIPE");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_BLANK_EDGE_RECIPE");
            assertThat(objective.title()).isEqualTo("锻造矿槽温锋剑");
            assertThat(objective.description()).contains("遗迹剑片", "黑铁矿", "铁脉心", "丹光小剑");
            assertThat(objective.riskText()).isEqualTo("需要炼器 3 级");
            assertThat(objective.routeTarget()).isEqualTo("/professions");
            assertThat(objective.priority()).isEqualTo(83);
        });
    }

    @Test
    void listAddsMineSwordBlankEdgeEquipObjectiveAfterCraftAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                null
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_BLANK_EDGE_EQUIP");
            assertThat(objective.objectiveTypeName()).isEqualTo("装备目标");
            assertThat(objective.sourceType()).isEqualTo("ITEM");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_BLANK_EDGE");
            assertThat(objective.title()).isEqualTo("装备矿槽温锋剑");
            assertThat(objective.description()).contains("温锋执剑", "筑基中段");
            assertThat(objective.riskText()).isEqualTo("需要背包中持有该装备");
            assertThat(objective.routeTarget()).isEqualTo("/inventory");
            assertThat(objective.priority()).isEqualTo(82);
        });
    }

    @Test
    void listAddsMineSwordBlankEdgeUpgradeObjectiveAfterEquipAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                null
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_BLANK_EDGE_UPGRADE");
            assertThat(objective.objectiveTypeName()).isEqualTo("装备目标");
            assertThat(objective.sourceType()).isEqualTo("ITEM");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_BLANK_EDGE");
            assertThat(objective.title()).isEqualTo("初淬矿槽温锋剑");
            assertThat(objective.description()).contains("温锋初淬", "筑基过渡剑");
            assertThat(objective.riskText()).isEqualTo("需要狼妖牙和灵石");
            assertThat(objective.routeTarget()).isEqualTo("/inventory");
            assertThat(objective.priority()).isEqualTo(81);
        });
    }

    @Test
    void listSkipsMineSwordBlankEdgeObjectiveAfterUpgradeAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_BLANK_EDGE", "MINE_SWORD_BLANK_EDGE_EQUIP", "MINE_SWORD_BLANK_EDGE_UPGRADE");
    }

    @Test
    void listAddsMineSwordTrialShadeObjectiveAfterEdgeUpgradeAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_TRIAL_SHADE");
            assertThat(objective.objectiveTypeName()).isEqualTo("战斗目标");
            assertThat(objective.sourceType()).isEqualTo("NPC");
            assertThat(objective.sourceId()).isEqualTo("3015");
            assertThat(objective.title()).isEqualTo("挑战矿槽试剑影");
            assertThat(objective.description()).contains("矿槽温锋剑", "筑基过渡剑");
            assertThat(objective.reason()).isEqualTo("来自温锋初淬后续");
            assertThat(objective.routeTarget()).isEqualTo("/world?intent=ENCOUNTER");
            assertThat(objective.priority()).isEqualTo(80);
        });
    }

    @Test
    void listSkipsMineSwordTrialShadeObjectiveAfterVictory() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_TRIAL_SHADE");
    }

    @Test
    void listAddsMineSwordTrialReforgeObjectiveAfterTrialShadeVictory() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_TRIAL_REFORGE");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_TRIAL_REFORGE_120M");
            assertThat(objective.title()).isEqualTo("安排试剑回炉");
            assertThat(objective.description()).contains("矿槽试剑影", "黑铁矿", "遗迹剑片");
            assertThat(objective.reason()).isEqualTo("来自矿槽试剑后续");
            assertThat(objective.riskText()).isEqualTo("需要炼器台 3 级");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(79);
        });
    }

    @Test
    void listShowsMineSwordTrialReforgeObjectiveAsWaitingWhenRunning() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("RUNNING", LocalDateTime.now().plusMinutes(30)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_TRIAL_REFORGE");
            assertThat(objective.title()).isEqualTo("等待试剑回炉");
            assertThat(objective.description()).contains("正在炼器台", "矿槽残影");
            assertThat(objective.riskText()).isEqualTo("派遣进行中");
            assertThat(objective.priority()).isEqualTo(78);
        });
    }

    @Test
    void listShowsMineSwordTrialReforgeObjectiveAsClaimableWhenFinished() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("RUNNING", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_TRIAL_REFORGE");
            assertThat(objective.title()).isEqualTo("领取试剑回炉");
            assertThat(objective.description()).contains("已经完成", "试剑回炉成就");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(86);
        });
    }

    @Test
    void listSkipsMineSwordTrialReforgeObjectiveAfterClaimed() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_TRIAL_REFORGE");
    }

    @Test
    void listAddsMineSwordTrialSectReviewObjectiveAfterReforgeAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                null
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("SECT_MINE_SWORD_TRIAL_REVIEW");
            assertThat(objective.objectiveTypeName()).isEqualTo("宗门目标");
            assertThat(objective.sourceType()).isEqualTo("SECT_TASK");
            assertThat(objective.sourceId()).isEqualTo("SECT_MINE_SWORD_TRIAL_REVIEW");
            assertThat(objective.title()).isEqualTo("回宗复核矿槽试剑");
            assertThat(objective.description()).contains("试剑回炉", "宗门复核", "黑铁矿");
            assertThat(objective.riskText()).isEqualTo("贡献 58");
            assertThat(objective.routeTarget()).isEqualTo("/sect");
            assertThat(objective.priority()).isEqualTo(78);
        });
    }

    @Test
    void listSkipsMineSwordTrialSectReviewObjectiveAfterReviewAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("SECT_MINE_SWORD_TRIAL_REVIEW");
    }

    @Test
    void listAddsMineSwordTrialDossierObjectiveAfterSectReviewAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, null);

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_TRIAL_DOSSIER");
            assertThat(objective.objectiveTypeName()).isEqualTo("事件链");
            assertThat(objective.sourceType()).isEqualTo("EVENT_CHAIN");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_TRIAL_DOSSIER");
            assertThat(objective.title()).isEqualTo("整理矿槽试剑卷宗");
            assertThat(objective.description()).contains("宗门复核", "青云坊", "筑基材料");
            assertThat(objective.routeTarget()).isEqualTo("/explore?chainCode=MINE_SWORD_TRIAL_DOSSIER&sourceType=CULTIVATION_PATH&sourceName=%E8%AF%95%E5%89%91%E5%BD%92%E5%AE%97%E5%90%8E%E7%BB%AD");
            assertThat(objective.priority()).isEqualTo(82);
        });
    }

    @Test
    void listSkipsMineSwordTrialDossierObjectiveAfterDossierChainCompletes() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_TRIAL_DOSSIER");
    }

    @Test
    void listAddsMineSwordDossierSectCopyObjectiveAfterDossierChainCompletes() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                null
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("SECT_MINE_SWORD_DOSSIER_COPY");
            assertThat(objective.objectiveTypeName()).isEqualTo("宗门目标");
            assertThat(objective.sourceType()).isEqualTo("SECT_TASK");
            assertThat(objective.sourceId()).isEqualTo("SECT_MINE_SWORD_DOSSIER_COPY");
            assertThat(objective.title()).isEqualTo("宗门抄录试剑卷宗");
            assertThat(objective.description()).contains("矿槽试剑卷宗", "黑铁矿账", "遗迹剑片");
            assertThat(objective.riskText()).isEqualTo("贡献 60");
            assertThat(objective.routeTarget()).isEqualTo("/sect");
            assertThat(objective.priority()).isEqualTo(80);
        });
    }

    @Test
    void listSkipsMineSwordDossierSectCopyObjectiveAfterCopyAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("SECT_MINE_SWORD_DOSSIER_COPY");
    }

    @Test
    void listAddsMineSwordDossierProofingObjectiveAfterDossierCopyAchievement() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)), null);
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_DOSSIER_PROOFING");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_DOSSIER_PROOFING_180M");
            assertThat(objective.title()).isEqualTo("安排试剑卷宗校样");
            assertThat(objective.description()).contains("宗门抄录", "黑铁矿账", "遗迹剑片");
            assertThat(objective.riskText()).isEqualTo("需要炼器台 4 级");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(79);
        });
    }

    @Test
    void listShowsMineSwordDossierProofingObjectiveAsClaimableWhenFinished() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(
                        mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                        mineSwordDossierProofingTask("RUNNING", LocalDateTime.now().minusMinutes(1))
                );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_DOSSIER_PROOFING");
            assertThat(objective.title()).isEqualTo("领取试剑卷宗校样");
            assertThat(objective.description()).contains("已经完成", "卷宗校样成就");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(87);
        });
    }

    @Test
    void listSkipsMineSwordDossierProofingObjectiveAfterClaimed() {
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenReturn(
                completedAchievement("MINE_SWORD_BLANK_FRAGMENT_PRIED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_TEMPERED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_CRAFTED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_EQUIPPED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_BLANK_EDGE_UPGRADED"),
                completedAchievement("MINE_SWORD_TRIAL_REFORGED"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_TRIAL_REVIEW_DONE"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED"),
                completedAchievement("SECT_MINE_SWORD_DOSSIER_COPIED")
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class)))
                .thenReturn(
                        mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                        mineSwordDossierProofingTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
                );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_DOSSIER_PROOFING");
    }

    @Test
    void listAddsMineSwordDossierSigilObjectiveAfterProofingAchievement() {
        mockCompletedAchievements(
                "MINE_SWORD_BLANK_FRAGMENT_PRIED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_EDGE_CRAFTED",
                "MINE_SWORD_BLANK_EDGE_EQUIPPED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_TRIAL_REFORGED",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "MINE_SWORD_DOSSIER_PROOFED"
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierProofingTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
        );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_DOSSIER_SIGIL");
            assertThat(objective.objectiveTypeName()).isEqualTo("副业目标");
            assertThat(objective.sourceType()).isEqualTo("PROFESSION_RECIPE");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_DOSSIER_SIGIL_RECIPE");
            assertThat(objective.title()).isEqualTo("锻造试剑校样剑印");
            assertThat(objective.description()).contains("卷宗校样", "黑铁矿账", "咸灵墨", "护符循环");
            assertThat(objective.riskText()).isEqualTo("需要炼器 4 级");
            assertThat(objective.routeTarget()).isEqualTo("/professions");
            assertThat(objective.priority()).isEqualTo(78);
        });
    }

    @Test
    void listSkipsMineSwordDossierSigilObjectiveAfterCraftAchievement() {
        mockCompletedAchievements(
                "MINE_SWORD_BLANK_FRAGMENT_PRIED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_EDGE_CRAFTED",
                "MINE_SWORD_BLANK_EDGE_EQUIPPED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_TRIAL_REFORGED",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "MINE_SWORD_DOSSIER_PROOFED",
                "MINE_SWORD_DOSSIER_SIGIL_CRAFTED"
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierProofingTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
        );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_DOSSIER_SIGIL_EQUIP");
            assertThat(objective.objectiveTypeName()).isEqualTo("装备目标");
            assertThat(objective.sourceType()).isEqualTo("ITEM");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_DOSSIER_SIGIL");
            assertThat(objective.title()).isEqualTo("佩戴试剑校样剑印");
            assertThat(objective.description()).contains("佩印稳卷", "护符");
            assertThat(objective.riskText()).isEqualTo("需要背包中持有该装备");
            assertThat(objective.routeTarget()).isEqualTo("/inventory");
            assertThat(objective.priority()).isEqualTo(77);
        });
        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_DOSSIER_SIGIL");
    }

    @Test
    void listSkipsMineSwordDossierSigilEquipObjectiveAfterEquipAchievement() {
        mockCompletedAchievements(
                "MINE_SWORD_BLANK_FRAGMENT_PRIED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_EDGE_CRAFTED",
                "MINE_SWORD_BLANK_EDGE_EQUIPPED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_TRIAL_REFORGED",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "MINE_SWORD_DOSSIER_PROOFED",
                "MINE_SWORD_DOSSIER_SIGIL_CRAFTED",
                "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED"
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierProofingTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
        );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_DOSSIER_SIGIL", "MINE_SWORD_DOSSIER_SIGIL_EQUIP");
    }

    @Test
    void listAddsMineSwordDossierSigilReviewObjectiveAfterEquipAchievement() {
        mockCompletedAchievements(
                "MINE_SWORD_BLANK_FRAGMENT_PRIED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_EDGE_CRAFTED",
                "MINE_SWORD_BLANK_EDGE_EQUIPPED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_TRIAL_REFORGED",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "MINE_SWORD_DOSSIER_PROOFED",
                "MINE_SWORD_DOSSIER_SIGIL_CRAFTED",
                "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED"
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierProofingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                null
        );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_DOSSIER_SIGIL_REVIEW");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M");
            assertThat(objective.title()).isEqualTo("安排试剑剑印复校");
            assertThat(objective.description()).contains("佩戴试剑校样剑印", "咸灵墨", "筑基材料循环");
            assertThat(objective.riskText()).isEqualTo("需要炼器台 4 级");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(76);
        });
    }

    @Test
    void listShowsMineSwordDossierSigilReviewObjectiveAsClaimableWhenFinished() {
        mockCompletedAchievements(
                "MINE_SWORD_BLANK_FRAGMENT_PRIED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_EDGE_CRAFTED",
                "MINE_SWORD_BLANK_EDGE_EQUIPPED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_TRIAL_REFORGED",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "MINE_SWORD_DOSSIER_PROOFED",
                "MINE_SWORD_DOSSIER_SIGIL_CRAFTED",
                "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED"
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierProofingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierSigilReviewTask("RUNNING", LocalDateTime.now().minusMinutes(1))
        );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("MINE_SWORD_DOSSIER_SIGIL_REVIEW");
            assertThat(objective.title()).isEqualTo("领取试剑剑印复校");
            assertThat(objective.description()).contains("已经完成", "剑印复校成就");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(84);
        });
    }

    @Test
    void listSkipsMineSwordDossierSigilReviewObjectiveAfterClaimed() {
        mockCompletedAchievements(
                "MINE_SWORD_BLANK_FRAGMENT_PRIED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_TEMPERED",
                "MINE_SWORD_BLANK_EDGE_CRAFTED",
                "MINE_SWORD_BLANK_EDGE_EQUIPPED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_BLANK_EDGE_UPGRADED",
                "MINE_SWORD_TRIAL_REFORGED",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_TRIAL_REVIEW_DONE",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "SECT_MINE_SWORD_DOSSIER_COPIED",
                "MINE_SWORD_DOSSIER_PROOFED",
                "MINE_SWORD_DOSSIER_SIGIL_CRAFTED",
                "MINE_SWORD_DOSSIER_SIGIL_EQUIPPED"
        );
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, mineSwordTrialShadeWin(), mineSwordTrialShadeWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                mineSwordTrialReforgeTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierProofingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                mineSwordDossierSigilReviewTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
        );
        mockEventChains(mineSwordTrialDossierChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("MINE_SWORD_DOSSIER_SIGIL_REVIEW");
    }

    @Test
    void listAddsCorePatternWardenBattleObjectiveAfterGuardIsLearned() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_WARDEN");
            assertThat(objective.objectiveTypeName()).isEqualTo("战斗目标");
            assertThat(objective.sourceType()).isEqualTo("NPC");
            assertThat(objective.sourceId()).isEqualTo("3014");
            assertThat(objective.title()).isEqualTo("挑战丹纹守影");
            assertThat(objective.description()).contains("丹纹护身", "金丹构筑");
            assertThat(objective.reason()).isEqualTo("来自丹纹护身后续");
            assertThat(objective.routeTarget()).isEqualTo("/world?intent=ENCOUNTER");
            assertThat(objective.priority()).isEqualTo(86);
        });
    }

    @Test
    void listSkipsCorePatternWardenBattleObjectiveBeforeGuardIsLearned() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(false)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_WARDEN");
    }

    @Test
    void listSkipsCorePatternWardenBattleObjectiveAfterVictory() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_WARDEN");
    }

    @Test
    void listAddsCorePatternWardingLongTaskObjectiveAfterWardenVictory() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_WARDING");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_WARDING_240M");
            assertThat(objective.title()).isEqualTo("安排守影定纹");
            assertThat(objective.description()).contains("丹纹守影", "金丹期日课材料");
            assertThat(objective.reason()).isEqualTo("来自破纹定影后续");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(85);
        });
    }

    @Test
    void listSkipsCorePatternWardingLongTaskObjectiveAfterClaimed() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_WARDING");
    }

    @Test
    void listShowsCorePatternWardingLongTaskAsWaitingWhenRunning() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternWardingTask("RUNNING", LocalDateTime.now().plusMinutes(30)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_WARDING");
            assertThat(objective.title()).isEqualTo("等待守影定纹");
            assertThat(objective.description()).contains("正在炼器台");
            assertThat(objective.riskText()).isEqualTo("派遣进行中");
            assertThat(objective.priority()).isEqualTo(82);
        });
    }

    @Test
    void listShowsCorePatternWardingLongTaskAsClaimableWhenFinished() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternWardingTask("RUNNING", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_WARDING");
            assertThat(objective.title()).isEqualTo("领取守影定纹");
            assertThat(objective.description()).contains("已经完成", "成就");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(90);
        });
    }

    @Test
    void listAddsCorePatternCorridorObjectiveAfterWardingClaimed() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CORRIDOR");
            assertThat(objective.objectiveTypeName()).isEqualTo("事件链");
            assertThat(objective.sourceType()).isEqualTo("EVENT_CHAIN");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_CORRIDOR");
            assertThat(objective.title()).isEqualTo("追踪丹纹回廊");
            assertThat(objective.description()).contains("守影定纹", "潮灵墨", "丹光碎片");
            assertThat(objective.reason()).isEqualTo("来自守影定纹后续");
            assertThat(objective.routeTarget())
                    .isEqualTo("/explore?chainCode=CORE_PATTERN_CORRIDOR&sourceType=CULTIVATION_PATH&sourceName=%E5%AE%88%E5%BD%B1%E5%AE%9A%E7%BA%B9%E5%90%8E%E7%BB%AD");
            assertThat(objective.priority()).isEqualTo(84);
        });
    }

    @Test
    void listSkipsCorePatternCorridorObjectiveWhenChainIsActive() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternCorridorChain("ACTIVE"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_CORRIDOR");
    }

    @Test
    void listSkipsCorePatternCorridorObjectiveWhenChainCompleted() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)));
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternCorridorChain("COMPLETED"));

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_CORRIDOR");
    }

    @Test
    void listAddsCorePatternCorridorTuningObjectiveAfterCorridorCompleted() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                null
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CORRIDOR_TUNING");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_CORRIDOR_TUNING_240M");
            assertThat(objective.title()).isEqualTo("安排回廊调纹");
            assertThat(objective.description()).contains("丹纹回廊", "潮灵墨", "丹光碎片");
            assertThat(objective.riskText()).isEqualTo("需要炼器台 5 级");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(83);
        });
    }

    @Test
    void listSkipsCorePatternCorridorTuningObjectiveAfterClaimed() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_CORRIDOR_TUNING");
    }

    @Test
    void listShowsWaitingCorePatternCorridorTuningObjectiveWhenRunning() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("RUNNING", LocalDateTime.now().plusMinutes(30))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CORRIDOR_TUNING");
            assertThat(objective.title()).isEqualTo("等待回廊调纹");
            assertThat(objective.riskText()).isEqualTo("派遣进行中");
            assertThat(objective.priority()).isEqualTo(81);
        });
    }

    @Test
    void listShowsClaimCorePatternCorridorTuningObjectiveWhenFinished() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("RUNNING", LocalDateTime.now().minusMinutes(1))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CORRIDOR_TUNING");
            assertThat(objective.title()).isEqualTo("领取回廊调纹");
            assertThat(objective.description()).contains("已经完成", "日常", "成就");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(89);
        });
    }

    @Test
    void listAddsCorePatternCharmTemperingObjectiveAfterCorridorTuningClaimed() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                null
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CHARM_TEMPERING");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M");
            assertThat(objective.title()).isEqualTo("安排定佩温养");
            assertThat(objective.description()).contains("丹纹定佩", "潮灵墨", "丹光碎片");
            assertThat(objective.riskText()).isEqualTo("需要炼器台 5 级");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(82);
        });
    }

    @Test
    void listSkipsCorePatternCharmTemperingObjectiveAfterClaimed() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_CHARM_TEMPERING");
    }

    @Test
    void listShowsWaitingCorePatternCharmTemperingObjectiveWhenRunning() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("RUNNING", LocalDateTime.now().plusMinutes(30))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CHARM_TEMPERING");
            assertThat(objective.title()).isEqualTo("等待定佩温养");
            assertThat(objective.riskText()).isEqualTo("派遣进行中");
            assertThat(objective.priority()).isEqualTo(80);
        });
    }

    @Test
    void listShowsClaimCorePatternCharmTemperingObjectiveWhenFinished() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("RUNNING", LocalDateTime.now().minusMinutes(1))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CHARM_TEMPERING");
            assertThat(objective.title()).isEqualTo("领取定佩温养");
            assertThat(objective.description()).contains("已经完成", "日常", "成就");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(88);
        });
    }

    @Test
    void listAddsCorePatternCharmPatrolObjectiveAfterCharmTemperingClaimed() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                null
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CHARM_PATROL");
            assertThat(objective.objectiveTypeName()).isEqualTo("长期派遣");
            assertThat(objective.sourceType()).isEqualTo("LONG_TASK");
            assertThat(objective.sourceId()).isEqualTo("CORE_PATTERN_SETTLED_CHARM_PATROL_360M");
            assertThat(objective.title()).isEqualTo("安排定佩巡纹");
            assertThat(objective.description()).contains("丹纹定佩", "潮灵墨", "丹光碎片");
            assertThat(objective.riskText()).isEqualTo("需要炼器台 5 级");
            assertThat(objective.routeTarget()).isEqualTo("/long-tasks");
            assertThat(objective.priority()).isEqualTo(81);
        });
    }

    @Test
    void listSkipsCorePatternCharmPatrolObjectiveAfterClaimed() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmPatrolTask("CLAIMED", LocalDateTime.now().minusMinutes(1))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives)
                .extracting(GameObjectiveResponse::objectiveType)
                .doesNotContain("CORE_PATTERN_CHARM_PATROL");
    }

    @Test
    void listShowsWaitingCorePatternCharmPatrolObjectiveWhenRunning() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmPatrolTask("RUNNING", LocalDateTime.now().plusMinutes(30))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CHARM_PATROL");
            assertThat(objective.title()).isEqualTo("等待定佩巡纹");
            assertThat(objective.riskText()).isEqualTo("派遣进行中");
            assertThat(objective.priority()).isEqualTo(79);
        });
    }

    @Test
    void listShowsClaimCorePatternCharmPatrolObjectiveWhenFinished() {
        when(playerService.skillCatalog(PLAYER_ID)).thenReturn(List.of(corePatternGuardSkill(true)));
        when(battleRecordMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null, corePatternWardenWin(), corePatternWardenWin());
        when(playerLongTaskMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternWardingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCorridorTuningTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmTemperingTask("CLAIMED", LocalDateTime.now().minusMinutes(1)),
                corePatternCharmPatrolTask("RUNNING", LocalDateTime.now().minusMinutes(1))
        );
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(
                null,
                corePatternCorridorChain("COMPLETED"),
                corePatternCorridorChain("COMPLETED")
        );

        List<GameObjectiveResponse> objectives = service.list(PLAYER_ID);

        assertThat(objectives).anySatisfy(objective -> {
            assertThat(objective.objectiveType()).isEqualTo("CORE_PATTERN_CHARM_PATROL");
            assertThat(objective.title()).isEqualTo("领取定佩巡纹");
            assertThat(objective.description()).contains("已经完成", "日常", "成就");
            assertThat(objective.riskText()).isEqualTo("奖励可领取");
            assertThat(objective.priority()).isEqualTo(87);
        });
    }

    private PlayerPosition position() {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setCurrentNodeId(100L);
        return position;
    }

    private MapNode node() {
        MapNode node = new MapNode();
        node.setId(100L);
        node.setName("灵草圃");
        node.setNodeType("HERB_FIELD");
        node.setDangerLevel(3);
        return node;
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

    private PlayerSecretRun secretRun() {
        PlayerSecretRun run = new PlayerSecretRun();
        run.setId(930301L);
        run.setPlayerId(PLAYER_ID);
        run.setRealmCode("MINE_HEART_REALM");
        run.setCurrentStep(1);
        run.setStatus("ACTIVE");
        run.setExpiresAt(LocalDateTime.now().plusHours(1));
        run.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        return run;
    }

    private PlayerSecretRun coreLightRun() {
        PlayerSecretRun run = new PlayerSecretRun();
        run.setId(930701L);
        run.setPlayerId(PLAYER_ID);
        run.setRealmCode("CORE_LIGHT_DAIS");
        run.setCurrentStep(2);
        run.setStatus("ACTIVE");
        run.setExpiresAt(LocalDateTime.now().plusHours(1));
        run.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        return run;
    }

    private Player goldenCorePlayer() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("金丹道友");
        player.setRealm("GOLDEN_CORE");
        player.setRealmLevel(1);
        player.setExp(100L);
        return player;
    }

    private PlayerAchievement completedAchievement(String code) {
        PlayerAchievement achievement = new PlayerAchievement();
        achievement.setId(7100L);
        achievement.setPlayerId(PLAYER_ID);
        achievement.setAchievementCode(code);
        achievement.setProgress(1);
        achievement.setCompleted(1);
        achievement.setCompletedAt(LocalDateTime.now().minusMinutes(5));
        return achievement;
    }

    private void mockCompletedAchievements(String... codes) {
        Set<String> completedCodes = new HashSet<>(List.of(codes));
        when(playerAchievementMapper.selectOne(any(QueryWrapper.class))).thenAnswer(invocation -> {
            QueryWrapper<PlayerAchievement> wrapper = invocation.getArgument(0);
            for (String code : completedCodes) {
                if (wrapperContains(wrapper, code)) {
                    return completedAchievement(code);
                }
            }
            return RETURNS_DEFAULTS.answer(invocation);
        });
    }

    private void mockEventChains(PlayerEventChain... chains) {
        int[] calls = {0};
        when(playerEventChainMapper.selectOne(any(LambdaQueryWrapper.class))).thenAnswer(invocation -> {
            calls[0]++;
            for (PlayerEventChain chain : chains) {
                if (chain == null) {
                    continue;
                }
                if ("ACTIVE".equals(chain.getStatus())) {
                    return chain;
                }
            }
            if (calls[0] == 1) {
                return RETURNS_DEFAULTS.answer(invocation);
            }
            for (PlayerEventChain chain : chains) {
                if (chain != null && "COMPLETED".equals(chain.getStatus())) {
                    return chain;
                }
            }
            return RETURNS_DEFAULTS.answer(invocation);
        });
    }

    private boolean wrapperContains(QueryWrapper<?> wrapper, String value) {
        return wrapper != null && wrapperContains((Object) wrapper, value);
    }

    private boolean wrapperContains(LambdaQueryWrapper<?> wrapper, String value) {
        return wrapper != null && wrapperContains((Object) wrapper, value);
    }

    private boolean wrapperContains(Object wrapper, String value) {
        if (value == null || wrapper == null) {
            return false;
        }
        if (wrapper instanceof QueryWrapper<?> queryWrapper) {
            if (queryWrapper.getParamNameValuePairs().values().stream().anyMatch(value::equals)) {
                return true;
            }
            try {
                return String.valueOf(queryWrapper.getExpression()).contains(value)
                        || String.valueOf(queryWrapper.getTargetSql()).contains(value);
            } catch (RuntimeException ignored) {
                return false;
            }
        }
        if (wrapper instanceof LambdaQueryWrapper<?> lambdaQueryWrapper) {
            return lambdaQueryWrapper.getParamNameValuePairs().values().stream().anyMatch(value::equals);
        }
        return String.valueOf(wrapper).contains(value);
    }

    private SkillResponse corePatternGuardSkill(boolean learned) {
        return new SkillResponse(
                1018L,
                "CORE_PATTERN_GUARD",
                "丹纹护身",
                "DEFENSE",
                "DEFENSE",
                "METAL",
                "GOLDEN_CORE",
                0,
                38,
                4,
                "以照影丹纹护住金丹回潮。",
                "{\"learnExp\":760,\"learnSpiritStone\":190}",
                "护盾 1 回合",
                "护盾 1 回合",
                learned ? 1 : 0,
                false,
                learned,
                760L,
                190L,
                "",
                "",
                List.of()
        );
    }

    private SkillResponse corePatternReflowSkill(boolean learned) {
        return new SkillResponse(
                1019L,
                "CORE_PATTERN_REFLOW",
                "丹纹回息",
                "PASSIVE",
                "TUNA",
                "METAL",
                "GOLDEN_CORE",
                0,
                0,
                0,
                "以定佩巡纹后的回压痕路反照金丹气机。",
                "{\"learnExp\":820,\"learnSpiritStone\":205}",
                "灵力 +12 / 防御 +2 / 探索风险 -2%",
                "灵力 +12 / 防御 +2 / 探索风险 -2%",
                learned ? 1 : 0,
                false,
                learned,
                820L,
                205L,
                "",
                "",
                List.of()
        );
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
                "/world?intent=ENCOUNTER",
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
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate coreLightFragment() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6028L);
        item.setCode("CORE_LIGHT_FRAGMENT");
        item.setName("丹光碎片");
        item.setItemType("MATERIAL");
        item.setRarity("RARE");
        item.setRealmRequired("GOLDEN_CORE");
        item.setEnabled(1);
        return item;
    }

    private ItemTemplate brineSpiritInk() {
        ItemTemplate item = new ItemTemplate();
        item.setId(6023L);
        item.setCode("BRINE_SPIRIT_INK");
        item.setName("潮灵墨");
        item.setItemType("MATERIAL");
        item.setRarity("RARE");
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
                        List.of(new RecipeMaterialResponse("SPIRIT_HERB", "凝露草", "MATERIAL", "COMMON", 2, 2, true, List.of())),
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
                        List.of(new RecipeMaterialResponse("SPIRIT_HERB", "凝露草", "MATERIAL", "COMMON", 3, 1, false, List.of())),
                        List.of(new RecipeOutputResponse("LOW_QI_PILL", "凝气丹", "PILL", "UNCOMMON", 1, "补充灵力并提供少量修为")),
                        List.of("战斗补给", "突破准备"),
                        100
                )
        ));
    }

    private ProfessionOverviewResponse goldenCoreCraftableProfessionOverview() {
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
                        List.of(new RecipeMaterialResponse("SPIRIT_HERB", "凝露草", "MATERIAL", "COMMON", 2, 2, true, List.of())),
                        List.of(new RecipeOutputResponse("LOW_HEAL_PILL", "小还丹", "PILL", "COMMON", 1, "恢复少量气血")),
                        List.of("探索补给", "战斗恢复"),
                        100
                ),
                new RecipeResponse(
                        "CORE_LIGHT_SWORD_RECIPE",
                        "ARTIFACT",
                        "炼器",
                        "锻造丹光小剑",
                        5,
                        true,
                        true,
                        "",
                        List.of(
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 2, 2, true, List.of()),
                                new RecipeMaterialResponse("RUIN_SWORD_FRAGMENT", "遗迹剑片", "MATERIAL", "RARE", 1, 1, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_LIGHT_SWORD", "丹光小剑", "EQUIPMENT", "EPIC", 1, "金丹初期武器")),
                        List.of("金丹初期", "遗迹剑意", "丹光炼器"),
                        100
                )
        ));
    }

    private ProfessionOverviewResponse goldenCoreMissingMaterialProfessionOverview() {
        return new ProfessionOverviewResponse(List.of(), List.of(
                new RecipeResponse(
                        "CORE_LIGHT_SWORD_RECIPE",
                        "ARTIFACT",
                        "炼器",
                        "锻造丹光小剑",
                        5,
                        true,
                        false,
                        "材料不足",
                        List.of(
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 2, 0, false, List.of()),
                                new RecipeMaterialResponse("RUIN_SWORD_FRAGMENT", "遗迹剑片", "MATERIAL", "RARE", 1, 1, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_LIGHT_SWORD", "丹光小剑", "EQUIPMENT", "EPIC", 1, "金丹初期武器")),
                        List.of("金丹初期", "遗迹剑意", "丹光炼器"),
                        100
                )
        ));
    }

    private ProfessionOverviewResponse corePatternCraftableProfessionOverview() {
        return new ProfessionOverviewResponse(List.of(), List.of(
                new RecipeResponse(
                        "CORE_LIGHT_SWORD_RECIPE",
                        "ARTIFACT",
                        "炼器",
                        "锻造丹光小剑",
                        5,
                        true,
                        true,
                        "",
                        List.of(
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 2, 2, true, List.of()),
                                new RecipeMaterialResponse("RUIN_SWORD_FRAGMENT", "遗迹剑片", "MATERIAL", "RARE", 1, 1, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_LIGHT_SWORD", "丹光小剑", "EQUIPMENT", "EPIC", 1, "金丹初期武器")),
                        List.of("金丹初期", "遗迹剑意", "丹光炼器"),
                        100
                ),
                new RecipeResponse(
                        "CORE_PATTERN_TALISMAN_RECIPE",
                        "TALISMAN",
                        "符箓",
                        "绘制丹纹护符",
                        5,
                        true,
                        true,
                        "",
                        List.of(
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 1, 1, true, List.of()),
                                new RecipeMaterialResponse("BRINE_SPIRIT_INK", "潮灵墨", "MATERIAL", "RARE", 2, 2, true, List.of()),
                                new RecipeMaterialResponse("ASH_RESONANCE_BELL", "灰炉应铃", "EQUIPMENT", "EPIC", 1, 1, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_PATTERN_TALISMAN", "丹纹护符", "EQUIPMENT", "EPIC", 1, "金丹初期护符")),
                        List.of("金丹丹纹", "符箓", "照影护身"),
                        100
                )
        ));
    }

    private ProfessionOverviewResponse corePatternSettledCraftableProfessionOverview() {
        return new ProfessionOverviewResponse(List.of(), List.of(
                new RecipeResponse(
                        "CORE_PATTERN_TALISMAN_RECIPE",
                        "TALISMAN",
                        "符箓",
                        "绘制丹纹护符",
                        5,
                        true,
                        true,
                        "",
                        List.of(
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 1, 1, true, List.of()),
                                new RecipeMaterialResponse("BRINE_SPIRIT_INK", "潮灵墨", "MATERIAL", "RARE", 2, 2, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_PATTERN_TALISMAN", "丹纹护符", "EQUIPMENT", "EPIC", 1, "金丹初期护符")),
                        List.of("金丹丹纹", "符箓", "照影护身"),
                        100
                ),
                new RecipeResponse(
                        "CORE_PATTERN_SETTLED_CHARM_RECIPE",
                        "TALISMAN",
                        "符箓",
                        "重调丹纹定佩",
                        5,
                        true,
                        true,
                        "",
                        List.of(
                                new RecipeMaterialResponse("CORE_PATTERN_TALISMAN", "丹纹护符", "EQUIPMENT", "EPIC", 1, 1, true, List.of()),
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 2, 2, true, List.of()),
                                new RecipeMaterialResponse("BRINE_SPIRIT_INK", "潮灵墨", "MATERIAL", "RARE", 2, 2, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_PATTERN_SETTLED_CHARM", "丹纹定佩", "EQUIPMENT", "EPIC", 1, "金丹初期护符")),
                        List.of("金丹初期", "丹纹回廊", "制符护身"),
                        100
                )
        ));
    }

    private ProfessionOverviewResponse corePatternMissingInkProfessionOverview() {
        return new ProfessionOverviewResponse(List.of(), List.of(
                new RecipeResponse(
                        "CORE_PATTERN_TALISMAN_RECIPE",
                        "TALISMAN",
                        "符箓",
                        "绘制丹纹护符",
                        5,
                        true,
                        false,
                        "材料不足",
                        List.of(
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 1, 1, true, List.of()),
                                new RecipeMaterialResponse("BRINE_SPIRIT_INK", "潮灵墨", "MATERIAL", "RARE", 2, 0, false, List.of()),
                                new RecipeMaterialResponse("ASH_RESONANCE_BELL", "灰炉应铃", "EQUIPMENT", "EPIC", 1, 1, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_PATTERN_TALISMAN", "丹纹护符", "EQUIPMENT", "EPIC", 1, "金丹初期护符")),
                        List.of("金丹丹纹", "符箓", "照影护身"),
                        100
                )
        ));
    }

    private ProfessionOverviewResponse corePatternSettledMissingTalismanProfessionOverview() {
        return new ProfessionOverviewResponse(List.of(), List.of(
                new RecipeResponse(
                        "CORE_PATTERN_SETTLED_CHARM_RECIPE",
                        "TALISMAN",
                        "符箓",
                        "重调丹纹定佩",
                        5,
                        true,
                        false,
                        "材料不足",
                        List.of(
                                new RecipeMaterialResponse("CORE_PATTERN_TALISMAN", "丹纹护符", "EQUIPMENT", "EPIC", 1, 0, false, List.of()),
                                new RecipeMaterialResponse("CORE_LIGHT_FRAGMENT", "丹光碎片", "MATERIAL", "RARE", 2, 2, true, List.of()),
                                new RecipeMaterialResponse("BRINE_SPIRIT_INK", "潮灵墨", "MATERIAL", "RARE", 2, 2, true, List.of())
                        ),
                        List.of(new RecipeOutputResponse("CORE_PATTERN_SETTLED_CHARM", "丹纹定佩", "EQUIPMENT", "EPIC", 1, "金丹初期护符")),
                        List.of("金丹初期", "丹纹回廊", "制符护身"),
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

    private com.xiuxian.game.battle.model.BattleRecord corePatternWardenWin() {
        com.xiuxian.game.battle.model.BattleRecord record = new com.xiuxian.game.battle.model.BattleRecord();
        record.setId(7002L);
        record.setAttackerId(PLAYER_ID);
        record.setDefenderNpcTemplateId(3014L);
        record.setWinnerId(PLAYER_ID);
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }

    private com.xiuxian.game.battle.model.BattleRecord mineSwordTrialShadeWin() {
        com.xiuxian.game.battle.model.BattleRecord record = new com.xiuxian.game.battle.model.BattleRecord();
        record.setId(7003L);
        record.setAttackerId(PLAYER_ID);
        record.setDefenderNpcTemplateId(3015L);
        record.setWinnerId(PLAYER_ID);
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }

    private PlayerLongTask corePatternWardingTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(9001L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("CORE_PATTERN_WARDING_240M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerLongTask mineSwordBlankTemperingTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(8999L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("MINE_SWORD_BLANK_TEMPERING_150M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerLongTask mineSwordTrialReforgeTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(9000L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("MINE_SWORD_TRIAL_REFORGE_120M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerLongTask mineSwordDossierProofingTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(9006L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("MINE_SWORD_DOSSIER_PROOFING_180M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerLongTask mineSwordDossierSigilReviewTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(9007L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("MINE_SWORD_DOSSIER_SIGIL_REVIEW_210M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerLongTask corePatternCorridorTuningTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(9002L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("CORE_PATTERN_CORRIDOR_TUNING_240M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerLongTask corePatternCharmTemperingTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(9003L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("CORE_PATTERN_SETTLED_CHARM_TEMPERING_300M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerLongTask corePatternCharmPatrolTask(String status, LocalDateTime finishAt) {
        PlayerLongTask task = new PlayerLongTask();
        task.setId(9004L);
        task.setPlayerId(PLAYER_ID);
        task.setTemplateCode("CORE_PATTERN_SETTLED_CHARM_PATROL_360M");
        task.setStatus(status);
        task.setStartedAt(LocalDateTime.now().minusHours(1));
        task.setFinishAt(finishAt);
        if ("CLAIMED".equals(status)) {
            task.setClaimedAt(LocalDateTime.now());
        }
        return task;
    }

    private PlayerEventChain corePatternCorridorChain(String status) {
        PlayerEventChain chain = new PlayerEventChain();
        chain.setId(8008L);
        chain.setPlayerId(PLAYER_ID);
        chain.setChainCode("CORE_PATTERN_CORRIDOR");
        chain.setCurrentStep(1);
        chain.setStatus(status);
        chain.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        chain.setExpiresAt(LocalDateTime.now().plusHours(1));
        return chain;
    }

    private PlayerEventChain mineSwordTrialDossierChain(String status) {
        PlayerEventChain chain = new PlayerEventChain();
        chain.setId(8010L);
        chain.setPlayerId(PLAYER_ID);
        chain.setChainCode("MINE_SWORD_TRIAL_DOSSIER");
        chain.setCurrentStep(2);
        chain.setStatus(status);
        chain.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        chain.setExpiresAt(LocalDateTime.now().plusHours(1));
        return chain;
    }
}
