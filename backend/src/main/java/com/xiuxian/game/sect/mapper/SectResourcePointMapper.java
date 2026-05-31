package com.xiuxian.game.sect.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.sect.entity.SectResourcePoint;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SectResourcePointMapper extends BaseMapper<SectResourcePoint> {

    @Update("""
            UPDATE sect_resource_point
            SET last_reported_at = #{reportedAt},
                report_count = report_count + 1,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int markReported(@Param("id") Long id, @Param("reportedAt") LocalDateTime reportedAt);
}
