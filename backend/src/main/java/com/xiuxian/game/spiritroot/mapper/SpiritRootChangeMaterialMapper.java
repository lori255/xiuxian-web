package com.xiuxian.game.spiritroot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.spiritroot.entity.SpiritRootChangeMaterial;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SpiritRootChangeMaterialMapper extends BaseMapper<SpiritRootChangeMaterial> {

    @Select("""
            <script>
            SELECT material.*, item.code AS item_code
            FROM spirit_root_change_material material
            JOIN item_template item ON item.id = material.item_template_id
            WHERE material.enabled = 1
              AND item.enabled = 1
              AND material.change_config_id IN
              <foreach collection="configIds" item="configId" open="(" separator="," close=")">
                #{configId}
              </foreach>
            ORDER BY material.change_config_id, material.sort_order, material.id
            </script>
            """)
    List<SpiritRootChangeMaterial> selectEnabledByConfigIds(@Param("configIds") List<Long> configIds);
}
