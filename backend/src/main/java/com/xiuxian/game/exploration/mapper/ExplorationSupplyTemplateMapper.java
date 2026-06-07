package com.xiuxian.game.exploration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.exploration.entity.ExplorationSupplyTemplate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ExplorationSupplyTemplateMapper extends BaseMapper<ExplorationSupplyTemplate> {

    @Select("""
            SELECT supply.*, item.code AS item_code, item.name AS item_name
            FROM exploration_supply_template supply
            JOIN item_template item ON item.id = supply.item_template_id
            WHERE supply.enabled = 1
              AND item.enabled = 1
            ORDER BY supply.sort_order, supply.id
            """)
    List<ExplorationSupplyTemplate> selectEnabledWithItem();
}
