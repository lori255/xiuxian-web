package com.xiuxian.game.spiritroot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeConfig;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SpiritRootChangeConfigMapper extends BaseMapper<SpiritRootChangeConfig> {

    @Select("""
            SELECT *
            FROM spirit_root_change_config
            WHERE enabled = 1
            ORDER BY sort_order, id
            """)
    List<SpiritRootChangeConfig> selectEnabledConfigs();
}
