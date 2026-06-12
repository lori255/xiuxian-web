package com.xiuxian.game.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.admin.entity.ConfigVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ConfigVersionMapper extends BaseMapper<ConfigVersion> {

    @Select("""
            SELECT COALESCE(MAX(version_number), 0)
            FROM config_version
            WHERE config_type = #{configType}
              AND config_code = #{configCode}
            """)
    int getLatestVersionNumber(
            @Param("configType") String configType,
            @Param("configCode") String configCode
    );
}
