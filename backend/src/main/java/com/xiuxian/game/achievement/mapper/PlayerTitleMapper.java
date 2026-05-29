package com.xiuxian.game.achievement.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.achievement.entity.PlayerTitle;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PlayerTitleMapper extends BaseMapper<PlayerTitle> {

    @Insert("""
            INSERT INTO player_title (id, player_id, title_code, equipped, acquired_at)
            VALUES (#{id}, #{playerId}, #{titleCode}, #{equipped}, #{acquiredAt})
            ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP
            """)
    int grantTitle(
            @Param("id") Long id,
            @Param("playerId") Long playerId,
            @Param("titleCode") String titleCode,
            @Param("equipped") int equipped,
            @Param("acquiredAt") java.time.LocalDateTime acquiredAt
    );

    @Update("""
            UPDATE player_title
            SET equipped = CASE WHEN title_code = #{titleCode} THEN 1 ELSE 0 END,
                updated_at = CURRENT_TIMESTAMP
            WHERE player_id = #{playerId}
            """)
    int equipExclusive(@Param("playerId") Long playerId, @Param("titleCode") String titleCode);
}
