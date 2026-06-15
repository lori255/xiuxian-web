package com.xiuxian.game.raid.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.raid.dto.RaidPuppetCandidateResponse;
import com.xiuxian.game.raid.entity.RaidRun;
import com.xiuxian.game.raid.entity.RaidTeam;
import com.xiuxian.game.raid.entity.RaidTeamMember;
import com.xiuxian.game.raid.mapper.RaidRunMapper;
import com.xiuxian.game.raid.mapper.RaidTeamMapper;
import com.xiuxian.game.raid.mapper.RaidTeamMemberMapper;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 组队周本·固定队管理：创建/加入/设职责/退队/解散/借用傀儡。
 *
 * <p>规则（见 docs/superpowers/specs/2026-06-12-phase3-team-raid-design.md）：</p>
 * <ul>
 *   <li>每名玩家同时只能在一支队（服务层全局唯一保证）；</li>
 *   <li>职责三选一且队内唯一（MAIN/BREAK/GUARD），DB 唯一约束兜底；</li>
 *   <li>队伍规模上限 3，傀儡补位每队至多 {@code raid.puppet_max_per_team} 个；</li>
 *   <li>本周已开本则名单锁定（不可增删成员/改职责）；</li>
 *   <li>退队冷却 {@code raid.leave_cooldown_hours} 小时（Redis/字段实现从简，这里以队伍存在性约束为主）。</li>
 * </ul>
 */
@Service
public class RaidTeamService {

    public static final String ROLE_MAIN = "MAIN";
    public static final String ROLE_BREAK = "BREAK";
    public static final String ROLE_GUARD = "GUARD";
    private static final Set<String> ROLES = Set.of(ROLE_MAIN, ROLE_BREAK, ROLE_GUARD);
    private static final int MAX_MEMBERS = 3;

    private final RaidTeamMapper teamMapper;
    private final RaidTeamMemberMapper memberMapper;
    private final RaidRunMapper runMapper;
    private final PlayerService playerService;
    private final PlayerMapper playerMapper;
    private final GameConfigService gameConfigService;

    public RaidTeamService(
            RaidTeamMapper teamMapper,
            RaidTeamMemberMapper memberMapper,
            RaidRunMapper runMapper,
            PlayerService playerService,
            PlayerMapper playerMapper,
            GameConfigService gameConfigService
    ) {
        this.teamMapper = teamMapper;
        this.memberMapper = memberMapper;
        this.runMapper = runMapper;
        this.playerService = playerService;
        this.playerMapper = playerMapper;
        this.gameConfigService = gameConfigService;
    }

    @Transactional
    public RaidTeam createTeam(Long playerId, String name, String role) {
        playerService.requirePlayer(playerId);
        String normalizedRole = normalizeRole(role);
        if (currentMembership(playerId) != null) {
            throw new BusinessException("你已在一支固定队中，请先退队");
        }
        String teamName = name == null || name.isBlank() ? "无名小队" : name.trim();
        if (teamName.length() > 32) {
            teamName = teamName.substring(0, 32);
        }
        RaidTeam team = new RaidTeam();
        team.setId(IdWorker.getId());
        team.setName(teamName);
        team.setLeaderId(playerId);
        team.setCreatedAt(LocalDateTime.now());
        teamMapper.insert(team);

        addMember(team.getId(), playerId, normalizedRole, false);
        return team;
    }

    @Transactional
    public RaidTeamMember joinTeam(Long playerId, Long teamId, String role) {
        playerService.requirePlayer(playerId);
        String normalizedRole = normalizeRole(role);
        RaidTeam team = requireActiveTeam(teamId);
        requireRosterUnlocked(team.getId());
        if (currentMembership(playerId) != null) {
            throw new BusinessException("你已在一支固定队中，请先退队");
        }
        List<RaidTeamMember> members = members(team.getId());
        long realMembers = members.stream().filter(m -> !isPuppet(m)).count();
        if (realMembers >= MAX_MEMBERS) {
            throw new BusinessException("队伍真人成员已满（3 人）");
        }
        if (members.stream().anyMatch(m -> normalizedRole.equals(m.getRole()))) {
            throw new BusinessException("该职责已被占用：" + roleName(normalizedRole));
        }
        return addMember(team.getId(), playerId, normalizedRole, false);
    }

