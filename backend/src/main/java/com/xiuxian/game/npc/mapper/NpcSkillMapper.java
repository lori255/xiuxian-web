package com.xiuxian.game.npc.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.npc.entity.NpcSkill;
import com.xiuxian.game.player.entity.Skill;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface NpcSkillMapper extends BaseMapper<NpcSkill> {

    /**
     * 按 NPC 模板 ID 查询其配置的技能（按 ordinal 保序）。
     * 顺序很重要：BattleService 的技能 fallback 依赖数组原始顺序。
     */
    @Select("""
            SELECT id, npc_template_id, skill_id, ordinal, created_at, updated_at
            FROM npc_skill
            WHERE npc_template_id = #{npcTemplateId}
            ORDER BY ordinal ASC
            """)
    List<NpcSkill> selectByNpcTemplateId(@Param("npcTemplateId") Long npcTemplateId);

    /**
     * 按 NPC 模板 ID 查询其技能。
     * 结果包含：
     * 1. npc_skill 中显式配置的技能；
     * 2. availability_scope 为 NPC_SHARED / GLOBAL_SHARED 的公共技能。
     * 显式配置技能始终排在前面，公共技能排在后面，避免公共兜底技抢占模板专属招式。
     */
    @Select("""
            SELECT s.*
            FROM skill s
            LEFT JOIN npc_skill ns
              ON ns.skill_id = s.id
             AND ns.npc_template_id = #{npcTemplateId}
            WHERE ns.id IS NOT NULL
               OR s.availability_scope IN ('NPC_SHARED', 'GLOBAL_SHARED')
            ORDER BY CASE WHEN ns.id IS NULL THEN 1 ELSE 0 END ASC,
                     COALESCE(ns.ordinal, 2147483647) ASC,
                     s.id ASC
            """)
    List<Skill> selectSkillsByNpc(@Param("npcTemplateId") Long npcTemplateId);
}
