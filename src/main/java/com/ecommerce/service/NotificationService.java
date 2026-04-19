package com.ecommerce.service;

import com.ecommerce.dto.response.NotificationResponse;
import com.ecommerce.dto.response.PageResponse;
import com.ecommerce.entity.Notification;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.User;
import com.ecommerce.enums.NotificationType;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.NotificationRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public PageResponse<NotificationResponse> getUserNotifications(UUID userId, Pageable pageable) {
        Page<Notification> page = notificationRepository
                .findByUserIdAndDeletedFalseOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.from(page.map(this::mapToResponse));
    }

    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadFalseAndDeletedFalse(userId);
    }

    @Transactional
    public void markAsRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId.toString()));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(UUID userId) {
        notificationRepository.markAllAsReadForUser(userId);
    }

    public void sendNotification(User user, String title, String message,
                                  NotificationType type, String referenceId) {
        Notification notification = Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .type(type)
                .referenceId(referenceId)
                .read(false)
                .build();
        notificationRepository.save(notification);
    }

    public void sendOrderNotification(User user, Order order, OrderStatus status) {
        String title;
        String message;
        NotificationType type;

        switch (status) {
            case CONFIRMED -> {
                title = "Order Confirmed ✅";
                message = "Your order #" + order.getOrderNumber() + " has been confirmed.";
                type = NotificationType.ORDER_CONFIRMED;
            }
            case SHIPPED -> {
                title = "Order Shipped 🚚";
                message = "Your order #" + order.getOrderNumber() + " is on its way!";
                type = NotificationType.ORDER_SHIPPED;
            }
            case DELIVERED -> {
                title = "Order Delivered 🎉";
                message = "Your order #" + order.getOrderNumber() + " has been delivered. Enjoy!";
                type = NotificationType.ORDER_DELIVERED;
            }
            case CANCELLED -> {
                title = "Order Cancelled";
                message = "Your order #" + order.getOrderNumber() + " has been cancelled.";
                type = NotificationType.ORDER_CANCELLED;
            }
            default -> {
                title = "Order Update";
                message = "Your order #" + order.getOrderNumber() + " status: " + status.name();
                type = NotificationType.ORDER_CONFIRMED;
            }
        }

        sendNotification(user, title, message, type, order.getId().toString());
    }

    /**
     * Scheduled cleanup - deletes notifications older than 30 days
     * Runs daily at 2 AM
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupStaleNotifications() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(30);
        notificationRepository.deleteOlderThan(threshold);
        log.info("Cleaned up notifications older than 30 days");
    }

    private NotificationResponse mapToResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .referenceId(n.getReferenceId())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
