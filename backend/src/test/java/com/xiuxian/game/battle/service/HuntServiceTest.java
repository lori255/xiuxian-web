package com.xiuxian.game.battle.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.inventory.dto.RewardSummary;
import com.xiuxian.game.material.service.AuxiliaryMaterialRewardService;
import com.xiuxian.game.material.service.MaterialCapResult;
import com.xiuxian.game.material.service.MaterialCapService;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.npc.entity.NpcTemplate;
import com.xiuxian.game.npc.service.NpcService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillEffectMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.support.GameConfigStub;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@SuppressWarnings("unchecked")
class HuntServiceTest {

    private static final long PLAYER_ID = 1L;
    private static final long NPC_ID = 2001L;

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private PlayerSkillMapper playerSkillMapper;
    private SkillMapper skillMapper;
    private SkillEffectMapper skillEffectMapper;
    private NpcService npcService;
    private MaterialCapService materialCapService;
    private AuxiliaryMaterialRewardService auxiliaryMaterialRewardService;
    private StringRedisTemplate redisTemplate;
    private HuntService huntService;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        playerSkillMapper = mock(PlayerSkillMapper.class);
        skillMapper = mock(SkillMapper.class);
        skillEffectMapper = mock(SkillEffectMapper.class);
        npcService = mock(NpcService.class);
        materialCapService = mock(MaterialCapService.class);
        auxiliaryMaterialRewardService = mock(AuxiliaryMaterialRewardService.class);
        redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        GameConfigService gameConfigService = GameConfigStub.create();

        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(any())).thenReturn(null);
        when(valueOps.increment(any())).thenReturn(1L);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        when(playerService.effectiveStats(any(Player.class)))
                .thenReturn(new EffectivePlayerStats(100, 100, 80, 80, 100, 20, 1000));
        when(playerSkillMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(npcService.requireTemplate(NPC_ID)).thenReturn(npc());
        when(playerMapper.addRewardStats(eq(PLAYER_ID), any(Long.class), any(Long.class))).thenReturn(1);
        when(materialCapService.tryGrantAuxiliary(PLAYER_ID, 1))
                .thenReturn(new MaterialCapResult("2026-W24", 1, 0, 0L, List.of("获得灵纹辅料 x1")));
        when(auxiliaryMaterialRewardService.grantAuxiliaryMaterials(
                PLAYER_ID, "HUNT", "2026-W24:" + NPC_ID, "Hunt auxiliary", 1))
                .thenReturn(new RewardSummary(0L, 0L, List.of("金纹石 x1"), List.of("获得金纹石 x1")));

        huntService = new HuntService(
                playerService,
                playerMapper,
                playerSkillMapper,
                skillMapper,
                skillEffectMapper,
                npcService,
                gameConfigService,
                materialCapService,
                auxiliaryMaterialRewardService,
                redisTemplate,
                mock(com.xiuxian.game.pet.service.PetService.class),
                realmServiceStub()
        );
    }

    @Test
    void victoryGrantsActualAuxiliaryMaterialsAfterWeeklyCapAllows() {
        var result = huntService.hunt(PLAYER_ID, NPC_ID, null);

        assertThat(result.victory()).isTrue();
        assertThat(result.rewardMessages()).contains("获得灵纹辅料 x1", "获得金纹石 x1");
        verify(materialCapService).tryGrantAuxiliary(PLAYER_ID, 1);
        verify(auxiliaryMaterialRewardService)
                .grantAuxiliaryMaterials(PLAYER_ID, "HUNT", "2026-W24:" + NPC_ID, "Hunt auxiliary", 1);
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("青云");
        player.setRealm("GOLDEN_CORE");
        player.setRealmLevel(1);
        player.setSpiritRoot("METAL");
        player.setDeleted(0);
        return player;
    }

    private NpcTemplate npc() {
        NpcTemplate npc = new NpcTemplate();
        npc.setId(NPC_ID);
        npc.setCode("TEST_HUNT");
        npc.setName("试炼妖影");
        npc.setRealm("QI_REFINING");
        npc.setRealmLevel(1);
        npc.setMaxHp(10);
        npc.setMaxMp(10);
        npc.setAttack(1);
        npc.setDefense(0);
        return npc;
    }

    private com.xiuxian.game.realm.service.RealmService realmServiceStub() {
        com.xiuxian.game.realm.service.RealmService realm = mock(com.xiuxian.game.realm.service.RealmService.class);
        when(realm.axis()).thenReturn(com.xiuxian.game.realm.model.RealmAxis.legacyFourRealm());
        return realm;
    }
}
