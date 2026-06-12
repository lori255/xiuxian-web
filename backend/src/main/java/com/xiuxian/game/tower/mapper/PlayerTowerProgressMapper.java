package com.xiuxian.game.tower.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.tower.entity.PlayerTowerProgress;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PlayerTowerProgressMapper extends BaseMapper<PlayerTowerProgress> {

    @Select("""
            SELECT *
            FROM player_tower_progress
            WHERE week_key = #{weekKey}
              AND highest_floor > 0
            ORDER BY highest_floor DESC, updated_at ASC
            LIMIT #{limit}
            """)
    List<PlayerTowerProgress> topByWeek(String weekKey, int limit);
}
