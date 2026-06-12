package com.xiuxian.game.material.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.material.entity.PlayerWeeklyMaterialCounter;
import com.xiuxian.game.material.mapper.PlayerWeeklyMaterialCounterMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.mapper.PlayerMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MaterialCapService {

    public static final String COUNTER_TYPE_AUXILIARY = "AUX_MATERIAL";

    private final PlayerWeeklyMaterialCounterMapper counterMapper;
    private final PlayerMapper playerMapper;
    private final GameConfigService gameConfigService;
    private final Clock clock;

    public MaterialCapService(
            PlayerWeeklyMaterialCounterMapper counterMapper,
            PlayerMapper playerMapper,
            GameConfigService gameConfigService,
            Clock clock
    ) {
        this.counterMapper = counterMapper;
        this.playerMapper = playerMapper;
        this.gameConfigService = gameConfigService;
        this.clock = clock;
    }

    @Transactional
    public MaterialCapResult tryGrantAuxiliary(Long playerId, int requestedCount) {
        if (requestedCount <= 0) {
            return new MaterialCapResult(currentWeekKey(), 0, 0, 0, List.of());
        }
        String weekKey = currentWeekKey();
        int cap = Math.max(0, gameConfigService.intValue("material.weekly_auxiliary_cap", 20));
        int convertStone = Math.max(0, gameConfigService.intValue("material.auxiliary_overcap_spirit_stone", 25));
        PlayerWeeklyMaterialCounter counter = findCounter(playerId, weekKey);
        int current = counter == null || counter.getCount() == null ? 0 : Math.max(0, counter.getCount());
        int remaining = Math.max(0, cap - current);
        int granted = Math.min(requestedCount, remaining);
        int converted = requestedCount - granted;
        long spiritStone = (long) converted * convertStone;

        if (counter == null) {
            counter = new PlayerWeeklyMaterialCounter();
            counter.setId(IdWorker.getId());
            counter.setPlayerId(playerId);
            counter.setWeekKey(weekKey);
            counter.setCounterType(COUNTER_TYPE_AUXILIARY);
            counter.setCount(granted);
            counterMapper.insert(counter);
        } else if (granted > 0) {
            counter.setCount(current + granted);
            counterMapper.updateById(counter);
        }

        List<String> messages = new ArrayList<>();
        if (granted > 0) {
            messages.add("获得灵纹辅料 x" + granted);
        }
        if (spiritStone > 0) {
            int updated = playerMapper.addRewardStats(playerId, 0L, spiritStone);
            if (updated != 1) {
                throw new BusinessException("辅料超限折算灵石失败");
            }
            messages.add("本周灵纹收集已达上限，" + converted + " 份辅料折为灵石 " + spiritStone);
        }
        return new MaterialCapResult(weekKey, granted, converted, spiritStone, List.copyOf(messages));
    }

    public String currentWeekKey() {
        LocalDate today = LocalDate.now(clock);
        WeekFields fields = WeekFields.ISO;
        int year = today.get(fields.weekBasedYear());
        int week = today.get(fields.weekOfWeekBasedYear());
        return "%04d-W%02d".formatted(year, week);
    }

    private PlayerWeeklyMaterialCounter findCounter(Long playerId, String weekKey) {
        return counterMapper.selectOne(new LambdaQueryWrapper<PlayerWeeklyMaterialCounter>()
                .eq(PlayerWeeklyMaterialCounter::getPlayerId, playerId)
                .eq(PlayerWeeklyMaterialCounter::getWeekKey, weekKey)
                .eq(PlayerWeeklyMaterialCounter::getCounterType, COUNTER_TYPE_AUXILIARY)
                .last("LIMIT 1"));
    }
}
