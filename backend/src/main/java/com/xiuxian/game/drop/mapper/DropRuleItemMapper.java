package com.xiuxian.game.drop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.drop.entity.DropRuleItem;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DropRuleItemMapper extends BaseMapper<DropRuleItem> {

    @Select("""
            SELECT *
            FROM drop_rule_item
            WHERE drop_rule_id = #{dropRuleId}
              AND enabled = 1
            ORDER BY priority, id
            """)
    List<DropRuleItem> selectEnabledItemsByRuleId(@Param("dropRuleId") Long dropRuleId);

    @Select("""
            SELECT
                dr.id AS ruleId,
                dr.owner_id AS ownerId,
                COALESCE(dr.owner_code, npc.code) AS ownerCode,
                COALESCE(npc.name, dr.name) AS ownerName,
                dri.target_code AS targetCode,
                dri.probability AS probability,
                dri.quantity_min AS quantityMin,
                dri.quantity_max AS quantityMax
            FROM drop_rule_item dri
            JOIN drop_rule dr ON dr.id = dri.drop_rule_id
            JOIN item_template it ON it.code = dri.target_code AND it.enabled = 1
            LEFT JOIN npc_template npc ON npc.id = dr.owner_id
            WHERE dr.owner_type = 'NPC'
              AND dr.enabled = 1
              AND dri.enabled = 1
              AND dri.target_type = 'ITEM'
              AND dri.target_code = #{itemCode}
            ORDER BY dr.priority, dri.priority, dr.id, dri.id
            """)
    List<NpcItemDropSourceRow> selectEnabledNpcItemSourcesByItemCode(@Param("itemCode") String itemCode);

    @Select("""
            SELECT
                dr.id AS ruleId,
                dr.owner_id AS ownerId,
                COALESCE(dr.owner_code, node.code) AS ownerCode,
                COALESCE(node.name, dr.name) AS ownerName,
                dr.drop_channel AS dropChannel,
                dri.target_code AS targetCode,
                it.name AS targetName,
                dri.quantity_min AS quantityMin,
                dri.quantity_max AS quantityMax,
                dri.weight AS weight
            FROM drop_rule_item dri
            JOIN drop_rule dr ON dr.id = dri.drop_rule_id
            JOIN item_template it ON it.code = dri.target_code AND it.enabled = 1
            LEFT JOIN map_node node ON node.id = dr.owner_id
            WHERE dr.owner_type = 'MAP_NODE'
              AND dr.enabled = 1
              AND dri.enabled = 1
              AND dri.target_type = 'ITEM'
              AND dri.target_code = #{itemCode}
            ORDER BY dr.priority, dri.weight DESC, dri.priority, dr.id, dri.id
            """)
    List<MapNodeItemDropSourceRow> selectEnabledMapNodeItemSourcesByItemCode(@Param("itemCode") String itemCode);

    record NpcItemDropSourceRow(
            Long ruleId,
            Long ownerId,
            String ownerCode,
            String ownerName,
            String targetCode,
            BigDecimal probability,
            Integer quantityMin,
            Integer quantityMax
    ) {}

    record MapNodeItemDropSourceRow(
            Long ruleId,
            Long ownerId,
            String ownerCode,
            String ownerName,
            String dropChannel,
            String targetCode,
            String targetName,
            Integer quantityMin,
            Integer quantityMax,
            Integer weight
    ) {}
}
