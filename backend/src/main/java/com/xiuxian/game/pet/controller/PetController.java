package com.xiuxian.game.pet.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.pet.service.PetService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 灵宠：兽栏列表、喂养、出战切换、改名、技能重置、放生。
 * 降服（capture）由战斗结算回调触发，不在此暴露直接入口。
 */
@RestController
@RequestMapping("/api/pet")
public class PetController {

    private final PetService petService;

    public PetController(PetService petService) {
        this.petService = petService;
    }

    public record FeedRequest(Long petId, Long exp) {
    }

    public record PetIdRequest(Long petId) {
    }

    public record RenameRequest(Long petId, String nickname) {
    }

    @GetMapping("/list")
    public ApiResponse<List<PetService.PetView>> list(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(petService.list(playerId));
    }

    @PostMapping("/feed")
    public ApiResponse<PetService.PetView> feed(@CurrentPlayerId Long playerId, @RequestBody FeedRequest request) {
        long exp = request == null || request.exp() == null ? 0 : request.exp();
        return ApiResponse.ok(petService.feed(playerId, request == null ? null : request.petId(), exp));
    }

    @PostMapping("/set-active")
    public ApiResponse<PetService.PetView> setActive(@CurrentPlayerId Long playerId, @RequestBody PetIdRequest request) {
        return ApiResponse.ok(petService.setActive(playerId, request == null ? null : request.petId()));
    }

    @PostMapping("/rename")
    public ApiResponse<PetService.PetView> rename(@CurrentPlayerId Long playerId, @RequestBody RenameRequest request) {
        return ApiResponse.ok(petService.rename(playerId, request == null ? null : request.petId(),
                request == null ? null : request.nickname()));
    }

    @PostMapping("/reroll-skill")
    public ApiResponse<PetService.PetView> rerollSkill(@CurrentPlayerId Long playerId, @RequestBody PetIdRequest request) {
        return ApiResponse.ok(petService.rerollSkill(playerId, request == null ? null : request.petId()));
    }

    @PostMapping("/release")
    public ApiResponse<Void> release(@CurrentPlayerId Long playerId, @RequestBody PetIdRequest request) {
        petService.release(playerId, request == null ? null : request.petId());
        return ApiResponse.ok(null);
    }
}
