package com.xiuxian.game.gm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiuxian.game.admin.service.AdminAuditActions;
import com.xiuxian.game.admin.service.AdminAuditService;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.gm.dto.*;
import com.xiuxian.game.gm.entity.PlayerBanRecord;
import com.xiuxian.game.gm.mapper.PlayerBanRecordMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.entity.RewardRecord;
import com.xiuxian.game.inventory.entity.RewardRecordTarget;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordMapper;
import com.xiuxian.game.inventory.mapper.RewardRecordTargetMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GmPlayerService {

    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final RewardRecordMapper rewardRecordMapper;
    private final RewardRecordTargetMapper rewardRecordTargetMapper;
    private final PlayerBanRecordMapper playerBanRecordMapper;
    private final AdminAuditService auditService;

    public GmPlayerService(
            PlayerMapper playerMapper,
            PlayerService playerService,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            RewardRecordMapper rewardRecordMapper,
            RewardRecordTargetMapper rewardRecordTargetMapper,
            PlayerBanRecordMapper playerBanRecordMapper,
            AdminAuditService auditService
    ) {
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.rewardRecordMapper = rewardRecordMapper;
        this.rewardRecordTargetMapper = rewardRecordTargetMapper;
        this.playerBanRecordMapper = playerBanRecordMapper;
        this.auditService = auditService;
    }

    public IPage<PlayerListResponse> listPlayers(int page, int size, String keyword, String realm, String banStatus) {
        Page<Player> queryPage = new Page<>(page, size);
        LambdaQueryWrapper<Player> wrapper = new LambdaQueryWrapper<Player>()
                .orderByDesc(Player::getCreatedAt);

        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Player::getUsername, keyword).or().like(Player::getNickname, keyword));
        }
        if (realm != null && !realm.isBlank()) {
            wrapper.eq(Player::getRealm, realm);
        }
        if (banStatus != null && !banStatus.isBlank()) {
            wrapper.eq(Player::getBanStatus, banStatus);
        }

        IPage<Player> result = playerMapper.selectPage(queryPage, wrapper);
        return result.convert(this::toPlayerListResponse);
    }

    public PlayerDetailResponse getPlayerDetail(Long playerId) {
        Player player = playerService.requirePlayer(playerId);
        List<PlayerItemSummary> items = loadPlayerItems(playerId);
        List<RewardRecordSummary> recentRewards = loadRecentRewards(playerId);
        List<BanRecordSummary> banRecords = loadBanRecords(playerId);
        return toPlayerDetailResponse(player, items, recentRewards, banRecords);
    }

    @Transactional
    public void banPlayer(Long playerId, Long adminUserId, PlayerBanRequest request, String ip, String userAgent) {
        Player player = playerService.requirePlayer(playerId);
        if (!"NORMAL".equals(player.getBanStatus())) {
            throw new BusinessException("玩家已被封禁");
        }
        String banType = request.banType() == null || request.banType().isBlank() ? "BANNED" : request.banType();
        int updated = playerMapper.updateBanStatus(playerId, banType, player.getVersion());
        if (updated != 1) {
            auditService.logFailure(adminUserId, AdminAuditActions.BAN_PLAYER, AdminAuditActions.TARGET_PLAYER,
                    String.valueOf(playerId), null, request.reason(), "封禁更新失败（乐观锁冲突）", ip, userAgent);
            throw new BusinessException("封禁失败，请重试");
        }
        PlayerBanRecord record = new PlayerBanRecord();
        record.setId(IdWorker.getId());
        record.setPlayerId(playerId);
        record.setBanType(banType);
        record.setReason(request.reason());
        record.setBannedBy(adminUserId);
        record.setBannedAt(LocalDateTime.now());
        record.setExpiresAt(request.expiresAt());
        record.setStatus("ACTIVE");
        playerBanRecordMapper.insert(record);

        auditService.logSuccess(adminUserId, AdminAuditActions.BAN_PLAYER, AdminAuditActions.TARGET_PLAYER,
                String.valueOf(playerId), null, request.reason(),
                Map.of("banStatus", "NORMAL"), Map.of("banStatus", banType, "reason", request.reason()),
                ip, userAgent);
    }

    @Transactional
    public void unbanPlayer(Long playerId, Long adminUserId, String ip, String userAgent) {
        Player player = playerService.requirePlayer(playerId);
        if ("NORMAL".equals(player.getBanStatus())) {
            throw new BusinessException("玩家未被封禁");
        }
        String previousStatus = player.getBanStatus();
        int updated = playerMapper.updateBanStatus(playerId, "NORMAL", player.getVersion());
        if (updated != 1) {
            auditService.logFailure(adminUserId, AdminAuditActions.UNBAN_PLAYER, AdminAuditActions.TARGET_PLAYER,
                    String.valueOf(playerId), null, null, "解封更新失败（乐观锁冲突）", ip, userAgent);
            throw new BusinessException("解封失败，请重试");
        }
        // 关闭仍处于 ACTIVE 的封禁记录
        playerBanRecordMapper.update(null,
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<PlayerBanRecord>()
                        .eq(PlayerBanRecord::getPlayerId, playerId)
                        .eq(PlayerBanRecord::getStatus, "ACTIVE")
                        .set(PlayerBanRecord::getStatus, "LIFTED")
                        .set(PlayerBanRecord::getUnbannedBy, adminUserId)
                        .set(PlayerBanRecord::getUnbannedAt, LocalDateTime.now()));

        auditService.logSuccess(adminUserId, AdminAuditActions.UNBAN_PLAYER, AdminAuditActions.TARGET_PLAYER,
                String.valueOf(playerId), null, null,
                Map.of("banStatus", previousStatus), Map.of("banStatus", "NORMAL"),
                ip, userAgent);
    }

    private List<PlayerItemSummary> loadPlayerItems(Long playerId) {
        List<PlayerItem> items = playerItemMapper.selectList(
                new LambdaQueryWrapper<PlayerItem>()
                        .eq(PlayerItem::getPlayerId, playerId)
                        .orderByDesc(PlayerItem::getCreatedAt)
                        .last("LIMIT 50")
        );
        if (items.isEmpty()) {
            return List.of();
        }
        List<Long> templateIds = items.stream().map(PlayerItem::getItemTemplateId).distinct().toList();
        Map<Long, ItemTemplate> templates = itemTemplateMapper.selectBatchIds(templateIds).stream()
                .collect(Collectors.toMap(ItemTemplate::getId, Function.identity()));
        return items.stream().map(item -> {
            ItemTemplate template = templates.get(item.getItemTemplateId());
            return new PlayerItemSummary(
                    item.getId(),
                    item.getItemTemplateId(),
                    template != null ? template.getCode() : "",
                    template != null ? template.getName() : "未知物品",
                    item.getQuantity(),
                    item.getBindStatus()
            );
        }).toList();
    }

    private List<RewardRecordSummary> loadRecentRewards(Long playerId) {
        List<RewardRecord> records = rewardRecordMapper.selectList(
                new LambdaQueryWrapper<RewardRecord>()
                        .eq(RewardRecord::getPlayerId, playerId)
                        .orderByDesc(RewardRecord::getCreatedAt)
                        .last("LIMIT 20")
        );
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> recordIds = records.stream().map(RewardRecord::getId).toList();
        List<RewardRecordTarget> targets = rewardRecordTargetMapper.selectList(
                new LambdaQueryWrapper<RewardRecordTarget>()
                        .in(RewardRecordTarget::getRewardRecordId, recordIds)
        );
        Map<Long, List<RewardRecordTarget>> targetsByRecord = targets.stream()
                .collect(Collectors.groupingBy(RewardRecordTarget::getRewardRecordId));
        return records.stream().map(record -> {
            List<RewardRecordTarget> recordTargets = targetsByRecord.getOrDefault(record.getId(), List.of());
            String summary = buildRewardSummary(recordTargets);
            return new RewardRecordSummary(
                    record.getId(),
                    record.getSourceType(),
                    record.getSourceId(),
                    record.getCreatedAt(),
                    summary
            );
        }).toList();
    }

    private List<BanRecordSummary> loadBanRecords(Long playerId) {
        List<PlayerBanRecord> records = playerBanRecordMapper.selectList(
                new LambdaQueryWrapper<PlayerBanRecord>()
                        .eq(PlayerBanRecord::getPlayerId, playerId)
                        .orderByDesc(PlayerBanRecord::getBannedAt)
                        .last("LIMIT 10")
        );
        return records.stream().map(r -> new BanRecordSummary(
                r.getId(),
                r.getReason(),
                r.getBannedBy(),
                r.getBannedAt(),
                r.getUnbannedBy(),
                r.getUnbannedAt()
        )).toList();
    }

    private String buildRewardSummary(List<RewardRecordTarget> targets) {
        if (targets.isEmpty()) {
            return "空";
        }
        List<String> parts = new ArrayList<>();
        for (RewardRecordTarget target : targets) {
            String type = target.getTargetType();
            String code = target.getTargetCode();
            Integer qty = target.getQuantity();
            if ("ITEM".equals(type)) {
                parts.add(code + " x" + qty);
            } else if ("CURRENCY".equals(type) && "SPIRIT_STONE".equals(code)) {
                parts.add("灵石 x" + qty);
            } else if ("STAT".equals(type) && "EXP".equals(code)) {
                parts.add("修为 x" + qty);
            }
        }
        return String.join(", ", parts);
    }

    private PlayerListResponse toPlayerListResponse(Player player) {
        return new PlayerListResponse(
                player.getId(),
                player.getUsername(),
                player.getNickname(),
                player.getSpiritRoot(),
                player.getRealm(),
                player.getRealmLevel(),
                player.getExp(),
                player.getSpiritStone(),
                player.getBanStatus(),
                player.getLastOnlineAt(),
                player.getCreatedAt()
        );
    }

    private PlayerDetailResponse toPlayerDetailResponse(
            Player player,
            List<PlayerItemSummary> items,
            List<RewardRecordSummary> rewards,
            List<BanRecordSummary> banRecords
    ) {
        return new PlayerDetailResponse(
                player.getId(),
                player.getUsername(),
                player.getNickname(),
                player.getRole(),
                player.getBanStatus(),
                player.getSpiritRoot(),
                player.getRealm(),
                player.getRealmLevel(),
                player.getExp(),
                player.getHp(),
                player.getMaxHp(),
                player.getMp(),
                player.getMaxMp(),
                player.getAttack(),
                player.getDefense(),
                player.getSpiritStone(),
                player.getCultivationStatus(),
                player.getCultivationStartedAt(),
                player.getLastOnlineAt(),
                player.getCreatedAt(),
                player.getUpdatedAt(),
                items,
                rewards,
                banRecords
        );
    }
}
