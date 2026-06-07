package com.xiuxian.game.cultivation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.cultivation.entity.BreakthroughRequirement;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BreakthroughRequirementMapper extends BaseMapper<BreakthroughRequirement> {

    @Select("""
            SELECT requirement.*, item.code AS item_code
            FROM breakthrough_requirement requirement
            JOIN item_template item ON item.id = requirement.item_template_id
            WHERE requirement.source_realm = #{sourceRealm}
              AND requirement.enabled = 1
              AND item.enabled = 1
            ORDER BY requirement.sort_order, requirement.id
            """)
    List<BreakthroughRequirement> selectEnabledBySourceRealm(@Param("sourceRealm") String sourceRealm);
}
