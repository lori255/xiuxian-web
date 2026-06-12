package com.xiuxian.game.gm.controller;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.admin.service.AdminAuditService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.gm.dto.DeductResourceRequest;
import com.xiuxian.game.gm.dto.UpdatePlayerProfileRequest;
import com.xiuxian.game.gm.service.GmAuthService;
import com.xiuxian.game.gm.service.GmAuthService.Permission;
import com.xiuxian.game.gm.service.GmPlayerService;
import com.xiuxian.game.gm.service.GmRewardService;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GmPlayerControllerTest {

    private static final long ADMIN_ID = 100L;
    private static final long PLAYER_ID = 1L;

    private GmAuthService gmAuthService;
    private PlayerService playerService;
    private PlayerMapper playerMapper;
    private PlayerItemMapper playerItemMapper;
    private AdminAuditService adminAuditService;
    private GmPlayerController controller;

    @BeforeEach
    void setUp() {
        gmAuthService = mock(GmAuthService.class);
        playerService = mock(PlayerService.class);
        playerMapper = mock(PlayerMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        adminAuditService = mock(AdminAuditService.class);
        controller = new GmPlayerController(
                gmAuthService,
                mock(GmPlayerService.class),
                mock(GmRewardService.class),
                playerService,
                playerMapper,
                playerItemMapper,
                adminAuditService
        );
    }

    @Test
    void deductResourceRejectsNonPositiveQuantityBeforeMutation() {
        DeductResourceRequest request = new DeductResourceRequest("CURRENCY", "SPIRIT_STONE", -50, "误扣测试");

        assertThatThrownBy(() -> controller.deductResource(ADMIN_ID, PLAYER_ID, request, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("扣除数量必须大于 0");

        verify(gmAuthService).require(ADMIN_ID, Permission.GM_OP);
        verify(playerService, never()).requirePlayer(PLAYER_ID);
        verify(playerMapper, never()).spendSpiritStone(anyLong(), anyLong());
        verify(playerItemMapper, never()).decrementQuantity(anyLong(), anyLong(), anyInt());
    }

    @Test
    void deductResourceRejectsInvalidItemTargetCodeBeforeInventoryUpdate() {
        DeductResourceRequest request = new DeductResourceRequest("ITEM", "not-a-number", 1, "误扣测试");
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());

        assertThatThrownBy(() -> controller.deductResource(ADMIN_ID, PLAYER_ID, request, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("物品 ID 不正确");

        verify(playerItemMapper, never()).decrementQuantity(anyLong(), anyLong(), anyInt());
    }

    @Test
    void updatePlayerProfileRejectsNegativeValuesBeforeMutation() {
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(player());
        UpdatePlayerProfileRequest request = new UpdatePlayerProfileRequest(
                null, null, null, -1L, null, null, null, null, null, "误改测试");

        assertThatThrownBy(() -> controller.updatePlayerProfile(ADMIN_ID, PLAYER_ID, request, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("玩家数值不能为负");

        verify(playerMapper, never()).updateById(any(Player.class));
    }

    @Test
    void updatePlayerProfileRejectsWhenUpdateFails() {
        Player before = player();
        before.setVersion(7);
        when(playerService.requirePlayer(PLAYER_ID)).thenReturn(before);
        when(playerMapper.updateById(any(Player.class))).thenReturn(0);
        UpdatePlayerProfileRequest request = new UpdatePlayerProfileRequest(
                "新道号", null, null, null, null, null, null, null, null, "误改测试");

        assertThatThrownBy(() -> controller.updatePlayerProfile(ADMIN_ID, PLAYER_ID, request, null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("玩家资料更新失败");

        verify(adminAuditService, never()).logSuccess(anyLong(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    private Player player() {
        Player player = new Player();
        player.setId(PLAYER_ID);
        return player;
    }
}
