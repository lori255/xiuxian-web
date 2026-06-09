package com.xiuxian.game.chat.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiuxian.game.chat.dto.ChatMessageResponse;
import com.xiuxian.game.chat.entity.ChatMessage;
import com.xiuxian.game.chat.mapper.ChatMessageMapper;
import com.xiuxian.game.inventory.entity.ItemTemplate;
import com.xiuxian.game.inventory.entity.PlayerItem;
import com.xiuxian.game.inventory.mapper.ItemTemplateMapper;
import com.xiuxian.game.inventory.mapper.PlayerItemMapper;
import com.xiuxian.game.player.entity.Player;
import com.xiuxian.game.player.mapper.PlayerMapper;
import com.xiuxian.game.player.service.PlayerService;
import com.xiuxian.game.realtime.service.RealtimeEventService;
import com.xiuxian.game.support.GameConfigStub;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class ChatServiceTest {

    private ChatMessageMapper chatMessageMapper;
    private PlayerMapper playerMapper;
    private PlayerItemMapper playerItemMapper;
    private ItemTemplateMapper itemTemplateMapper;
    private RealtimeEventService realtimeEventService;
    private SimpMessagingTemplate messagingTemplate;
    private ChatPresenceService chatPresenceService;
    private PlayerService playerService;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatMessageMapper = mock(ChatMessageMapper.class);
        playerMapper = mock(PlayerMapper.class);
        playerItemMapper = mock(PlayerItemMapper.class);
        itemTemplateMapper = mock(ItemTemplateMapper.class);
        realtimeEventService = mock(RealtimeEventService.class);
        messagingTemplate = mock(SimpMessagingTemplate.class);
        chatPresenceService = mock(ChatPresenceService.class);
        playerService = mock(PlayerService.class);
        chatService = new ChatService(
                chatMessageMapper,
                playerMapper,
                playerItemMapper,
                itemTemplateMapper,
                realtimeEventService,
                messagingTemplate,
                chatPresenceService,
                playerService,
                GameConfigStub.create()
        );
        when(chatMessageMapper.insert(any(ChatMessage.class))).thenReturn(1);
    }

    @Test
    void sendHallStoresAndBroadcastsMessage() {
        Player sender = player(1L, "青岚");
        when(playerMapper.selectById(1L)).thenReturn(sender);
        when(playerMapper.selectBatchIds(any())).thenReturn(List.of(sender));

        ChatMessageResponse response = chatService.sendHall(1L, " 今日灵气不错 ");

        assertThat(response.channelType()).isEqualTo("HALL");
        assertThat(response.content()).isEqualTo("今日灵气不错");
        assertThat(response.senderName()).isEqualTo("青岚");
        verify(chatMessageMapper).insert(any(ChatMessage.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/chat/hall"), any(ChatMessageResponse.class));
    }

    @Test
    void broadcastSystemStoresAndBroadcastsMessageWithoutSender() {
        chatService.broadcastSystem(" 世界 Boss 来袭 ");

        ArgumentCaptor<ChatMessage> messageCaptor = ArgumentCaptor.forClass(ChatMessage.class);
        verify(chatMessageMapper).insert(messageCaptor.capture());
        ChatMessage stored = messageCaptor.getValue();
        assertThat(stored.getChannelType()).isEqualTo("HALL");
        assertThat(stored.getSenderPlayerId()).isNull();
        assertThat(stored.getContent()).isEqualTo("世界 Boss 来袭");

        ArgumentCaptor<ChatMessageResponse> responseCaptor = ArgumentCaptor.forClass(ChatMessageResponse.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/chat/hall"), responseCaptor.capture());
        ChatMessageResponse response = responseCaptor.getValue();
        assertThat(response.senderPlayerId()).isNull();
        assertThat(response.senderName()).isEqualTo("系统消息");
        assertThat(response.content()).isEqualTo("世界 Boss 来袭");
    }

    @Test
    void sendPrivateTransfersGiftAndNotifiesBothPlayers() {
        Player sender = player(1L, "青岚");
        Player receiver = player(2L, "玄砚");
        ItemTemplate pill = item(6001L, "小还丹");
        PlayerItem owned = new PlayerItem();
        owned.setId(9001L);
        owned.setPlayerId(1L);
        owned.setItemTemplateId(6001L);
        owned.setQuantity(3);
        when(playerMapper.selectById(1L)).thenReturn(sender);
        when(playerMapper.selectById(2L)).thenReturn(receiver);
        when(playerMapper.selectBatchIds(any())).thenReturn(List.of(sender, receiver));
        when(itemTemplateMapper.selectById(6001L)).thenReturn(pill);
        when(itemTemplateMapper.selectBatchIds(any())).thenReturn(List.of(pill));
        when(playerItemMapper.selectOne(any())).thenReturn(owned);
        when(playerItemMapper.decrementQuantity(9001L, 1L, 2)).thenReturn(1);
        when(playerItemMapper.upsertQuantity(any(Long.class), eq(2L), eq(6001L), eq(2), eq("BOUND"))).thenReturn(1);

        ChatMessageResponse response = chatService.sendPrivate(1L, 2L, "路上备着", 6001L, 2);

        assertThat(response.channelType()).isEqualTo("PRIVATE");
        assertThat(response.giftItemName()).isEqualTo("小还丹");
        assertThat(response.giftQuantity()).isEqualTo(2);
        verify(playerItemMapper).decrementQuantity(9001L, 1L, 2);
        verify(playerService).requireNotBusy(1L);
        verify(playerItemMapper).upsertQuantity(any(Long.class), eq(2L), eq(6001L), eq(2), eq("BOUND"));
        verify(realtimeEventService).sendToPlayer(1L, RealtimeEventService.INVENTORY_UPDATED);
        verify(realtimeEventService).sendToPlayer(2L, RealtimeEventService.INVENTORY_UPDATED);
        verify(messagingTemplate).convertAndSendToUser(eq("1"), eq("/queue/chat"), any(ChatMessageResponse.class));
        verify(messagingTemplate).convertAndSendToUser(eq("2"), eq("/queue/chat"), any(ChatMessageResponse.class));
    }

    private Player player(Long id, String nickname) {
        Player player = new Player();
        player.setId(id);
        player.setUsername("user" + id);
        player.setNickname(nickname);
        player.setRealm("QI_REFINING");
        player.setRealmLevel(1);
        player.setDeleted(0);
        return player;
    }

    private ItemTemplate item(Long id, String name) {
        ItemTemplate item = new ItemTemplate();
        item.setId(id);
        item.setName(name);
        item.setEnabled(1);
        return item;
    }
}
