package com.xiuxian.game.npc.service;

import com.xiuxian.game.battle.model.BattleFighter;
import com.xiuxian.game.player.entity.Skill;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NpcDecisionService {

    public Skill chooseSkill(BattleFighter self, BattleFighter enemy, List<Skill> skills) {
        if (skills.isEmpty()) {
            return null;
        }
        if (self.hp() * 100 / Math.max(1, self.maxHp()) < 35) {
            return skills.stream()
                    .filter(skill -> "SUPPORT".equals(skill.getType()))
                    .findFirst()
                    .orElseGet(() -> strongestAttack(skills));
        }
        if (!enemy.buffs().isEmpty()) {
            return skills.stream()
                    .filter(skill -> "CONTROL".equals(skill.getType()) || "THUNDER".equals(skill.getElement()))
                    .findFirst()
                    .orElseGet(() -> strongestAttack(skills));
        }
        return strongestAttack(skills);
    }

    private Skill strongestAttack(List<Skill> skills) {
        return skills.stream()
                .filter(skill -> !"DEFENSE".equals(skill.getType()))
                .max(Comparator.comparingInt(skill -> Math.max(0, skill.getDamage())))
                .orElse(skills.get(0));
    }
}
