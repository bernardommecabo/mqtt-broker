package org.bernardomecabo.core;

import java.io.Serializable;

public record Message(
        MessageType type,
        String topic,
        String payload,
        String senderId
) implements Serializable {}
