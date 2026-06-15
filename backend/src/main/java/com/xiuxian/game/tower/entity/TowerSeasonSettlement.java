package com.xiuxian.game.tower.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 试炼塔周排名结算账本：每 week_key 仅一行，作为幂等键防重复发奖。 */
@Data
@TableName("tower_season_settlement")
public class TowerSeasonSettlement {
    @TableId
    private Long id;
    private String weekKey;
    private Integer settledCount;
    private LocalDateTime settledAt;
    private LocalDateTime createdAt;
}
