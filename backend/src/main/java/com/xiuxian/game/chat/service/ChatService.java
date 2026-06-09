package com.xiuxian.game.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.xiuxian.game.chat.dto.ChatContactResponse;
import com.xiuxian.game.chat.dto.ChatMessageResponse;
import com.xiuxian.game.chat.entity.ChatMessage;
import com.xiuxian.game.chat.mapper.ChatMessageMapper;
import com.xiuxian.game.common.web.BusinessException;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.meta.service.GameConfigService;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ChatService {

    private final ChatMessageMapper chatMessageMapper;
    private final PlayerMapper playerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final ItemTemplateMapper itemTemplateMapper;
    private final RealtimeEventService realtimeEventService;
    private final SimpMessagingTemplate messagingTemplate;
    private final ChatPresenceService chatPresenceService;
    private final PlayerService playerService;
    private final GameConfigService gameConfigService;

    public ChatService(
            ChatMessageMapper chatMessageMapper,
            PlayerMapper playerMapper,
            PlayerItemMapper playerItemMapper,
            ItemTemplateMapper itemTemplateMapper,
            RealtimeEventService realtimeEventService,
            SimpMessagingTemplate messagingTemplate,
            ChatPresenceService chatPresenceService,
            PlayerService playerService,
            GameConfigService gameConfigService
    ) {
        this.chatMessageMapper = chatMessageMapper;
        this.playerMapper = playerMapper;
        this.playerItemMapper = playerItemMapper;
        this.itemTemplateMapper = itemTemplateMapper;
        this.realtimeEventService = realtimeEventService;
        this.messagingTemplate = messagingTemplate;
        this.chatPresenceService = chatPresenceService;
        this.playerService = playerService;
        this.gameConfigService = gameConfigService;
    }

    public List<ChatMessageResponse> hall(Long playerId, int limit) {
        List<ChatMessage> messages = chatMessageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getChannelType, "HALL")
                .eq(ChatMessage::getDeleted, 0)
                .orderByDesc(ChatMessage::getCreatedAt)
                .last("LIMIT " + safeLimit(limit)));
        return toResponses(playerId, reverseChronological(messages));
    }

    public List<ChatMessageResponse> privateMessages(Long playerId, Long otherPlayerId, int limit) {
        requireExistingPlayer(otherPlayerId, "私聊对象不存在");
        if (playerId.equals(otherPlayerId)) {
            throw new BusinessException("不能和自己私聊");
        }
        List<ChatMessage> messages = chatMessageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getChannelType, "PRIVATE")
                .eq(ChatMessage::getDeleted, 0)
                .and(wrapper -> wrapper
                        .and(pair -> pair.eq(ChatMessage::getSenderPlayerId, playerId).eq(ChatMessage::getReceiverPlayerId, otherPlayerId))
                        .or(pair -> pair.eq(ChatMessage::getSenderPlayerId, otherPlayerId).eq(ChatMessage::getReceiverPlayerId, playerId)))
                .orderByDesc(ChatMessage::getCreatedAt)
                .last("LIMIT " + safeLimit(limit)));
        return toResponses(playerId, reverseChronological(messages));
    }

    public List<ChatContactResponse> contacts(Long playerId, String query) {
        String keyword = query == null ? "" : query.trim();
        LambdaQueryWrapper<Player> wrapper = new LambdaQueryWrapper<Player>()
                .eq(Player::getDeleted, 0)
                .ne(Player::getId, playerId)
                .orderByDesc(Player::getUpdatedAt)
                .last("LIMIT 30");
        if (!keyword.isBlank()) {
            wrapper.and(term -> term.like(Player::getNickname, keyword).or().like(Player::getUsername, keyword));
        }
        return playerMapper.selectList(wrapper).stream()
                .map(player -> toContact(player, "", null, false))
                .toList();
    }

    public List<ChatContactResponse> hallUsers(Long playerId) {
        Set<Long> onlineIds = new HashSet<>(chatPresenceService.onlinePlayerIds());
        onlineIds.add(playerId);
        if (onlineIds.isEmpty()) {
            return List.of();
        }
        return playerMapper.selectBatchIds(onlineIds).stream()
                .filter(player -> player.getDeleted() == null || player.getDeleted() == 0)
                .sorted(Comparator.comparing(Player::getNickname, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(player -> toContact(player, "", null, false))
                .toList();
    }

    public List<ChatContactResponse> conversations(Long playerId, String query) {
        String keyword = query == null ? "" : query.trim();
        if (!keyword.isBlank()) {
            return contacts(playerId, keyword);
        }
        List<ChatMessage> messages = chatMessageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getChannelType, "PRIVATE")
                .eq(ChatMessage::getDeleted, 0)
                .and(wrapper -> wrapper.eq(ChatMessage::getSenderPlayerId, playerId).or().eq(ChatMessage::getReceiverPlayerId, playerId))
                .orderByDesc(ChatMessage::getCreatedAt)
                .last("LIMIT 200"));
        Map<Long, ChatMessage> latestByPlayer = new LinkedHashMap<>();
        for (ChatMessage message : messages) {
            Long otherPlayerId = playerId.equals(message.getSenderPlayerId()) ? message.getReceiverPlayerId() : message.getSenderPlayerId();
            if (otherPlayerId != null) {
                latestByPlayer.putIfAbsent(otherPlayerId, message);
            }
        }
        if (latestByPlayer.isEmpty()) {
            return List.of();
        }
        Map<Long, Player> players = new HashMap<>();
        for (Player player : playerMapper.selectBatchIds(latestByPlayer.keySet())) {
            players.put(player.getId(), player);
        }
        List<ChatContactResponse> responses = new ArrayList<>();
        for (Map.Entry<Long, ChatMessage> entry : latestByPlayer.entrySet()) {
            Player player = players.get(entry.getKey());
            if (player != null && (player.getDeleted() == null || player.getDeleted() == 0)) {
                ChatMessage message = entry.getValue();
                responses.add(toContact(player, lastMessageText(message), message.getCreatedAt(), false));
            }
        }
        return responses;
    }

    @Transactional
    public ChatMessageResponse sendHall(Long playerId, String content) {
        requireExistingPlayer(playerId, "发言人不存在");
        String normalized = normalizeContent(content, true);
        ChatMessage message = newMessage("HALL", playerId, null, normalized, null, 0);
        insert(message);
        ChatMessageResponse response = toResponse(playerId, message, playerMaps(List.of(message)), itemMaps(List.of(message)));
        publishAfterCommit(() -> messagingTemplate.convertAndSend("/topic/chat/hall", response));
        return response;
    }

    @Transactional
    public void broadcastSystem(String content) {
        String normalized = normalizeContent(content, true);
        ChatMessage message = newMessage("HALL", null, null, normalized, null, 0);
        insert(message);
        ChatMessageResponse response = toResponse(null, message, Map.of(), Map.of());
        publishAfterCommit(() -> messagingTemplate.convertAndSend("/topic/chat/hall", response));
    }

    @Transactional
    public ChatMessageResponse sendPrivate(Long senderPlayerId, Long receiverPlayerId, String content, Long giftItemTemplateId, Integer giftQuantity) {
        requireExistingPlayer(senderPlayerId, "发信人不存在");
        Player receiver = requireExistingPlayer(receiverPlayerId, "私聊对象不存在");
        if (senderPlayerId.equals(receiverPlayerId)) {
            throw new BusinessException("不能给自己发送私聊");
        }
        boolean hasGift = giftItemTemplateId != null;
        if (hasGift) {
            playerService.requireNotBusy(senderPlayerId);
        }
        String normalized = normalizeContent(content, !hasGift);
        GiftSnapshot gift = hasGift
                ? transferGift(senderPlayerId, receiver.getId(), giftItemTemplateId, giftQuantity == null ? 1 : giftQuantity)
                : GiftSnapshot.none();
        ChatMessage message = newMessage("PRIVATE", senderPlayerId, receiver.getId(), normalized, gift.itemTemplateId(), gift.quantity());
        insert(message);
        ChatMessageResponse senderResponse = toResponse(senderPlayerId, message, playerMaps(List.of(message)), itemMaps(List.of(message)));
        ChatMessageResponse receiverResponse = toResponse(receiver.getId(), message, playerMaps(List.of(message)), itemMaps(List.of(message)));
        publishAfterCommit(() -> {
            messagingTemplate.convertAndSendToUser(String.valueOf(senderPlayerId), "/queue/chat", senderResponse);
            messagingTemplate.convertAndSendToUser(String.valueOf(receiver.getId()), "/queue/chat", receiverResponse);
        });
        if (hasGift) {
            realtimeEventService.sendToPlayer(senderPlayerId, RealtimeEventService.INVENTORY_UPDATED);
            realtimeEventService.sendToPlayer(receiver.getId(), RealtimeEventService.INVENTORY_UPDATED);
        }
        realtimeEventService.sendToPlayer(receiver.getId(), RealtimeEventService.CHAT_PRIVATE_UPDATED, "chat", "private");
        return senderResponse;
    }

    private GiftSnapshot transferGift(Long senderPlayerId, Long receiverPlayerId, Long itemTemplateId, int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("赠送数量必须大于 0");
        }
        ItemTemplate template = itemTemplateMapper.selectById(itemTemplateId);
        if (template == null || template.getEnabled() == null || template.getEnabled() != 1) {
            throw new BusinessException("赠送物品不存在或不可用");
        }
        PlayerItem owned = playerItemMapper.selectOne(new LambdaQueryWrapper<PlayerItem>()
                .eq(PlayerItem::getPlayerId, senderPlayerId)
                .eq(PlayerItem::getItemTemplateId, itemTemplateId)
                .gt(PlayerItem::getQuantity, 0)
                .last("LIMIT 1"));
        if (owned == null || owned.getQuantity() < quantity) {
            throw new BusinessException(template.getName() + "数量不足");
        }
        int decremented = playerItemMapper.decrementQuantity(owned.getId(), senderPlayerId, quantity);
        if (decremented != 1) {
            throw new BusinessException("赠送物品扣减失败，请重试");
        }
        int added = playerItemMapper.upsertQuantity(IdWorker.getId(), receiverPlayerId, template.getId(), quantity, "BOUND");
        if (added < 1) {
            throw new BusinessException("赠送物品发放失败，请重试");
        }
        return new GiftSnapshot(template.getId(), quantity);
    }

    private ChatMessage newMessage(String channelType, Long senderPlayerId, Long receiverPlayerId, String content, Long giftItemTemplateId, int giftQuantity) {
        ChatMessage message = new ChatMessage();
        message.setId(IdWorker.getId());
        message.setChannelType(channelType);
        message.setSenderPlayerId(senderPlayerId);
        message.setReceiverPlayerId(receiverPlayerId);
        message.setContent(content);
        message.setGiftItemTemplateId(giftItemTemplateId);
        message.setGiftQuantity(giftQuantity);
        message.setCreatedAt(LocalDateTime.now());
        message.setDeleted(0);
        return message;
    }

    private void insert(ChatMessage message) {
        int inserted = chatMessageMapper.insert(message);
        if (inserted != 1) {
            throw new BusinessException("消息发送失败，请重试");
        }
    }

    private Player requireExistingPlayer(Long playerId, String message) {
        if (playerId == null) {
            throw new BusinessException(message);
        }
        Player player = playerMapper.selectById(playerId);
        if (player == null || (player.getDeleted() != null && player.getDeleted() != 0)) {
            throw new BusinessException(message);
        }
        return player;
    }

    private String normalizeContent(String content, boolean required) {
        String normalized = content == null ? "" : content.trim();
        if (required && normalized.isBlank()) {
            throw new BusinessException("消息内容不能为空");
        }
        int maxContentLength = gameConfigService.requiredPositiveInt("chat.max_content_length");
        if (normalized.length() > maxContentLength) {
            throw new BusinessException("消息内容不能超过 " + maxContentLength + " 字");
        }
        return normalized;
    }

    private ChatContactResponse toContact(Player player, String lastMessage, LocalDateTime lastMessageAt, boolean unread) {
        return new ChatContactResponse(
                player.getId(),
                player.getUsername(),
                player.getNickname(),
                player.getRealm(),
                player.getRealmLevel(),
                chatPresenceService.isOnline(player.getId()),
                lastMessage == null ? "" : lastMessage,
                lastMessageAt,
                unread
        );
    }

    private String lastMessageText(ChatMessage message) {
        if (message.getContent() != null && !message.getContent().isBlank()) {
            return message.getContent();
        }
        if (message.getGiftQuantity() != null && message.getGiftQuantity() > 0) {
            return "赠送物品 x" + message.getGiftQuantity();
        }
        return "私聊消息";
    }

    private int safeLimit(int limit) {
        if (limit <= 0) {
            return 50;
        }
        return Math.min(gameConfigService.requiredPositiveInt("chat.max_history_limit"), limit);
    }

    private List<ChatMessage> reverseChronological(List<ChatMessage> messages) {
        return messages.stream()
                .sorted(Comparator.comparing(ChatMessage::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private List<ChatMessageResponse> toResponses(Long viewerPlayerId, List<ChatMessage> messages) {
        Map<Long, Player> players = playerMaps(messages);
        Map<Long, ItemTemplate> items = itemMaps(messages);
        return messages.stream()
                .map(message -> toResponse(viewerPlayerId, message, players, items))
                .toList();
    }

    private ChatMessageResponse toResponse(Long viewerPlayerId, ChatMessage message, Map<Long, Player> players, Map<Long, ItemTemplate> items) {
        Player sender = message.getSenderPlayerId() == null ? null : players.get(message.getSenderPlayerId());
        Player receiver = message.getReceiverPlayerId() == null ? null : players.get(message.getReceiverPlayerId());
        ItemTemplate gift = message.getGiftItemTemplateId() == null ? null : items.get(message.getGiftItemTemplateId());
        return new ChatMessageResponse(
                message.getId(),
                message.getChannelType(),
                message.getSenderPlayerId(),
                message.getSenderPlayerId() == null ? "系统消息" : (sender == null ? "未知修士" : sender.getNickname()),
                message.getReceiverPlayerId(),
                receiver == null ? "" : receiver.getNickname(),
                message.getContent() == null ? "" : message.getContent(),
                message.getGiftItemTemplateId(),
                gift == null ? "" : gift.getName(),
                message.getGiftQuantity() == null ? 0 : message.getGiftQuantity(),
                viewerPlayerId != null && viewerPlayerId.equals(message.getSenderPlayerId()),
                message.getCreatedAt()
        );
    }

    private Map<Long, Player> playerMaps(List<ChatMessage> messages) {
        Set<Long> ids = new HashSet<>();
        for (ChatMessage message : messages) {
            if (message.getSenderPlayerId() != null) {
                ids.add(message.getSenderPlayerId());
            }
            if (message.getReceiverPlayerId() != null) {
                ids.add(message.getReceiverPlayerId());
            }
        }
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, Player> players = new HashMap<>();
        for (Player player : playerMapper.selectBatchIds(ids)) {
            players.put(player.getId(), player);
        }
        return players;
    }

    private Map<Long, ItemTemplate> itemMaps(List<ChatMessage> messages) {
        Set<Long> ids = new HashSet<>();
        for (ChatMessage message : messages) {
            if (message.getGiftItemTemplateId() != null) {
                ids.add(message.getGiftItemTemplateId());
            }
        }
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, ItemTemplate> items = new HashMap<>();
        for (ItemTemplate item : itemTemplateMapper.selectBatchIds(ids)) {
            items.put(item.getId(), item);
        }
        return items;
    }

    private void publishAfterCommit(Runnable publisher) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            publisher.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publisher.run();
            }
        });
    }

    private record GiftSnapshot(Long itemTemplateId, int quantity) {
        static GiftSnapshot none() {
            return new GiftSnapshot(null, 0);
        }
    }
}
