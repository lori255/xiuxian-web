package com.xiuxian.game.facility.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.facility.dto.FacilityActionResponse;
import com.xiuxian.game.facility.dto.FacilityOverviewResponse;
import com.xiuxian.game.facility.dto.FacilityResponse;
import com.xiuxian.game.facility.entity.FacilitySlot;
import com.xiuxian.game.facility.entity.FacilityTask;
import com.xiuxian.game.facility.entity.FacilityTemplate;
import com.xiuxian.game.facility.entity.PlayerFacility;
import com.xiuxian.game.facility.mapper.FacilitySlotMapper;
import com.xiuxian.game.facility.mapper.FacilityTaskMapper;
import com.xiuxian.game.facility.mapper.FacilityTemplateMapper;
import com.xiuxian.game.facility.mapper.PlayerFacilityMapper;
import com.xiuxian.game.player.dto.PlayerProfileResponse;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.ranking.service.RankingService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacilityService {

    private final FacilityTemplateMapper templateMapper;
    private final PlayerFacilityMapper playerFacilityMapper;
    private final FacilitySlotMapper facilitySlotMapper;
    private final FacilityTaskMapper facilityTaskMapper;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final RankingService rankingService;
    private final FacilityConfigParser configParser;
    private final RealtimeEventService realtimeEventService;

    public FacilityService(
            FacilityTemplateMapper templateMapper,
            PlayerFacilityMapper playerFacilityMapper,
            FacilitySlotMapper facilitySlotMapper,
            FacilityTaskMapper facilityTaskMapper,
            PlayerMapper playerMapper,
            PlayerService playerService,
            RankingService rankingService,
            FacilityConfigParser configParser,
            RealtimeEventService realtimeEventService
    ) {
        this.templateMapper = templateMapper;
        this.playerFacilityMapper = playerFacilityMapper;
        this.facilitySlotMapper = facilitySlotMapper;
        this.facilityTaskMapper = facilityTaskMapper;
        this.playerMapper = playerMapper;
        this.playerService = playerService;
        this.rankingService = rankingService;
        this.configParser = configParser;
        this.realtimeEventService = realtimeEventService;
    }

    public FacilityOverviewResponse overview(Long playerId) {
        playerService.requirePlayer(playerId);
        List<FacilityTemplate> templates = enabledTemplates();
        Map<String, PlayerFacility> owned = ownedFacilities(playerId);
        return new FacilityOverviewResponse(
                templates.stream().map(template -> toResponse(template, owned.get(template.getCode()))).toList(),
                cultivationBonusPercent(playerId),
                playerService.profile(playerId)
        );
    }

    @Transactional
    public FacilityActionResponse unlock(Long playerId, String facilityCode) {
        playerService.requireNotInCultivation(playerId);
        FacilityTemplate template = requireTemplate(facilityCode);
        PlayerFacility existing = playerFacility(playerId, template.getCode());
        if (existing != null) {
            throw new BusinessException("设施已解锁");
        }
        spendCost(playerId, configParser.costForLevel(template.getUpgradeCostJson(), 1));
        PlayerFacility facility = new PlayerFacility();
        facility.setId(IdWorker.getId());
        facility.setPlayerId(playerId);
        facility.setFacilityCode(template.getCode());
        facility.setLevel(1);
        facility.setSlotCount(Math.max(0, template.getBaseSlotCount() == null ? 0 : template.getBaseSlotCount()));
        facility.setUnlockedAt(LocalDateTime.now());
        playerFacilityMapper.insert(facility);
        createSlots(facility, template);
        rankingService.evictAll();
        PlayerProfileResponse player = playerService.profile(playerId);
        notifyFacilityState(playerId);
        return new FacilityActionResponse(toResponse(template, facility), player, List.of("已解锁" + template.getName()));
    }

    @Transactional
    public FacilityActionResponse upgrade(Long playerId, String facilityCode) {
        playerService.requireNotInCultivation(playerId);
        FacilityTemplate template = requireTemplate(facilityCode);
        PlayerFacility facility = playerFacility(playerId, template.getCode());
        if (facility == null) {
            throw new BusinessException("请先解锁设施");
        }
        int currentLevel = Math.max(1, facility.getLevel() == null ? 1 : facility.getLevel());
        int maxLevel = Math.max(1, template.getMaxLevel() == null ? 1 : template.getMaxLevel());
        if (currentLevel >= maxLevel) {
            throw new BusinessException("设施已达到最高等级");
        }
        int targetLevel = currentLevel + 1;
        spendCost(playerId, configParser.costForLevel(template.getUpgradeCostJson(), targetLevel));
        facility.setLevel(targetLevel);
        int currentSlots = Math.max(0, facility.getSlotCount() == null ? 0 : facility.getSlotCount());
        int baseSlots = Math.max(0, template.getBaseSlotCount() == null ? 0 : template.getBaseSlotCount());
        facility.setSlotCount(Math.max(currentSlots, baseSlots + targetLevel - 1));
        playerFacilityMapper.updateById(facility);
        ensureSlots(facility, template);
        rankingService.evictAll();
        PlayerProfileResponse player = playerService.profile(playerId);
        notifyFacilityState(playerId);
        return new FacilityActionResponse(toResponse(template, facility), player, List.of(template.getName() + "提升至 " + targetLevel + " 级"));
    }

    private void notifyFacilityState(Long playerId) {
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.PLAYER_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.FACILITY_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.LONG_TASK_UPDATED);
        realtimeEventService.sendToPlayer(playerId, RealtimeEventService.RANKING_UPDATED);
    }

    public int cultivationBonusPercent(Long playerId) {
        List<PlayerFacility> facilities = playerFacilityMapper.selectList(new LambdaQueryWrapper<PlayerFacility>()
                .eq(PlayerFacility::getPlayerId, playerId));
        if (facilities.isEmpty()) {
            return 0;
        }
        Map<String, FacilityTemplate> templates = templateMapper.selectList(new LambdaQueryWrapper<FacilityTemplate>()
                        .eq(FacilityTemplate::getEnabled, 1))
                .stream()
                .collect(Collectors.toMap(FacilityTemplate::getCode, Function.identity()));
        int total = 0;
        for (PlayerFacility facility : facilities) {
            FacilityTemplate template = templates.get(facility.getFacilityCode());
            if (template != null) {
                total += configParser.cultivationBonusPercent(template.getEffectJson(), Math.max(1, facility.getLevel()));
            }
        }
        return Math.min(100, Math.max(0, total));
    }

    public boolean hasTaskAccess(Long playerId, String longTaskTemplateCode) {
        List<FacilityTask> mappings = facilityTaskMapper.selectList(new LambdaQueryWrapper<FacilityTask>()
                .eq(FacilityTask::getLongTaskTemplateCode, longTaskTemplateCode)
                .eq(FacilityTask::getEnabled, 1));
        if (mappings.isEmpty()) {
            return true;
        }
        Map<String, PlayerFacility> owned = ownedFacilities(playerId);
        for (FacilityTask mapping : mappings) {
            PlayerFacility facility = owned.get(mapping.getFacilityCode());
            int requiredLevel = Math.max(1, mapping.getRequiredLevel() == null ? 1 : mapping.getRequiredLevel());
            if (facility != null && facility.getLevel() >= requiredLevel) {
                return true;
            }
        }
        return false;
    }

    private List<FacilityTemplate> enabledTemplates() {
        return templateMapper.selectList(new LambdaQueryWrapper<FacilityTemplate>()
                .eq(FacilityTemplate::getEnabled, 1)
                .orderByAsc(FacilityTemplate::getId));
    }

    private FacilityTemplate requireTemplate(String facilityCode) {
        if (facilityCode == null || facilityCode.isBlank()) {
            throw new BusinessException("请选择设施");
        }
        FacilityTemplate template = templateMapper.selectOne(new LambdaQueryWrapper<FacilityTemplate>()
                .eq(FacilityTemplate::getCode, facilityCode)
                .eq(FacilityTemplate::getEnabled, 1));
        if (template == null) {
            throw new BusinessException("设施不存在或未开放");
        }
        return template;
    }

    private PlayerFacility playerFacility(Long playerId, String facilityCode) {
        return playerFacilityMapper.selectOne(new LambdaQueryWrapper<PlayerFacility>()
                .eq(PlayerFacility::getPlayerId, playerId)
                .eq(PlayerFacility::getFacilityCode, facilityCode));
    }

    private Map<String, PlayerFacility> ownedFacilities(Long playerId) {
        return playerFacilityMapper.selectList(new LambdaQueryWrapper<PlayerFacility>()
                        .eq(PlayerFacility::getPlayerId, playerId))
                .stream()
                .collect(Collectors.toMap(PlayerFacility::getFacilityCode, Function.identity(), (left, right) -> left));
    }

    private void spendCost(Long playerId, FacilityCost cost) {
        if (cost.spiritStone() <= 0) {
            return;
        }
        int updated = playerMapper.spendSpiritStone(playerId, cost.spiritStone());
        if (updated != 1) {
            throw new BusinessException("灵石不足，无法升级设施");
        }
    }

    private void createSlots(PlayerFacility facility, FacilityTemplate template) {
        ensureSlots(facility, template);
    }

    private void ensureSlots(PlayerFacility facility, FacilityTemplate template) {
        int slotCount = Math.max(0, facility.getSlotCount() == null ? 0 : facility.getSlotCount());
        long existing = facilitySlotMapper.selectCount(new LambdaQueryWrapper<FacilitySlot>()
                .eq(FacilitySlot::getPlayerFacilityId, facility.getId()));
        for (int index = (int) existing + 1; index <= slotCount; index++) {
            FacilitySlot slot = new FacilitySlot();
            slot.setId(IdWorker.getId());
            slot.setPlayerFacilityId(facility.getId());
            slot.setSlotIndex(index);
            slot.setSlotType(template.getFacilityType());
            slot.setUnlocked(1);
            facilitySlotMapper.insert(slot);
        }
    }

    private FacilityResponse toResponse(FacilityTemplate template, PlayerFacility facility) {
        int level = facility == null ? 0 : Math.max(1, facility.getLevel());
        int baseSlots = Math.max(0, template.getBaseSlotCount() == null ? 0 : template.getBaseSlotCount());
        int slotCount = facility == null ? baseSlots : Math.max(0, facility.getSlotCount() == null ? 0 : facility.getSlotCount());
        return new FacilityResponse(
                template.getCode(),
                template.getName(),
                template.getFacilityType(),
                level,
                Math.max(1, template.getMaxLevel() == null ? 1 : template.getMaxLevel()),
                slotCount,
                facility != null,
                template.getUpgradeCostJson(),
                template.getEffectJson(),
                template.getDescription(),
                unlockedTaskCodes(template.getCode(), level),
                facility == null ? null : facility.getUnlockedAt()
        );
    }

    private List<String> unlockedTaskCodes(String facilityCode, int level) {
        if (level <= 0) {
            return List.of();
        }
        return facilityTaskMapper.selectList(new LambdaQueryWrapper<FacilityTask>()
                        .eq(FacilityTask::getFacilityCode, facilityCode)
                        .eq(FacilityTask::getEnabled, 1)
                        .le(FacilityTask::getRequiredLevel, level)
                        .orderByAsc(FacilityTask::getRequiredLevel))
                .stream()
                .map(FacilityTask::getLongTaskTemplateCode)
                .toList();
    }
}
