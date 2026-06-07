package com.xiuxian.game.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.world.entity.MapNodeItemDrop;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MapNodeItemDropMapper extends BaseMapper<MapNodeItemDrop> {

    @Select("""
            SELECT d.*, i.code AS item_code, i.name AS item_name
            FROM map_node_item_drop d
            JOIN item_template i ON i.id = d.item_template_id
            WHERE d.map_node_id = #{nodeId}
              AND d.enabled = 1
              AND i.enabled = 1
            ORDER BY d.weight DESC, d.id
            """)
    List<MapNodeItemDrop> selectEnabledDropsByNodeId(@Param("nodeId") Long nodeId);

    @Select("""
            SELECT d.*, i.code AS item_code, i.name AS item_name, n.name AS node_name
            FROM map_node_item_drop d
            JOIN item_template i ON i.id = d.item_template_id
            JOIN map_node n ON n.id = d.map_node_id
            WHERE d.enabled = 1
              AND i.enabled = 1
              AND n.enabled = 1
            ORDER BY n.sort_order, d.weight DESC, d.id
            """)
    List<MapNodeItemDrop> selectEnabledDropsWithNode();
}
