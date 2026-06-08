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
     * 按 NPC 模板 ID 查询其技能（JOIN skill 表，按 ordinal 保序）。
     * 直接返回 Skill 对象列表供 BattleService 使用。
     */
    @Select("""
            SELECT s.*
            FROM npc_skill ns
            JOIN skill s ON ns.skill_id = s.id
            WHERE ns.npc_template_id = #{npcTemplateId}
            ORDER BY ns.ordinal ASC
            """)
    List<Skill> selectSkillsByNpc(@Param("npcTemplateId") Long npcTemplateId);
}
