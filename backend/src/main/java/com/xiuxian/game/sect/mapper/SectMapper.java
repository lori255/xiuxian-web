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
}
