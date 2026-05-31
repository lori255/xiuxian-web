package com.xiuxian.game.social.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.social.dto.SocialCardResponse;
import com.xiuxian.game.social.service.SocialCardService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/social")
public class SocialController {

    private final SocialCardService socialCardService;

    public SocialController(SocialCardService socialCardService) {
        this.socialCardService = socialCardService;
    }

    @GetMapping("/cards")
    public ApiResponse<List<SocialCardResponse>> cards(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(socialCardService.cards(playerId));
    }
}