    /** 借用离线玩家快照补位（傀儡），占一个职责位，不占真人名额。 */
    @Transactional
    public RaidTeamMember setPuppet(Long leaderId, Long borrowedPlayerId, String role) {
        RaidTeam team = requireLedTeam(leaderId);
        requireRosterUnlocked(team.getId());
        String normalizedRole = normalizeRole(role);
        if (borrowedPlayerId == null || borrowedPlayerId.equals(leaderId)) {
            throw new BusinessException("傀儡补位需指定他人");
        }
        Player borrowed = playerService.requirePlayer(borrowedPlayerId);
        if (currentMembership(borrowedPlayerId) != null) {
            throw new BusinessException(borrowed.getNickname() + " 已在其他队伍中");
        }
        List<RaidTeamMember> members = members(team.getId());
        int puppetCap = Math.max(0, gameConfigService.intValue("raid.puppet_max_per_team", 1));
        long puppets = members.stream().filter(this::isPuppet).count();
        if (puppets >= puppetCap) {
            throw new BusinessException("傀儡补位已达上限（" + puppetCap + "）");
        }
        if (members.size() >= MAX_MEMBERS) {
            throw new BusinessException("队伍已满");
        }
        if (members.stream().anyMatch(m -> normalizedRole.equals(m.getRole()))) {
            throw new BusinessException("该职责已被占用：" + roleName(normalizedRole));
        }
        return addMember(team.getId(), borrowedPlayerId, normalizedRole, true);
    }

    @Transactional
    public void leaveTeam(Long playerId) {
        RaidTeamMember membership = currentMembership(playerId);
        if (membership == null) {
            throw new BusinessException("你不在任何固定队中");
        }
        RaidTeam team = teamMapper.selectById(membership.getTeamId());
        if (team == null) {
            memberMapper.deleteById(membership.getId());
            return;
        }
        requireRosterUnlocked(team.getId());
        if (team.getLeaderId().equals(playerId)) {
            // 队长退队 = 解散。
            disband(playerId);
            return;
        }
        memberMapper.deleteById(membership.getId());
    }

    @Transactional
    public void disband(Long leaderId) {
        RaidTeam team = requireLedTeam(leaderId);
        requireRosterUnlocked(team.getId());
        memberMapper.delete(new LambdaQueryWrapper<RaidTeamMember>().eq(RaidTeamMember::getTeamId, team.getId()));
        team.setDisbandedAt(LocalDateTime.now());
        teamMapper.updateById(team);
    }

    // ===== 查询辅助 =====

    public RaidTeamMember currentMembership(Long playerId) {
        return memberMapper.selectOne(new LambdaQueryWrapper<RaidTeamMember>()
                .eq(RaidTeamMember::getPlayerId, playerId)
                .last("LIMIT 1"));
    }

    public RaidTeam requireActiveTeam(Long teamId) {
        RaidTeam team = teamId == null ? null : teamMapper.selectById(teamId);
        if (team == null || team.getDisbandedAt() != null) {
            throw new BusinessException("队伍不存在或已解散");
        }
        return team;
    }

    /** 队长视角：要求调用者是某活跃队的队长。 */
    public RaidTeam requireTeamForLeader(Long leaderId) {
        return requireLedTeam(leaderId);
    }

    /** 成员视角：要求调用者在某活跃队中（队长或队员均可）。 */
    public RaidTeam requireTeamForMember(Long playerId) {
        RaidTeamMember membership = currentMembership(playerId);
        if (membership == null) {
            throw new BusinessException("你不在任何固定队中");
        }
        return requireActiveTeam(membership.getTeamId());
    }

    /** 查询玩家所在活跃队，无则 null（不抛异常）。 */
    public RaidTeam findTeamForPlayer(Long playerId) {
        RaidTeamMember membership = currentMembership(playerId);
        if (membership == null) {
            return null;
        }
        RaidTeam team = teamMapper.selectById(membership.getTeamId());
        return team == null || team.getDisbandedAt() != null ? null : team;
    }

