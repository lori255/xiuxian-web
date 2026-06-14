package com.xiuxian.game.auction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiuxian.game.auction.entity.AuctionLot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import java.time.LocalDateTime;

@Mapper
public interface AuctionLotMapper extends BaseMapper<AuctionLot> {

    /**
     * CAS 条件更新拍品状态为已结算，仅当当前状态为 BIDDING 时成功。
     * 用于防止并发重复结算同一拍品。
     *
     * @param id 拍品ID
     * @param settledAt 结算时间
     * @return 影响行数，1=成功，0=已被其他事务结算或状态不匹配
     */
    @Update("UPDATE auction_lot SET status='SETTLED', settled_at=#{settledAt} WHERE id=#{id} AND status='BIDDING'")
    int markSettledIfBidding(@Param("id") Long id, @Param("settledAt") LocalDateTime settledAt);
}
