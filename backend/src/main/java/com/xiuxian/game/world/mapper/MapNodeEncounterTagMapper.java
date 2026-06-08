package com.xiuxian.game.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.world.entity.MapNodeEncounterTag;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MapNodeEncounterTagMapper extends BaseMapper<MapNodeEncounterTag> {

    /**
     * 按地图节点 ID 查询遭遇标签（按 ordinal 保序）。
     */
    @Select("""
            SELECT tag
            FROM map_node_encounter_tag
            WHERE map_node_id = #{mapNodeId}
            ORDER BY ordinal ASC
            """)
    List<String> selectTagsByMapNode(@Param("mapNodeId") Long mapNodeId);
}
