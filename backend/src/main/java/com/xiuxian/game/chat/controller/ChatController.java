package com.xiuxian.game.chat.controller;

import com.xiuxian.game.chat.dto.ChatContactResponse;
import com.xiuxian.game.chat.dto.ChatMessageResponse;
import com.xiuxian.game.chat.dto.SendHallMessageRequest;
import com.xiuxian.game.chat.dto.SendPrivateMessageRequest;
import com.xiuxian.game.chat.service.ChatService;
import com.xiuxian.game.common.security.CurrentPlayerId;
import com.xiuxian.game.common.web.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/hall")
    public ApiResponse<List<ChatMessageResponse>> hall(@CurrentPlayerId Long playerId, @RequestParam(defaultValue = "50") int limit) {
        return ApiResponse.ok(chatService.hall(playerId, limit));
    }

    @PostMapping("/hall")
    public ApiResponse<ChatMessageResponse> sendHall(@CurrentPlayerId Long playerId, @RequestBody SendHallMessageRequest request) {
        return ApiResponse.ok(chatService.sendHall(playerId, request.content()));
    }

    @GetMapping("/private")
    public ApiResponse<List<ChatMessageResponse>> privateMessages(
            @CurrentPlayerId Long playerId,
            @RequestParam Long otherPlayerId,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return ApiResponse.ok(chatService.privateMessages(playerId, otherPlayerId, limit));
    }

    @PostMapping("/private")
    public ApiResponse<ChatMessageResponse> sendPrivate(@CurrentPlayerId Long playerId, @RequestBody SendPrivateMessageRequest request) {
        return ApiResponse.ok(chatService.sendPrivate(
                playerId,
                request.receiverPlayerId(),
                request.content(),
                request.giftItemTemplateId(),
                request.giftQuantity()
        ));
    }

    @GetMapping("/contacts")
    public ApiResponse<List<ChatContactResponse>> contacts(@CurrentPlayerId Long playerId, @RequestParam(defaultValue = "") String query) {
        return ApiResponse.ok(chatService.contacts(playerId, query));
    }

    @GetMapping("/hall/users")
    public ApiResponse<List<ChatContactResponse>> hallUsers(@CurrentPlayerId Long playerId) {
        return ApiResponse.ok(chatService.hallUsers(playerId));
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ChatContactResponse>> conversations(@CurrentPlayerId Long playerId, @RequestParam(defaultValue = "") String query) {
        return ApiResponse.ok(chatService.conversations(playerId, query));
    }
}
