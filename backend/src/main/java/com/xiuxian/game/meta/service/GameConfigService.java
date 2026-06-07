package com.xiuxian.game.meta.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.entity.GameConfig;
import com.xiuxian.game.meta.mapper.GameConfigMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * 统一的游戏调参读取入口。所有可由运营/GM 后台调整的玩法数值都以键值形式存放在 game_config 表，
 * 通过本服务按类型读取。读取走 60 秒 TTL 缓存以避免热路径频繁查库；GM 后台改动后可调用
 * {@link #invalidate()} 立即失效。
 */
@Service
public class GameConfigService {

    private static final long CACHE_MILLIS = 60_000L;

    private final GameConfigMapper gameConfigMapper;
    private volatile Map<String, String> cachedValues = Map.of();
    private volatile long cachedAtMillis = 0L;

    public GameConfigService(GameConfigMapper gameConfigMapper) {
        this.gameConfigMapper = gameConfigMapper;
    }

    /** 清空缓存，下一次读取会重新查库。供 GM 后台修改配置后调用。 */
    public void invalidate() {
        cachedAtMillis = 0L;
    }

    private Map<String, String> snapshot() {
        long now = System.currentTimeMillis();
        Map<String, String> current = cachedValues;
        if (cachedAtMillis != 0L && now - cachedAtMillis < CACHE_MILLIS) {
            return current;
        }
        List<GameConfig> configs = gameConfigMapper.selectList(new LambdaQueryWrapper<GameConfig>()
                .eq(GameConfig::getEnabled, 1));
        Map<String, String> map = new HashMap<>();
        for (GameConfig config : configs) {
            if (config.getConfigValue() != null) {
                map.put(config.getConfigKey(), config.getConfigValue());
            }
        }
        cachedValues = map;
        cachedAtMillis = now;
        return map;
    }

    public String requiredValue(String key) {
        String value = snapshot().get(key);
        if (value == null || value.isBlank()) {
            throw new BusinessException("系统配置缺失：" + key);
        }
        return value;
    }

    public String value(String key, String defaultValue) {
        String value = snapshot().get(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public int requiredInt(String key) {
        String value = requiredValue(key);
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new BusinessException("系统配置非法：" + key);
        }
    }

    public int requiredPositiveInt(String key) {
        int parsed = requiredInt(key);
        if (parsed <= 0) {
            throw new BusinessException("系统配置非法：" + key);
        }
        return parsed;
    }

    public int intValue(String key, int defaultValue) {
        String value = snapshot().get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new BusinessException("系统配置非法：" + key);
        }
    }

    public long requiredLong(String key) {
        String value = requiredValue(key);
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException exception) {
            throw new BusinessException("系统配置非法：" + key);
        }
    }

    public double requiredDouble(String key) {
        String value = requiredValue(key);
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            throw new BusinessException("系统配置非法：" + key);
        }
    }

    public double doubleValue(String key, double defaultValue) {
        String value = snapshot().get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            throw new BusinessException("系统配置非法：" + key);
        }
    }

    /** 解析逗号分隔的整数列表，如 "100,70,50,30,30"。 */
    public List<Integer> requiredIntList(String key) {
        String value = requiredValue(key);
        List<Integer> result = new ArrayList<>();
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                result.add(Integer.parseInt(trimmed));
            } catch (NumberFormatException exception) {
                throw new BusinessException("系统配置非法：" + key);
            }
        }
        if (result.isEmpty()) {
            throw new BusinessException("系统配置缺失：" + key);
        }
        return result;
    }
}
