package com.xiuxian.game.social.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiuxian.game.battle.mapper.BattleRecordMapper;
import com.xiuxian.game.battle.model.BattleRecord;
import com.xiuxian.game.exploration.dto.PlayerIntelResponse;
import com.xiuxian.game.exploration.service.PlayerIntelService;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.market.entity.MarketListing;
import com.xiuxian.game.market.mapper.MarketListingMapper;
import com.xiuxian.game.meta.service.DisplayNameService;
import com.xiuxian.game.social.dto.SocialCardResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SocialCardService {

    private final PlayerIntelService playerIntelService;
    private final BattleRecordMapper battleRecordMapper;
    private final MarketListingMapper marketListingMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final DisplayNameService displayNameService;
    private final ObjectMapper objectMapper;

    public SocialCardService(
            PlayerIntelService playerIntelService,
            BattleRecordMapper battleRecordMapper,
            MarketListingMapper marketListingMapper,
            ItemTemplateMapper itemTemplateMapper,
            DisplayNameService displayNameService,
            ObjectMapper objectMapper
    ) {
        this.playerIntelService = playerIntelService;
        this.battleRecordMapper = battleRecordMapper;
        this.marketListingMapper = marketListingMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.displayNameService = displayNameService;
        this.objectMapper = objectMapper;
    }

    public List<SocialCardResponse> cards(Long playerId) {
        List<SocialCardResponse> cards = new ArrayList<>();
        appendIntelCards(playerId, cards);
        appendAssistCards(playerId, cards);
        appendAuctionSuggestionCards(cards);
        return cards.stream()
                .sorted(Comparator.comparing(SocialCardResponse::createdAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .limit(20)
                .toList();
    }

    private void appendIntelCards(Long playerId, List<SocialCardResponse> cards) {
        for (PlayerIntelResponse intel : playerIntelService.recent(playerId, 6)) {
            cards.add(new SocialCardResponse(
                    "intel:" + intel.id(),
                    "SECT",
                    "INTEL",
                    "情报卡",
                    intel.title(),
                    intel.summary(),
                    intel.sourceType(),
                    intel.sourceId(),
                    intel.sourceName(),
                    intel.routeTarget(),
                    List.of(intel.intelTypeName(), intel.sourceTypeName()),
                    List.of("分享宗门", "前往"),
                    intel.createdAt()
            ));
        }
    }

    private void appendAssistCards(Long playerId, List<SocialCardResponse> cards) {
        battleRecordMapper.selectList(new LambdaQueryWrapper<BattleRecord>()
                        .eq(BattleRecord::getAttackerId, playerId)
                        .and(wrapper -> wrapper.isNull(BattleRecord::getWinnerId)
                                .or()
                                .ne(BattleRecord::getWinnerId, playerId))
                        .orderByDesc(BattleRecord::getCreatedAt)
                        .last("LIMIT 3"))
                .forEach(record -> cards.add(new SocialCardResponse(
                        "assist:" + record.getId(),
                        "SECT",
                        "ASSIST",
                        "求援卡",
                        "斗法失利，申请同门护持",
                        battleSummary(record.getBattleLogJson()),
                        "BATTLE",
                        String.valueOf(record.getId()),
                        displayNameService.sourceLabel("BATTLE", String.valueOf(record.getId())),
                        "/sect",
                        List.of("战斗求援", "宗门"),
                        List.of("进入宗门", "重新备战"),
                        record.getCreatedAt()
                )));
    }

    private void appendAuctionSuggestionCards(List<SocialCardResponse> cards) {
        List<MarketListing> listings = marketListingMapper.selectList(new LambdaQueryWrapper<MarketListing>()
                .eq(MarketListing::getStatus, "LISTED")
                .orderByDesc(MarketListing::getUnitPrice)
                .last("LIMIT 5"));

        if (listings.isEmpty()) {
            return;
        }

        // 批量加载物品模板，避免 N+1 查询（虽然只有5条，但保持一致性）
        Set<Long> templateIds = listings.stream()
                .map(MarketListing::getItemTemplateId)
                .collect(Collectors.toSet());

        Map<Long, ItemTemplate> templateMap = itemTemplateMapper.selectBatchIds(templateIds).stream()
                .collect(Collectors.toMap(ItemTemplate::getId, t -> t));

        listings.forEach(listing -> {
            ItemTemplate item = templateMap.get(listing.getItemTemplateId());
            String itemName = item == null ? "未知物品" : item.getName();
            String rarity = item == null ? "普通" : rarityName(item.getRarity());
            cards.add(new SocialCardResponse(
                    "auction-suggest:" + listing.getId(),
                    "AUCTION",
                    "AUCTION",
                    "竞拍建议",
                    itemName + " 可关注行情",
                    "当前坊市单价 " + listing.getUnitPrice() + "，数量 " + listing.getQuantity() + "，可作为后续竞拍参考。",
                    "MARKET_LISTING",
                    String.valueOf(listing.getId()),
                    itemName,
                    "/market",
                    List.of(rarity, "坊市行情"),
                    List.of("查看坊市", "建议竞拍"),
                    listing.getListedAt() == null ? LocalDateTime.now() : listing.getListedAt()
            ));
        });
    }

    private String battleSummary(String battleLogJson) {
        if (battleLogJson == null || battleLogJson.isBlank()) {
            return "战报已记录，可进入宗门请求援助。";
        }
        try {
            JsonNode root = objectMapper.readTree(battleLogJson);
            if (root.isArray() && !root.isEmpty()) {
                return root.get(root.size() - 1).asText("战报已记录，可进入宗门请求援助。");
            }
        } catch (Exception ignored) {
            return "战报已记录，可进入宗门请求援助。";
        }
        return "战报已记录，可进入宗门请求援助。";
    }

    private String rarityName(String rarity) {
        return switch (rarity == null ? "" : rarity) {
            case "UNCOMMON" -> "精良";
            case "RARE" -> "稀有";
            case "EPIC" -> "史诗";
            case "LEGENDARY" -> "传说";
            default -> "普通";
        };
    }
}
