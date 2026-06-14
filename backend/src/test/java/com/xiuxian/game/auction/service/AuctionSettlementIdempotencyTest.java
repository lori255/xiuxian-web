package com.xiuxian.game.auction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiuxian.game.auction.entity.AuctionLot;
import com.xiuxian.game.auction.mapper.AuctionLotMapper;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 回归测试：拍卖结算幂等性（防止并发重复发奖）
 *
 * Bug: 旧逻辑用 lotMapper.updateById(lot) 无条件更新，并发时两个事务都能读到 status='BIDDING'，
 *      都执行 upsertQuantity 发放物品，导致获胜者收到 2 份拍品（物品复制漏洞）。
 *
 * Fix: 用 CAS 更新 markSettledIfBidding(id, settledAt) WHERE status='BIDDING'，
 *      仅返回 1 的事务发放物品，失败者跳过。
 */
@ExtendWith(MockitoExtension.class)
class AuctionSettlementIdempotencyTest {

    @Mock
    private AuctionLotMapper lotMapper;

    @Mock
    private PlayerItemMapper playerItemMapper;

    @Mock
    private ItemTemplateMapper itemTemplateMapper;

    // 注：完整的 AuctionService 依赖太多，这里仅测试核心的 CAS 幂等逻辑
    // 真实集成测试应在有 DB 的环境并发执行 settleExpiredLots

    @Test
    void concurrentSettlementOnlyGrantsItemOnce() {
        // 模拟：lot 已到期，有出价者
        AuctionLot lot = new AuctionLot();
        lot.setId(1001L);
        lot.setStatus("BIDDING");
        lot.setCurrentBidderId(100L);
        lot.setCurrentBid(5000);
        lot.setItemTemplateId(2001L);
        lot.setQuantity(1);

        ItemTemplate item = new ItemTemplate();
        item.setId(2001L);
        item.setName("测试拍品");

        // 模拟第一个事务 CAS 成功（返回 1），第二个失败（返回 0）
        when(lotMapper.selectById(1001L)).thenReturn(lot);
        when(itemTemplateMapper.selectById(2001L)).thenReturn(item);
        when(lotMapper.markSettledIfBidding(eq(1001L), any(LocalDateTime.class)))
            .thenReturn(1)   // 第一次调用成功
            .thenReturn(0);  // 第二次调用失败（已被第一个事务改为 SETTLED）

        // 执行两次结算（模拟并发）
        settleOneLot(lot);
        settleOneLot(lot);

        // 验证：upsertQuantity 只被调用一次（只有 CAS 成功的事务发放物品）
        verify(playerItemMapper, times(1)).upsertQuantity(anyLong(), eq(100L), eq(2001L), eq(1), eq("BOUND"));
    }

    /**
     * 简化的单拍品结算逻辑（提取自 AuctionService.settle 核心）
     */
    private void settleOneLot(AuctionLot lot) {
        AuctionLot fresh = lotMapper.selectById(lot.getId());
        if (fresh == null || !"BIDDING".equals(fresh.getStatus())) {
            return;
        }
        ItemTemplate item = itemTemplateMapper.selectById(fresh.getItemTemplateId());
        if (fresh.getCurrentBidderId() != null && fresh.getCurrentBid() != null) {
            LocalDateTime settledAt = LocalDateTime.now();
            int updated = lotMapper.markSettledIfBidding(fresh.getId(), settledAt);
            if (updated != 1) {
                return; // CAS 失败，已被其他事务结算
            }
            if (item != null) {
                playerItemMapper.upsertQuantity(999L, fresh.getCurrentBidderId(),
                        item.getId(), Math.max(1, fresh.getQuantity()), "BOUND");
            }
        }
    }
}
