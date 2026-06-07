package com.xiuxian.game.exploration.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.exploration.entity.PlayerExplorationState;
import com.xiuxian.game.exploration.mapper.PlayerExplorationStateMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class ExplorationAttemptService {

    private final PlayerExplorationStateMapper stateMapper;
    private final GameConfigService gameConfigService;

    public ExplorationAttemptService(PlayerExplorationStateMapper stateMapper, GameConfigService gameConfigService) {
        this.stateMapper = stateMapper;
        this.gameConfigService = gameConfigService;
    }

    private int dailyExploreLimit() {
        return gameConfigService.requiredPositiveInt("exploration.daily_limit");
    }

    public PlayerExplorationState ensureTodayState(Long playerId) {
        LocalDate today = LocalDate.now();
        PlayerExplorationState state = stateMapper.selectById(playerId);
        if (state == null) {
            state = new PlayerExplorationState();
            state.setPlayerId(playerId);
            state.setStateDate(today);
            state.setDailyLimit(dailyExploreLimit());
            state.setUsedCount(0);
            stateMapper.insert(state);
            return state;
        }
        if (!today.equals(state.getStateDate())) {
            state.setStateDate(today);
            state.setDailyLimit(dailyExploreLimit());
            state.setUsedCount(0);
            state.setNextAvailableAt(null);
            state.setIntelRegionId(null);
            state.setIntelRiskReduction(0);
            state.setIntelRewardHint("");
            state.setIntelExpiresAt(null);
            stateMapper.updateById(state);
        }
        return state;
    }

    public void validateAvailable(Long playerId, PlayerExplorationState state) {
        if (state.getUsedCount() >= state.getDailyLimit()) {
            throw new BusinessException("今日探索次数已用尽");
        }
        LocalDateTime now = LocalDateTime.now();
        if (state.getNextAvailableAt() != null && state.getNextAvailableAt().isAfter(now)) {
            long seconds = Math.max(1, Duration.between(now, state.getNextAvailableAt()).getSeconds());
            throw new BusinessException("探索冷却中，剩余 " + seconds + " 秒");
        }
    }

    public void consumeAttempt(PlayerExplorationState state) {
        LocalDateTime nextAvailableAt = LocalDateTime.now()
                .plusSeconds(gameConfigService.requiredPositiveInt("exploration.cooldown_seconds"));
        int updated = stateMapper.update(null, new UpdateWrapper<PlayerExplorationState>()
                .eq("player_id", state.getPlayerId())
                .eq("state_date", state.getStateDate())
                .eq("used_count", state.getUsedCount())
                .set("used_count", state.getUsedCount() + 1)
                .set("next_available_at", nextAvailableAt));
        if (updated != 1) {
            throw new BusinessException("探索状态已变化，请重试");
        }
        state.setUsedCount(state.getUsedCount() + 1);
        state.setNextAvailableAt(nextAvailableAt);
    }

    public int saveIntel(Long playerId, Long regionId, int riskReduction, String rewardHint, LocalDateTime expiresAt) {
        return stateMapper.update(null, new UpdateWrapper<PlayerExplorationState>()
                .eq("player_id", playerId)
                .set("intel_region_id", regionId)
                .set("intel_risk_reduction", riskReduction)
                .set("intel_reward_hint", rewardHint)
                .set("intel_expires_at", expiresAt));
    }

    public void clearIntel(Long playerId) {
        stateMapper.update(null, new UpdateWrapper<PlayerExplorationState>()
                .eq("player_id", playerId)
                .set("intel_region_id", null)
                .set("intel_risk_reduction", 0)
                .set("intel_reward_hint", "")
                .set("intel_expires_at", null));
    }
}
