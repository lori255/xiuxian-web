package com.xiuxian.game.player.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.dto.SkillActionRequest;
import com.xiuxian.game.player.dto.SkillResponse;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.progression.service.GoalService;
import com.xiuxian.game.ranking.service.RankingService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SkillControllerTest {

    private static final long PLAYER_ID = 1L;
    private static final long SKILL_ID = 1018L;

    private PlayerService playerService;
    private GoalService goalService;
    private RankingService rankingService;
    private SkillController controller;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        goalService = mock(GoalService.class);
        rankingService = mock(RankingService.class);
        controller = new SkillController(playerService, goalService, rankingService);
    }

    @Test
    void learnRecordsSkillCodeForAchievementDetailMatching() {
        when(playerService.learnSkill(PLAYER_ID, SKILL_ID)).thenReturn(profileWithCorePatternGuard());

        controller.learn(PLAYER_ID, new SkillActionRequest(SKILL_ID));

        verify(goalService).recordAction(
                eq(PLAYER_ID),
                eq("LEARN_SKILL"),
                eq(1),
                eq("{\"skillId\":1018,\"skillCode\":\"CORE_PATTERN_GUARD\",\"action\":\"learn\"}")
        );
        verify(rankingService).evictAll();
    }

    @Test
    void upgradeRecordsSkillCodeForAchievementDetailMatching() {
        when(playerService.upgradeSkill(PLAYER_ID, SKILL_ID)).thenReturn(profileWithCorePatternGuard());

        controller.upgrade(PLAYER_ID, new SkillActionRequest(SKILL_ID));

        verify(goalService).recordAction(
                eq(PLAYER_ID),
                eq("LEARN_SKILL"),
                eq(1),
                eq("{\"skillId\":1018,\"skillCode\":\"CORE_PATTERN_GUARD\",\"action\":\"upgrade\"}")
        );
        verify(rankingService).evictAll();
    }

    private PlayerProfileResponse profileWithCorePatternGuard() {
        return new PlayerProfileResponse(
                PLAYER_ID,
                "qingyun",
                "PLAYER",
                "青云",
                "METAL",
                null,
                "GOLDEN_CORE",
                1,
                1_000L,
                2_400L,
                180,
                180,
                150,
                150,
                42,
                20,
                760,
                300L,
                2005L,
                "IDLE",
                null,
                List.of(corePatternGuardSkill()),
                List.of(),
                List.of()
        );
    }

    private SkillResponse corePatternGuardSkill() {
        return new SkillResponse(
                SKILL_ID,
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
                "{\"learnExp\":760}",
                "护盾 1 回合",
                "护盾 1 回合",
                1,
                false,
                true,
                270L,
                76L,
                "",
                "",
                List.of()
        );
    }
}
