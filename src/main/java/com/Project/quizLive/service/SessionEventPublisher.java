package com.Project.quizLive.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Sends session events to /topic/sessions/{id}{suffix}. Inside a transaction the event is held until
 * the commit succeeds, so clients never see state that was rolled back.
 */
@Component
@RequiredArgsConstructor
public class SessionEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publish(UUID sessionId, String suffix, Object payload) {
        String destination = "/topic/sessions/" + sessionId + suffix;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        messagingTemplate.convertAndSend(destination, payload);
                    }
                }
            );
        } else {
            messagingTemplate.convertAndSend(destination, payload);
        }
    }
}
