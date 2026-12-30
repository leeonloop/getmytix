package com.getmytix.notification;

import com.getmytix.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class NotificationServiceTest {

    @Autowired NotificationService notifications;

    @Test
    void createAndList() {
        notifications.create(501L, "PROMO", "Weekend offer", "20% off concerts");
        var mine = notifications.myNotifications(501L);
        assertThat(mine).extracting(n -> n.title()).contains("Weekend offer");
        assertThat(notifications.unreadCount(501L)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void bookingConfirmedNotification() {
        var n = notifications.bookingConfirmed(502L, "GTX-ABC123", "Monsoon Heist", "D7,D8");
        assertThat(n.type()).isEqualTo("BOOKING_CONFIRMED");
        assertThat(n.message()).contains("Monsoon Heist").contains("D7,D8");
    }

    @Test
    void markReadReducesUnread() {
        var n = notifications.create(503L, "PROMO", "Hi", "there");
        long before = notifications.unreadCount(503L);
        var read = notifications.markRead(503L, n.id());
        assertThat(read.read()).isTrue();
        assertThat(notifications.unreadCount(503L)).isEqualTo(before - 1);
    }

    @Test
    void cannotMarkOthersNotificationRead() {
        var n = notifications.create(504L, "PROMO", "Secret", "for 504 only");
        assertThatThrownBy(() -> notifications.markRead(999L, n.id()))
                .hasMessageContaining("not found");
    }
}
