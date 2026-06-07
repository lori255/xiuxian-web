package com.xiuxian.game.meta.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.meta.entity.GameConfig;
import com.xiuxian.game.meta.mapper.GameConfigMapper;
import org.springframework.stereotype.Service;

@Service
public class GameConfigService {

    private final GameConfigMapper gameConfigMapper;

    public GameConfigService(GameConfigMapper gameConfigMapper) {
        this.gameConfigMapper = gameConfigMapper;
    }

    public String requiredValue(String key) {
        GameConfig config = gameConfigMapper.selectOne(new LambdaQueryWrapper<GameConfig>()
                .eq(GameConfig::getConfigKey, key)
                .eq(GameConfig::getEnabled, 1)
                .last("LIMIT 1"));
        if (config == null || config.getConfigValue() == null || config.getConfigValue().isBlank()) {
            throw new BusinessException("系统配置缺失：" + key);
        }
        return config.getConfigValue();
    }

    public int requiredPositiveInt(String key) {
        String value = requiredValue(key);
        try {
            int parsed = Integer.parseInt(value);
            if (parsed <= 0) {
                throw new NumberFormatException("not positive");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new BusinessException("系统配置非法：" + key);
        }
    }
}
