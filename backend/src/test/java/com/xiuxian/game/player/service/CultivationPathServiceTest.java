package com.xiuxian.game.player.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.player.dto.CultivationPathResponse;
import com.xiuxian.game.player.entity.PathTemplate;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.entity.PlayerPath;
import com.xiuxian.game.player.mapper.PathTemplateMapper;
import com.xiuxian.game.player.mapper.PlayerPathMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("unchecked")
class CultivationPathServiceTest {

    private static final long PLAYER_ID = 1L;

    private PlayerService playerService;
    private PathTemplateMapper pathTemplateMapper;
    private PlayerPathMapper playerPathMapper;
    private CultivationPathService service;

    @BeforeEach
    void setUp() {
        playerService = mock(PlayerService.class);
        pathTemplateMapper = mock(PathTemplateMapper.class);
        playerPathMapper = mock(PlayerPathMapper.class);
        service = new CultivationPathService(playerService, pathTemplateMapper, playerPathMapper, new ObjectMapper());
        when(pathTemplateMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(template("SWORD", "剑修"), template("ALCHEMY", "丹修")));
        when(pathTemplateMapper.selectById("SWORD")).thenReturn(template("SWORD", "剑修"));
        when(playerService.realmIndex("QI_REFINING")).thenReturn(0);
    }

    @Test
    void listLocksPathsBeforeQiRefiningLevelThree() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player(2));

        List<CultivationPathResponse> paths = service.list(PLAYER_ID);

        assertThat(paths).allSatisfy(path -> {
            assertThat(path.selectable()).isFalse();
            assertThat(path.lockedReason()).isEqualTo("练气 3 层后开启");
        });
    }

    @Test
    void selectInsertsFirstPathWhenUnlocked() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player(3));

        List<CultivationPathResponse> paths = service.select(PLAYER_ID, "SWORD");

        verify(playerPathMapper).insert(any(PlayerPath.class));
        assertThat(paths).extracting(CultivationPathResponse::pathName).contains("剑修", "丹修");
    }

    @Test
    void selectRejectsSwitchingExistingPath() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player(3));
        PlayerPath existing = new PlayerPath();
        existing.setPlayerId(PLAYER_ID);
        existing.setPathCode("ALCHEMY");
        existing.setLevel(1);
        existing.setExp(0L);
        when(playerPathMapper.selectById(PLAYER_ID)).thenReturn(existing);

        assertThatThrownBy(() -> service.select(PLAYER_ID, "SWORD"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("重修路线功能尚未开放");
    }

    private Player player(int realmLevel) {
        Player player = new Player();
        player.setId(PLAYER_ID);
        player.setRealm("QI_REFINING");
        player.setRealmLevel(realmLevel);
        return player;
    }

    private PathTemplate template(String code, String name) {
        PathTemplate template = new PathTemplate();
        template.setCode(code);
        template.setName(name);
        template.setDescription(name + "路线");
        template.setBonusJson("{}");
        template.setExplorationBonusJson("{}");
        template.setCombatStyleJson("{}");
        template.setUnlockJson("{}");
        template.setEnabled(1);
        return template;
    }
}
