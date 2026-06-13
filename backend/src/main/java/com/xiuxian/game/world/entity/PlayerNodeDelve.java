package com.xiuxian.game.world.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("player_node_delve")
public class PlayerNodeDelve {
    @TableId
    private Long id;
    private Long playerId;
    private Long nodeId;
    private Integer currentDepth;
    private Integer maxDepth;
    private String status;
    private Integer riskPercent;
    private Integer yieldPercent;
    private String pendingHaulJson;
    private String stateJson;
    /**
     * 当前待决策的复杂事件模板ID；非空表示探幽挂起，必须先决策才能继续深入/收手。
     * 必须用 ALWAYS 策略：决策后要把它清成 null（解除挂起），否则 MyBatis-Plus 默认 NOT_NULL
     * 策略会跳过 null 字段，导致挂起永不解除、复杂事件反复出现、深度越界。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long pendingEventId;
    /** 待决策事件的选项快照（防模板变更），JSON 数组。同样需 ALWAYS 以便清空。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String pendingEventChoicesJson;
    private LocalDateTime startedAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;
    /** 本次探幽会话随机种子（startDelve 时生成，保证刷新不重 roll 词条/岔路）。 */
    private Long sessionSeed;
    /** 本层已选岔路：SAFE/RISK/EVENT；为空表示未选路。需 ALWAYS 以便逐层清空重选。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String currentRoute;
    /** 本次探幽已选词条标记数组（code@depth），仅会话内生效，收手/过期清空。需 ALWAYS。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String boonsJson;
}
