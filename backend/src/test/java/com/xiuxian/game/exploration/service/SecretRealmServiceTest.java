package com.xiuxian.game.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.exploration.dto.SecretRealmResponse;
import com.xiuxian.game.exploration.entity.PlayerSecretRun;
import com.xiuxian.game.exploration.entity.SecretRealmTemplate;
import com.xiuxian.game.exploration.mapper.PlayerSecretRunMapper;
import com.xiuxian.game.exploration.mapper.SecretRealmTemplateMapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.inventory.service.RewardService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.world.entity.PlayerPosition;
import com.xiuxian.game.world.entity.WorldTile;
import com.xiuxian.game.world.mapper.PlayerPositionMapper;
import com.xiuxian.game.world.mapper.WorldTileMapper;
import com.xiuxian.game.world.service.WorldService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class SecretRealmServiceTest {
    private static final long PLAYER_ID = 1L;
    private static final long TILE_ID = 9001L;
    private static final long RUN_ID = 930101L;

    private SecretRealmTemplateMapper templateMapper;
    private PlayerSecretRunMapper runMapper;
    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private RewardService rewardService;
    private GoalService goalService;
    private WorldService worldService;
    private SecretRealmService service;

    @BeforeEach
    void setUp() {
        templateMapper = mock(SecretRealmTemplateMapper.class);
        runMapper = mock(PlayerSecretRunMapper.class);
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        PlayerPositionMapper positionMapper = mock(PlayerPositionMapper.class);
        WorldTileMapper worldTileMapper = mock(WorldTileMapper.class);
        rewardService = mock(RewardService.class);
        goalService = mock(GoalService.class);
        worldService = mock(WorldService.class);
        service = new SecretRealmService(
                templateMapper,
                runMapper,
                playerService,
                playerMapper,
                positionMapper,
                worldTileMapper,
                rewardService,
                goalService,
                worldService,
                new ObjectMapper()
        );
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
        when(positionMapper.selectById(PLAYER_ID)).thenReturn(position());
        when(worldTileMapper.selectById(TILE_ID)).thenReturn(tile());
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template()));
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template());
        when(runMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(runMapper.insert(any(PlayerSecretRun.class))).thenReturn(1);
        when(runMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 12L)).thenReturn(1);
        when(rewardService.grant(any(), any(), any(), any())).thenReturn(new RewardSummary(35, 0, List.of("灵草 x1"), List.of("获得修为 35")));
    }

    @Test
    void startMatchesCurrentTileAndSpendsEntryCost() {
        SecretRealmResponse response = service.start(PLAYER_ID, null);

        assertThat(response.realmCode()).isEqualTo("HERB_GARDEN_REALM");
        assertThat(response.tileId()).isEqualTo(TILE_ID);
        assertThat(response.entranceText()).contains("灵草圃");
        assertThat(response.canContinue()).isTrue();
        assertThat(response.messages()).contains("消耗灵石 12");
        verify(playerMapper).spendSpiritStone(PLAYER_ID, 12L);
        verify(runMapper).insert(any(PlayerSecretRun.class));
    }

    @Test
    void advanceFinishesRunWhenFinalStepReached() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(2, "ACTIVE"));

        SecretRealmResponse response = service.advance(PLAYER_ID);

        assertThat(response.status()).isEqualTo("READY_TO_CLAIM");
        assertThat(response.currentStep()).isEqualTo(3);
        assertThat(response.canClaim()).isTrue();
        assertThat(response.messages()).contains("秘境已贯通，可结算首通与最终奖励");
        verify(goalService).recordAction(eq(PLAYER_ID), eq("EXPLORE"), eq(1), any());
    }

    @Test
    void claimGrantsFirstClearAndWritesChronicle() {
        when(runMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(activeRun(3, "READY_TO_CLAIM"));

        SecretRealmResponse response = service.claim(PLAYER_ID);

        assertThat(response.status()).isEqualTo("CLAIMED");
        assertThat(response.canClaim()).isFalse();
        assertThat(response.messages()).contains("秘境结算完成：灵圃小境");
        verify(rewardService).grant(eq(PLAYER_ID), eq(template().getFirstClearRewardJson()), eq("SECRET_REALM_FIRST_CLEAR"), eq("HERB_GARDEN_REALM"));
        verify(worldService).recordChronicle(eq(PLAYER_ID), eq("SECRET_REALM_CLEAR"), eq("通关灵圃小境"), any(), any());
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        player.setCultivationStatus("IDLE");
        return player;
    }

    private PlayerPosition position() {
        PlayerPosition position = new PlayerPosition();
        position.setPlayerId(PLAYER_ID);
        position.setTileId(TILE_ID);
        return position;
    }

    private WorldTile tile() {
        WorldTile tile = new WorldTile();
        tile.setId(TILE_ID);
        tile.setTerrainType("forest");
        tile.setSpecialLocationType("HERB_FIELD");
        return tile;
    }

    private SecretRealmTemplate template() {
        SecretRealmTemplate template = new SecretRealmTemplate();
        template.setId(9301L);
        template.setCode("HERB_GARDEN_REALM");
        template.setName("灵圃小境");
        template.setMinRealm("QI_REFINING");
        template.setEntranceTileRuleJson("{\"specialLocation\":\"HERB_FIELD\",\"terrain\":\"forest\"}");
        template.setEntryCostJson("{\"spiritStone\":12}");
        template.setStepCount(3);
        template.setDropTableJson("[{\"step\":1,\"type\":\"GATHER\",\"title\":\"辨草入径\",\"reward\":{\"exp\":35}},{\"step\":2,\"type\":\"EVENT\",\"title\":\"灵露分流\",\"reward\":{\"exp\":45}},{\"step\":3,\"type\":\"BOSS\",\"title\":\"药圃灵傀\",\"reward\":{\"exp\":80}}]");
        template.setFirstClearRewardJson("{\"exp\":120}");
        template.setEnabled(1);
        return template;
    }

    private PlayerSecretRun activeRun(int step, String status) {
        PlayerSecretRun run = new PlayerSecretRun();
        run.setId(RUN_ID);
        run.setPlayerId(PLAYER_ID);
        run.setRealmCode("HERB_GARDEN_REALM");
        run.setTileId(TILE_ID);
        run.setCurrentStep(step);
        run.setStatus(status);
        run.setRewardsJson("[]");
        run.setExpiresAt(LocalDateTime.now().plusHours(1));
        return run;
    }
}
