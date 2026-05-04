package org.bernardomecabo.broker.handlers;

import org.bernardomecabo.core.Message;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ClientManager {
    private final Map<String, Set<ClientHandler>> topics = new ConcurrentHashMap<>();

    public void createTopic(String topicName) {
        if (topics.get(topicName) == null) {
            System.out.println("[BROKER] Created topic: " + topicName);
            topics.putIfAbsent(topicName, ConcurrentHashMap.newKeySet());
        }
    }

    public void publish(Message message) {
        Set<ClientHandler> subscribers = topics.get(message.topic());
        if (subscribers != null) {
            System.out.println("[BROKER] Publishing message '" + message.payload() + "' to topic: " + message.topic());
            subscribers.forEach(handler -> handler.sendMessage(message));
        }
    }

    public void subscribe(String topicName, ClientHandler handler) {
        createTopic(topicName);
        topics.get(topicName).add(handler);
        System.out.println("[BROKER] Client " + handler.getClientId() + " is now subscribed to topic: " + topicName);
    }

    public void unsubscribe(String topic, ClientHandler handler) {
        if (topics.containsKey(topic)) {
            topics.get(topic).remove(handler);
            System.out.println("[BROKER] Client " + handler.getClientId() + " is now unsubscribed from topic: " + topic);
        }
    }
}
