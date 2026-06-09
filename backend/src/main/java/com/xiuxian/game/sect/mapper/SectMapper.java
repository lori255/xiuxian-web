package com.xiuxian.game.sect.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.sect.entity.Sect;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SectMapper extends BaseMapper<Sect> {

    @Update("""
            UPDATE sect
            SET fund = fund + #{amount},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{sectId}
            """)
    int addFund(@Param("sectId") Long sectId, @Param("amount") long amount);

    @Update("""
            UPDATE sect
            SET level = level + 1,
                fund = fund - #{cost},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{sectId}
              AND level = #{currentLevel}
              AND level < #{maxLevel}
              AND fund >= #{cost}
            """)
    int upgrade(
            @Param("sectId") Long sectId,
            @Param("currentLevel") int currentLevel,
            @Param("maxLevel") int maxLevel,
            @Param("cost") long cost
    );
}
