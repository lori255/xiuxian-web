package com.xiuxian.game.natal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.achievement.service.AchievementService;
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.natal.entity.NatalArtifactTemplate;
import com.xiuxian.game.natal.entity.NatalForgeStageRule;
import com.xiuxian.game.natal.entity.PlayerNatalArtifact;
import com.xiuxian.game.natal.mapper.NatalArtifactTemplateMapper;
import com.xiuxian.game.natal.mapper.NatalForgeLogMapper;
import com.xiuxian.game.natal.mapper.NatalForgeStageRuleMapper;
import com.xiuxian.game.natal.mapper.PlayerNatalArtifactMapper;
import com.xiuxian.game.natal.service.dto.NatalArtifactStatusResponse;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.mapper.PlayerSkillMapper;
import com.xiuxian.game.player.mapper.SkillMapper;
import com.xiuxian.game.player.service.EffectivePlayerStats;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.support.GameConfigStub;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@SuppressWarnings("unchecked")
class NatalArtifactServiceTest {

    private static final long PLAYER_ID = 1L;

    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private PlayerItemMapper playerItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private NatalArtifactTemplateMapper templateMapper;
    private PlayerNatalArtifactMapper playerArtifactMapper;
    private NatalForgeStageRuleMapper stageRuleMapper;
    private AchievementService achievementService;
    private NatalArtifactService service;
    private final AtomicReference<PlayerNatalArtifact> storedArtifact = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        templateMapper = mock(NatalArtifactTemplateMapper.class);
        playerArtifactMapper = mock(PlayerNatalArtifactMapper.class);
        stageRuleMapper = mock(NatalForgeStageRuleMapper.class);
        achievementService = mock(AchievementService.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(any(), any(), any())).thenReturn(true);
        when(valueOps.setIfAbsent(any(), any())).thenReturn(true);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player("GOLDEN_CORE", 1));
        when(playerService.effectiveStats(any(Player.class))).thenReturn(new EffectivePlayerStats(100, 100, 80, 100, 20, 10, 300));
        when(playerArtifactMapper.selectById(PLAYER_ID)).thenAnswer(invocation -> storedArtifact.get());
        when(playerArtifactMapper.insert(any(PlayerNatalArtifact.class))).thenAnswer(invocation -> {
            PlayerNatalArtifact artifact = invocation.getArgument(0);
            storedArtifact.set(artifact);
            return 1;
        });
        when(playerArtifactMapper.updateById(any(PlayerNatalArtifact.class))).thenAnswer(invocation -> {
            PlayerNatalArtifact artifact = invocation.getArgument(0);
            storedArtifact.set(artifact);
            return 1;
        });

        service = new NatalArtifactService(
                playerService,
                playerMapper,
                mock(PlayerSkillMapper.class),
                mock(SkillMapper.class),
                playerItemMapper,
                itemTemplateMapper,
                templateMapper,
                playerArtifactMapper,
                stageRuleMapper,
                mock(NatalForgeLogMapper.class),
                GameConfigStub.create(),
                new ObjectMapper(),
                redisTemplate,
                mock(RealtimeEventService.class),
                achievementService,
                mock(ChatService.class),
                natalRealmStub()
        );
    }

    private com.xiuxian.game.realm.service.RealmService natalRealmStub() {
        com.xiuxian.game.realm.service.RealmService realm = mock(com.xiuxian.game.realm.service.RealmService.class);
        // 与旧 stageCapFor switch 逐位一致（2/4/7/10），保证行为不变。
        when(realm.getNatalMaxStage(any(), org.mockito.ArgumentMatchers.anyInt())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return switch (code == null ? "" : code) {
                case "QI_REFINING" -> 2;
                case "FOUNDATION" -> 4;
                case "GOLDEN_CORE" -> 7;
                case "NASCHANT_SOUL", "NASCENT_SOUL" -> 10;
                default -> 10;
            };
        });
        return realm;
    }

    @Test
    void statusListsAwakenChoicesWithoutCultivationPath() {
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                artifact("NATAL_SWORD", "本命剑"),
                artifact("NATAL_FURNACE", "本命丹炉")
        ));
        item("NATAL_EMBRYO", 980001L);
        owned(980001L, 1);

        NatalArtifactStatusResponse status = service.status(PLAYER_ID);

        assertThat(status.canAwaken()).isTrue();
        assertThat(status.availableArtifacts())
                .extracting(option -> option.artifactCode())
                .containsExactly("NATAL_SWORD", "NATAL_FURNACE");
    }

    @Test
    void awakenBindsRequestedArtifactWithoutCultivationPath() {
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(artifact("NATAL_FURNACE", "本命丹炉"));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(artifact("NATAL_FURNACE", "本命丹炉")));
        item("NATAL_EMBRYO", 980001L);
        owned(980001L, 1);

        service.awaken(PLAYER_ID, "NATAL_FURNACE");

        assertThat(storedArtifact.get()).isNotNull();
        assertThat(storedArtifact.get().getArtifactCode()).isEqualTo("NATAL_FURNACE");
        verify(playerItemMapper).decrementQuantity(1001L, PLAYER_ID, 1);
    }

    @Test
    void forgeStageCapComesFromPlayerRealm() {
        PlayerNatalArtifact artifact = new PlayerNatalArtifact();
        artifact.setPlayerId(PLAYER_ID);
        artifact.setArtifactCode("NATAL_SWORD");
        artifact.setStage(7);
        artifact.setFailStreak(0);
        artifact.setDormant(0);
        artifact.setForgedAt(LocalDateTime.now());
        storedArtifact.set(artifact);
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(artifact("NATAL_SWORD", "本命剑"));
        when(stageRuleMapper.selectById(8)).thenReturn(stageRule(8));

        assertThatThrownBy(() -> service.forge(PLAYER_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("境界不足");
    }

    @Test
    void forgeToMaxStageGrantsConfiguredGrandMasterTitleOnlyForFirstClaim() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player("NASCENT_SOUL", 1));
        PlayerNatalArtifact artifact = new PlayerNatalArtifact();
        artifact.setPlayerId(PLAYER_ID);
        artifact.setArtifactCode("NATAL_SWORD");
        artifact.setStage(9);
        artifact.setFailStreak(0);
        artifact.setDormant(0);
        artifact.setForgedAt(LocalDateTime.now());
        storedArtifact.set(artifact);
        NatalForgeStageRule rule = stageRule(10);
        rule.setAuxMaterialCount(0);
        when(stageRuleMapper.selectById(10)).thenReturn(rule);
        when(templateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(artifact("NATAL_SWORD", "本命剑"));
        when(templateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(artifact("NATAL_SWORD", "本命剑")));
        ItemTemplate material = new ItemTemplate();
        material.setId(980002L);
        material.setCode("NATAL_FORGE_BONE");
        material.setName("玄铁法骨");
        when(itemTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(material);
        PlayerItem owned = new PlayerItem();
        owned.setId(1001L);
        owned.setPlayerId(PLAYER_ID);
        owned.setItemTemplateId(980002L);
        owned.setQuantity(10);
        when(playerItemMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(owned);
        when(playerItemMapper.decrementQuantity(1001L, PLAYER_ID, 1)).thenReturn(1);
        when(playerMapper.spendSpiritStone(PLAYER_ID, 10L)).thenReturn(1);

        service.forge(PLAYER_ID);

        verify(achievementService).recordAction(PLAYER_ID, "NATAL_FORGE_MAX", 1, "{}");
        verify(achievementService).grantTitle(PLAYER_ID, "NATAL_GRAND_MASTER", false);
    }

    private Player player(String realm, int realmLevel) {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setNickname("测试修士");
        player.setRealm(realm);
        player.setRealmLevel(realmLevel);
        player.setSpiritStone(10_000L);
        player.setHp(100);
        player.setMaxHp(100);
        player.setMp(80);
        player.setMaxMp(100);
        player.setAttack(20);
        player.setDefense(10);
        return player;
    }

    private NatalArtifactTemplate artifact(String code, String name) {
        NatalArtifactTemplate template = new NatalArtifactTemplate();
        template.setCode(code);
        template.setName(name);
        template.setDescription(name + "描述");
        template.setPerStageBonusJson("{\"hp\":10,\"mp\":5,\"attack\":2,\"defense\":1}");
        template.setMilestonePercentJson("{}");
        template.setPreferredAuxJson("[\"GOLD_PATTERN_STONE\"]");
        template.setStageSkillJson("[]");
        template.setEnabled(1);
        return template;
    }

    private NatalForgeStageRule stageRule(int stage) {
        NatalForgeStageRule rule = new NatalForgeStageRule();
        rule.setStage(stage);
        rule.setSuccessPercent(100);
        rule.setMainMaterialCount(1);
        rule.setAuxMaterialCount(1);
        rule.setSpiritStoneCost(10);
        rule.setFailRefundHalf(0);
        return rule;
    }

    private void item(String code, long id) {
        ItemTemplate template = new ItemTemplate();
        template.setId(id);
        template.setCode(code);
        template.setName(code);
        when(itemTemplateMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(template);
    }

    private void owned(long itemTemplateId, int quantity) {
        PlayerItem item = new PlayerItem();
        item.setId(1001L);
        item.setPlayerId(PLAYER_ID);
        item.setItemTemplateId(itemTemplateId);
        item.setQuantity(quantity);
        when(playerItemMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(item);
        when(playerItemMapper.decrementQuantity(1001L, PLAYER_ID, quantity)).thenReturn(1);
    }
}
