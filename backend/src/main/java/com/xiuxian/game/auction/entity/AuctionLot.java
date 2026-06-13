package com.xiuxian.game.auction.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("auction_lot")
public class AuctionLot {
    @TableId
    private Long id;
    private String weekKey;
    private Long itemTemplateId;
    private Integer quantity;
    private Integer startPrice;
    /** 当前最高出价；无人出价时为 null。需 ALWAYS 以便流拍/重置时写回。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer currentBid;
    /** 当前领先者；无人出价时为 null。需 ALWAYS。 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long currentBidderId;
    private LocalDateTime previewAt;
    private LocalDateTime endsAt;
    private String status;          // PREVIEW/BIDDING/SETTLED/PASSED
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime settledAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
