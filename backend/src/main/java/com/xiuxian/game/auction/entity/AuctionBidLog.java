package com.xiuxian.game.auction.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("auction_bid_log")
public class AuctionBidLog {
    @TableId
    private Long id;
    private Long lotId;
    private Long playerId;
    private Integer bidAmount;
    private LocalDateTime createdAt;
}
