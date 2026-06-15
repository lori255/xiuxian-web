package com.xiuxian.game.raid.controller;

import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import com.xiuxian.game.raid.dto.RaidPuppetCandidateResponse;
import com.xiuxian.game.raid.entity.RaidLootRoll;
import com.xiuxian.game.raid.entity.RaidRun;
import com.xiuxian.game.raid.entity.RaidTeam;
import com.xiuxian.game.raid.entity.RaidTeamMember;
import com.xiuxian.game.raid.service.RaidLootService;
import com.xiuxian.game.raid.service.RaidRunService;
import com.xiuxian.game.raid.service.RaidTeamService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/raid")
public class RaidController {

    private final RaidTeamService raidTeamService;
    private final RaidRunService raidRunService;
    private final RaidLootService raidLootService;

    public RaidController(RaidTeamService raidTeamService, RaidRunService raidRunService, RaidLootService raidLootService) {
        this.raidTeamService = raidTeamService;
        this.raidRunService = raidRunService;
        this.raidLootService = raidLootService;
    }

    public record CreateTeamRequest(String name, String role) {
    }

    public record JoinTeamRequest(Long teamId, String role) {
    }

    public record SetPuppetRequest(Long borrowedPlayerId, String role) {
    }

    public record StartRaidRequest(String raidCode) {
    }

    public record StageRequest(Integer stageIndex) {
    }

    public record RollRequest(Long rollId, Boolean pass) {
    }

    @PostMapping("/team/create")
    public ApiResponse<RaidTeam> createTeam(@CurrentPlayerId Long playerId, @RequestBody CreateTeamRequest request) {
        return ApiResponse.ok(raidTeamService.createTeam(playerId, request == null ? null : request.name(), request == null ? null : request.role()));
    }

    @PostMapping("/team/join")
    public ApiResponse<RaidTeamMember> joinTeam(@CurrentPlayerId Long playerId, @RequestBody JoinTeamRequest request) {
        return ApiResponse.ok(raidTeamService.joinTeam(playerId, request == null ? null : request.teamId(), request == null ? null : request.role()));
    }

    @PostMapping("/team/set-puppet")
    public ApiResponse<RaidTeamMember> setPuppet(@CurrentPlayerId Long leaderId, @RequestBody SetPuppetRequest request) {
        return ApiResponse.ok(raidTeamService.setPuppet(leaderId, request == null ? null : request.borrowedPlayerId(), request == null ? null : request.role()));
    }

    @PostMapping("/team/leave")
    public ApiResponse<Void> leave(@CurrentPlayerId Long playerId) {
        raidTeamService.leaveTeam(playerId);
        return ApiResponse.ok(null);
    }

    @PostMapping("/team/disband")
    public ApiResponse<Void> disband(@CurrentPlayerId Long leaderId) {
        raidTeamService.disband(leaderId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/team/members")
    public ApiResponse<List<RaidTeamMember>> members(@CurrentPlayerId Long playerId) {
        RaidTeamMember membership = raidTeamService.currentMembership(playerId);
        if (membership == null) {
            return ApiResponse.ok(List.of());
        }
        return ApiResponse.ok(raidTeamService.members(membership.getTeamId()));
    }

    @GetMapping("/team/puppet-candidates")
    public ApiResponse<List<RaidPuppetCandidateResponse>> puppetCandidates(@CurrentPlayerId Long leaderId) {
        return ApiResponse.ok(raidTeamService.puppetCandidates(leaderId));
    }

    @PostMapping("/start")
    public ApiResponse<RaidRun> start(@CurrentPlayerId Long playerId, @RequestBody StartRaidRequest request) {
        return ApiResponse.ok(raidRunService.startRaid(playerId, request == null ? null : request.raidCode()));
    }

    @GetMapping("/current")
    public ApiResponse<RaidRun> current(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(raidRunService.currentRun(playerId));
    }

    @PostMapping("/stage/challenge")
    public ApiResponse<RaidRunService.StageChallengeResult> challenge(@CurrentPlayerId Long playerId, @RequestBody StageRequest request) {
        return ApiResponse.ok(raidRunService.challengeStage(playerId, request == null || request.stageIndex() == null ? 0 : request.stageIndex()));
    }

    @PostMapping("/stage/mechanism-contribute")
    public ApiResponse<RaidRunService.StageChallengeResult> mechanism(@CurrentPlayerId Long playerId, @RequestBody StageRequest request) {
        return ApiResponse.ok(raidRunService.contributeMechanism(playerId, request == null || request.stageIndex() == null ? 0 : request.stageIndex()));
    }

    @GetMapping("/loot")
    public ApiResponse<List<RaidLootRoll>> loot(@CurrentPlayerId Long playerId) {
        RaidRun run = raidRunService.currentRun(playerId);
        if (run == null) {
            return ApiResponse.ok(List.of());
        }
        return ApiResponse.ok(raidLootService.rollsForRun(run.getId()));
    }

    @PostMapping("/loot/roll")
    public ApiResponse<RaidLootRoll> roll(@CurrentPlayerId Long playerId, @RequestBody RollRequest request) {
        boolean pass = request != null && Boolean.TRUE.equals(request.pass());
        return ApiResponse.ok(raidLootService.roll(playerId, request == null ? null : request.rollId(), pass));
    }
}
