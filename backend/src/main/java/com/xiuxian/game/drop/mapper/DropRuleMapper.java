package com.xiuxian.game.drop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.drop.entity.DropRule;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DropRuleMapper extends BaseMapper<DropRule> {

    @Select("""
            SELECT *
            FROM drop_rule
            WHERE owner_type = #{ownerType}
              AND owner_id = #{ownerId}
              AND enabled = 1
            ORDER BY priority, id
            """)
    List<DropRule> selectEnabledRulesByOwner(@Param("ownerType") String ownerType, @Param("ownerId") Long ownerId);

    @Select("""
            SELECT *
            FROM drop_rule
            WHERE owner_type = #{ownerType}
              AND owner_id = #{ownerId}
              AND drop_channel = #{dropChannel}
              AND enabled = 1
            ORDER BY priority, id
            """)
    List<DropRule> selectEnabledRulesByOwnerAndChannel(
            @Param("ownerType") String ownerType,
            @Param("ownerId") Long ownerId,
            @Param("dropChannel") String dropChannel
    );

    @Select("""
            SELECT COUNT(1)
            FROM drop_rule
            WHERE owner_type = #{ownerType}
              AND owner_id = #{ownerId}
              AND enabled = 1
            """)
    int countEnabledRulesByOwner(@Param("ownerType") String ownerType, @Param("ownerId") Long ownerId);

    @Select("""
            SELECT COUNT(1)
            FROM drop_rule
            WHERE owner_type = #{ownerType}
              AND owner_id = #{ownerId}
              AND drop_channel = #{dropChannel}
              AND enabled = 1
            """)
    int countEnabledRulesByOwnerAndChannel(
            @Param("ownerType") String ownerType,
            @Param("ownerId") Long ownerId,
            @Param("dropChannel") String dropChannel
    );
}
