package com.is.backend.config;

import com.is.backend.services.components.ConnectedClients;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionIdListener;
import jakarta.servlet.http.HttpSessionListener;
import org.springframework.stereotype.Component;

@Component
public class SessionListener implements HttpSessionListener, HttpSessionIdListener {

    private final ConnectedClients connectedClients;

    public SessionListener(ConnectedClients connectedClients) {
        this.connectedClients = connectedClients;
    }

    @Override
    public void sessionIdChanged(HttpSessionEvent event, String oldSessionId) {
        connectedClients.disconnect(oldSessionId);
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        connectedClients.disconnect(event.getSession().getId());
    }
}
