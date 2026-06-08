package com.xiuxian.game.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.world.entity.MapNodeResourceTag;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MapNodeResourceTagMapper extends BaseMapper<MapNodeResourceTag> {

    /**
     * 按地图节点 ID 查询资源标签（按 ordinal 保序）。
     */
    @Select("""
            SELECT tag
            FROM map_node_resource_tag
            WHERE map_node_id = #{mapNodeId}
            ORDER BY ordinal ASC
            """)
    List<String> selectTagsByMapNode(@Param("mapNodeId") Long mapNodeId);
}
