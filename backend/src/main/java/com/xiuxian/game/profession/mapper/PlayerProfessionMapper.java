package com.xiuxian.game.profession.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.profession.entity.PlayerProfession;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerProfessionMapper extends BaseMapper<PlayerProfession> {

    @Insert("""
            INSERT INTO player_profession (id, player_id, profession_code, level, exp, selected)
            VALUES (#{id}, #{playerId}, #{professionCode}, 1, 0, 0)
            ON DUPLICATE KEY UPDATE
                updated_at = CURRENT_TIMESTAMP
            """)
    int upsertInitial(
            @Param("id") Long id,
            @Param("playerId") Long playerId,
            @Param("professionCode") String professionCode
    );

    @Insert("""
            INSERT INTO player_profession (id, player_id, profession_code, level, exp, selected)
            VALUES (#{id}, #{playerId}, #{professionCode}, 1, 0, 1)
            ON DUPLICATE KEY UPDATE
                selected = 1,
                updated_at = CURRENT_TIMESTAMP
            """)
    int upsertSelected(
            @Param("id") Long id,
            @Param("playerId") Long playerId,
            @Param("professionCode") String professionCode
    );

    @Update("""
            UPDATE player_profession
            SET exp = exp + #{exp},
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND profession_code = #{professionCode}
            """)
    int addExp(
            @Param("playerId") Long playerId,
            @Param("professionCode") String professionCode,
            @Param("exp") long exp
    );

    @Update("""
            UPDATE player_profession
            SET level = #{level},
                exp = #{exp},
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
              AND profession_code = #{professionCode}
            """)
    int updateProgress(
            @Param("playerId") Long playerId,
            @Param("professionCode") String professionCode,
            @Param("level") int level,
            @Param("exp") long exp
    );
}
