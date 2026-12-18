package com.coinkeeper.service;

import com.coinkeeper.model.Alert;
import com.coinkeeper.repository.AlertRepository;
import com.coinkeeper.security.Session;

import java.util.List;

public class AlertService {
    private final AlertRepository alerts = new AlertRepository();

    public List<Alert> list(boolean unreadOnly) { return alerts.list(Session.userId(), unreadOnly, 200); }
    public int unreadCount() { return alerts.countUnread(Session.userId()); }
    public void markRead(long id) { alerts.markRead(Session.userId(), id); }
    public void markAllRead() { alerts.markAllRead(Session.userId()); }
}