    public RaidTeam requireLedTeam(Long leaderId) {
        RaidTeamMember membership = currentMembership(leaderId);
        if (membership == null) {
            throw new BusinessException("你不在任何固定队中");
        }
        RaidTeam team = requireActiveTeam(membership.getTeamId());
        if (!team.getLeaderId().equals(leaderId)) {
            throw new BusinessException("只有队长可执行该操作");
        }
        return team;
    }

    public List<RaidTeamMember> members(Long teamId) {
        return memberMapper.selectList(new LambdaQueryWrapper<RaidTeamMember>()
                .eq(RaidTeamMember::getTeamId, teamId)
                .orderByAsc(RaidTeamMember::getJoinedAt));
    }

    public List<RaidPuppetCandidateResponse> puppetCandidates(Long leaderId) {
        requireLedTeam(leaderId);
        int limit = Math.min(100, Math.max(1, gameConfigService.intValue("raid.puppet_candidate_limit", 24)));
        int queryLimit = Math.min(300, Math.max(limit, limit * 4));
        Set<Long> occupiedPlayerIds = new HashSet<>(memberMapper.selectList(new LambdaQueryWrapper<RaidTeamMember>())
                .stream()
                .map(RaidTeamMember::getPlayerId)
                .toList());
        List<Player> players = playerMapper.selectList(new LambdaQueryWrapper<Player>()
                .eq(Player::getDeleted, 0)
                .eq(Player::getBanStatus, "NORMAL")
                .ne(Player::getId, leaderId)
                .orderByDesc(Player::getUpdatedAt)
                .last("LIMIT " + queryLimit));
        return players.stream()
                .filter(player -> !occupiedPlayerIds.contains(player.getId()))
                .map(this::toPuppetCandidate)
                .sorted(Comparator.comparing(RaidPuppetCandidateResponse::powerScore, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limit)
                .toList();
    }

    public boolean isPuppet(RaidTeamMember member) {
        return Integer.valueOf(1).equals(member.getIsPuppet());
    }

    public String roleName(String role) {
        return switch (role == null ? "" : role) {
            case ROLE_MAIN -> "主攻";
            case ROLE_BREAK -> "破势";
            case ROLE_GUARD -> "护持";
            default -> role;
        };
    }

    // ===== 内部 =====

    private RaidPuppetCandidateResponse toPuppetCandidate(Player player) {
        var stats = playerService.effectiveStats(player);
        return new RaidPuppetCandidateResponse(
                player.getId(),
                player.getNickname(),
                player.getRealm(),
                player.getRealmLevel(),
                stats.powerScore(),
                player.getLastOnlineAt()
        );
    }

    private RaidTeamMember addMember(Long teamId, Long playerId, String role, boolean puppet) {
        RaidTeamMember member = new RaidTeamMember();
        member.setId(IdWorker.getId());
        member.setTeamId(teamId);
        member.setPlayerId(playerId);
        member.setRole(role);
        member.setIsPuppet(puppet ? 1 : 0);
        member.setJoinedAt(LocalDateTime.now());
        memberMapper.insert(member);
        return member;
    }

    private String normalizeRole(String role) {
        String r = role == null ? "" : role.trim().toUpperCase();
        if (!ROLES.contains(r)) {
            throw new BusinessException("职责非法，须为 主攻/破势/护持 之一");
        }
        return r;
    }

    /** 本周已开本则名单锁定。 */
    private void requireRosterUnlocked(Long teamId) {
        String weekKey = RaidWeek.currentWeekKey();
        RaidRun run = runMapper.selectOne(new LambdaQueryWrapper<RaidRun>()
                .eq(RaidRun::getTeamId, teamId)
                .eq(RaidRun::getWeekKey, weekKey)
                .last("LIMIT 1"));
        if (run != null) {
            throw new BusinessException("本周已开启周本，队伍名单已锁定");
        }
    }
}
