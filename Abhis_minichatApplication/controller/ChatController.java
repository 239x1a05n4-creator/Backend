package com.example.Abhis_minichatApplication.controller;

import com.example.Abhis_minichatApplication.dto.ChatMessage;
import com.example.Abhis_minichatApplication.entity.Message;
import com.example.Abhis_minichatApplication.entity.User;
import com.example.Abhis_minichatApplication.repository.MessageRepository;
import com.example.Abhis_minichatApplication.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ChatController {
    private final SimpMessagingTemplate messagingTemplate;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    @MessageMapping("/send")
    public void sendMessage(ChatMessage chatMessage, Principal principal) {

        String username = principal.getName();

        User sender = userRepository.findByUsername(username)
                .orElseThrow();

        Message message = new Message();
        message.setSender(sender);
        message.setContent(chatMessage.getContent());
        message.setTimestamp(LocalDateTime.now());
        if (chatMessage.getReceiverUsername() == null) {

            messageRepository.save(message);

            messagingTemplate.convertAndSend(
                    "/topic/general",
                    message
            );
        }
        // PRIVATE CHAT
        else {

            User receiver = userRepository
                    .findByUsername(chatMessage.getReceiverUsername())
                    .orElseThrow();

            message.setReceiver(receiver);
            messageRepository.save(message);

            // send to receiver
            messagingTemplate.convertAndSendToUser(
                    receiver.getUsername(),
                    "/queue/private",
                    message
            );

            // ALSO send back to sender
            messagingTemplate.convertAndSendToUser(
                    sender.getUsername(),
                    "/queue/private",
                    message
            );
        }

    }

    @GetMapping("/messages/general")
    public List<Message> getGeneralMessages() {
        return messageRepository.findByReceiverIsNull();
    }

    @GetMapping("/messages/private/{user}")
    public List<Message> getPrivateMessages(
            @PathVariable String user, Principal principal) {

        String currentUser = principal.getName();

        return messageRepository.findPrivateMessages(currentUser, user);
    }


}
