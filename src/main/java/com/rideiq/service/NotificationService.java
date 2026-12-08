package com.rideiq.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rideiq.dao.NotificationDao;
import com.rideiq.dao.UserPreferenceDao;
import com.rideiq.exception.ResourceNotFoundException;
import com.rideiq.model.NotificationItem;
import com.rideiq.model.UserPreference;

@Service
public class NotificationService {

    private final NotificationDao notificationDao;
    private final UserPreferenceDao preferenceDao;

    public NotificationService(NotificationDao notificationDao, UserPreferenceDao preferenceDao) {
        this.notificationDao = notificationDao;
        this.preferenceDao = preferenceDao;
    }

    public List<NotificationItem> listForUser(Long userId) {
        return notificationDao.findByUserId(userId, 100);
    }

    public long unreadCount(Long userId) {
        return notificationDao.countUnread(userId);
    }

    @Transactional
    public void notifyIfEnabled(Long userId, Long vehicleId, String type, String title, String message, String dedupeKey) {
        UserPreference pref = preferenceDao.getOrCreateDefault(userId);
        if (!pref.isNotificationEnabled()) {
            return;
        }
        if (dedupeKey != null && notificationDao.existsByDedupeKey(userId, dedupeKey)) {
            return;
        }
        NotificationItem item = new NotificationItem();
        item.setUserId(userId);
        item.setVehicleId(vehicleId);
        item.setNotificationType(type);
        item.setTitle(title);
        item.setMessage(message);
        item.setDedupeKey(dedupeKey);
        item.setRead(false);
        notificationDao.create(item);
    }

    @Transactional
    public void markAsRead(Long userId, Long notificationId) {
        int updated = notificationDao.markRead(notificationId, userId);
        if (updated == 0) {
            throw new ResourceNotFoundException("Notification not found.");
        }
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationDao.markAllRead(userId);
    }

    @Transactional
    public void delete(Long userId, Long notificationId) {
        int deleted = notificationDao.delete(notificationId, userId);
        if (deleted == 0) {
            throw new ResourceNotFoundException("Notification not found.");
        }
    }
}
