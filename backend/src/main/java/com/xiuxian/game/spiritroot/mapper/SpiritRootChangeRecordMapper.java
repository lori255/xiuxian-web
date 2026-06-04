package com.xiuxian.game.spiritroot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SpiritRootChangeRecordMapper extends BaseMapper<SpiritRootChangeRecord> {

    @Select("""
            SELECT *
            FROM spirit_root_change_record
            WHERE player_id = #{playerId}
              AND status = 'SUCCESS'
            ORDER BY created_at DESC
            LIMIT 1
            """)
    SpiritRootChangeRecord latestSuccess(@Param("playerId") Long playerId);
}
