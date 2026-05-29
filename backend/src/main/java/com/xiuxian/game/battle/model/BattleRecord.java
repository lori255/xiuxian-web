package com.xiuxian.game.battle.model;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("battle_record")
public class BattleRecord {
    @TableId
    private Long id;
    private Long attackerId;
    private Long defenderId;
    private Long defenderNpcTemplateId;
    private Long winnerId;
    private String battleType;
    private String battleLogJson;
    private LocalDateTime createdAt;
}
