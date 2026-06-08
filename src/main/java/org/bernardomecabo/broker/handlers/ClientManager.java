package org.bernardomecabo.broker.handlers;

import org.bernardomecabo.core.Message;

import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ClientManager {
    private final Map<String, Set<ClientHandler>> topics = new ConcurrentHashMap<>();
    private final Map<String, Queue<Message>> messageBuffer = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> pendingDelivery = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> clientSubscriptions = new ConcurrentHashMap<>();

    public void createTopic(String topicName) {
        if (topics.get(topicName) == null) {
            topics.putIfAbsent(topicName, ConcurrentHashMap.newKeySet());
            messageBuffer.putIfAbsent(topicName, new ConcurrentLinkedQueue<>());
            System.out.println("[BROKER] Created topic: " + topicName);
        }
    }

    public void publish(Message message) {
        String topic = message.topic();
        Set<ClientHandler> subscribers = topics.get(message.topic());

        if (subscribers == null || subscribers.isEmpty()) {
            System.out.println("[BROKER] No subscribers for topic: " + topic);
            saveMessageToBuffer(message, Set.of());
            return;
        }
        Set<String> allSubscriberIds = getAllSubscriberIds(topic);
        saveMessageToBuffer(message, allSubscriberIds);
        System.out.println("[BROKER] Publishing message '" + message.payload() + "' to topic: " + message.topic());

        subscribers.forEach(handler -> {
            handler.sendMessage(message);
            markMessageDelivered(message.messageId(), handler.getClientId());
        });
    }

    public void subscribe(String topicName, ClientHandler handler) {
        createTopic(topicName);
        topics.get(topicName).add(handler);

        clientSubscriptions
                .computeIfAbsent(handler.getClientId(), k -> ConcurrentHashMap.newKeySet())
                        .add(topicName);

        System.out.println("[BROKER] Client " + handler.getClientId() + " is now subscribed to topic: " + topicName);
    }

    public void unsubscribe(String topic, ClientHandler handler) {
        if (topics.containsKey(topic)) {
            topics.get(topic).remove(handler);

            Set<String> subscriptions = clientSubscriptions.get(handler.getClientId());
            if (subscriptions != null ) {
                subscriptions.remove(topic);
            }
            System.out.println("[BROKER] Client " + handler.getClientId() + " is now unsubscribed from topic: " + topic);
        }
    }

    public void fetchPending(String clientId, ClientHandler handler) {
        Set<String> subscriptions = clientSubscriptions.getOrDefault(clientId, Set.of());

        if (subscriptions == null || subscriptions.isEmpty()) {
            System.out.println("[BROKER] No subscriptions for topic: " + clientId);
            return;
        }

        for (String topic : subscriptions) {
            Queue<Message> buffer = messageBuffer.get(topic);
            if (buffer == null || buffer.isEmpty()) continue;

            for (Message message : buffer) {
                Set<String> pending = pendingDelivery.get(message.messageId());

                if (pending != null && pending.contains(clientId)) {
                    handler.sendMessage(message);
                    markMessageDelivered(message.messageId(), clientId);
                    System.out.println("[BROKER] Delivered buffered message to "+ clientId + " on topic: " + message.topic());
                }
            }
        }
    }

    public void removeHandler(ClientHandler handler) {
        topics.values().forEach(subscribers -> subscribers.remove(handler));
        System.out.println("[BROKER] Handler removed for client: " + handler.getClientId());
    }

    public String getBufferStatus() {
        StringBuilder sb = new StringBuilder();
        messageBuffer.forEach((topic, queue) -> {
            if (!queue.isEmpty()) {
                sb.append("📦 Tópico: ").append(topic).append("\n");
                queue.forEach(msg -> {
                    Set<String> pending = pendingDelivery.get(msg.messageId());
                    String pendingStr = (pending != null && !pending.isEmpty())
                            ? String.join(", ", pending)
                            : "todos entregues";
                    sb.append("  • [")
                            .append(msg.messageId().toString(), 0, 8)
                            .append("...] ")
                            .append(msg.payload())
                            .append(" — pendente: ")
                            .append(pendingStr)
                            .append("\n");
                });
            }
        });
        return sb.isEmpty() ? "Buffer vazio." : sb.toString();
    }

    //private helpers
    private Set<String> getAllSubscriberIds(String topic) {
        Set<String> ids = ConcurrentHashMap.newKeySet();
        clientSubscriptions.forEach((clientId, subs) -> {
            if (subs.contains(topic)) ids.add(clientId);
        });
        return ids;
    }

    private void saveMessageToBuffer(Message message, Set<String> subscriberIds) {
        messageBuffer
                .computeIfAbsent(message.topic(), k -> new ConcurrentLinkedQueue<>())
                .add(message);

        if (!subscriberIds.isEmpty()) {
            pendingDelivery.put(message.messageId(), ConcurrentHashMap.newKeySet());
            pendingDelivery.get(message.messageId()).addAll(subscriberIds);
        }
    }

    private void markMessageDelivered(UUID messageId, String clientId){
        Set<String> pending = pendingDelivery.get(messageId);
        if (pending != null) {
            pending.remove(clientId);

            if (pending.isEmpty()) {
                pendingDelivery.remove(messageId);
                messageBuffer.forEach((topic, queue) -> {
                    queue.removeIf(message
                            -> message.messageId().equals(messageId));
                });

                System.out.println("[BROKER] Message " + messageId + " fully delivered, removed from buffer.");
            }
        }
    }
}
