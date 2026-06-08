package org.bernardomecabo.core;

import java.io.Serializable;
import java.util.UUID;

public record Message(
        UUID messageId,
        MessageType type,
        String topic,
        String payload,
        String senderId,
        byte[] certificate
) implements Serializable {

    public static Message of(MessageType type, String topic, String payload, String senderId) {
        return new Message(UUID.randomUUID(), type, topic, payload, senderId,null);
    }

    public static Message control(MessageType type, String topic, String senderId) {
        return new Message(null, type, topic, null, senderId, null);
    }

    public static Message connect(String senderId,byte[] certificate) {
        return new Message(null, MessageType.CONNECT, null, null, senderId, certificate);
    }
}