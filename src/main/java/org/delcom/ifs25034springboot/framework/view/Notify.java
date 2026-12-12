package org.delcom.ifs25034springboot.framework.view;

import org.delcom.ifs25034springboot.domain.exception.DomainException;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

/** Notifikasi seragam: kesalahan domain tampil apa adanya, kesalahan lain dibungkus pesan umum. */
final class Notify {
    private Notify() {
    }

    static void error(Throwable e) {
        String message = e instanceof DomainException ? e.getMessage() : "Terjadi kesalahan: " + e.getMessage();
        Notification n = Notification.show(message, 5000, Notification.Position.MIDDLE);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    static void success(String message) {
        Notification n = Notification.show(message, 3000, Notification.Position.BOTTOM_START);
        n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }
}
