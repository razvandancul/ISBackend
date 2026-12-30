package com.is.backend.services.components;

import com.is.backend.domains.entities.ActivityEntity;
import com.is.backend.domains.entities.ActivityType;
import com.is.backend.repositories.ActivityRepository;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class ConnectedClients {

    private final ActivityRepository activityRepository;
    private final Map<String, ConnectedClient> clients = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public ConnectedClients(ActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    public void connect(HttpSession session, String email){
        var now = Instant.now();

        var client = new ConnectedClient(nextId.getAndIncrement(), session, email, now);
        clients.put(session.getId(), client);

        saveActivity(ActivityType.CONNECT, now, email);
    }

    public void disconnect(String sessionId){
        var client = clients.remove(sessionId);

        if(client != null){
            saveActivity(ActivityType.DISCONNECT, Instant.now(), client.email());
        }
    }

    // Runs when the server stops, so everyone still connected gets a disconnection in the history
    @PreDestroy
    public void disconnectAll(){
        clients.keySet().forEach(this::disconnect);
    }

    public List<ConnectedClient> getAll(){
        return clients.values().stream()
                .sorted(Comparator.comparing(ConnectedClient::id))
                .toList();
    }

    private void saveActivity(ActivityType type, Instant moment, String email){
        activityRepository.save(ActivityEntity.builder()
                .type(type)
                .moment(moment)
                .userEmail(email)
                .build());
    }
}
