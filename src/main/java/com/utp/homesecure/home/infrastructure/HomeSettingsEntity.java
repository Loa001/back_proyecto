package com.utp.homesecure.home.infrastructure;

import com.utp.homesecure.home.domain.HomeMode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "home_settings")
public class HomeSettingsEntity {
    @Id
    @Column(name = "home_account_id", length = 36)
    private String homeAccountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HomeMode mode = HomeMode.HOME;

    @Column(name = "push_notifications", nullable = false)
    private boolean pushNotifications = true;

    @Column(name = "email_notifications", nullable = false)
    private boolean emailNotifications = false;

    @Column(name = "siren_on_high", nullable = false)
    private boolean sirenOnHigh = true;

    @Column(name = "continuous_recording", nullable = false)
    private boolean continuousRecording = false;

    @Column(name = "telegram_chat_id", length = 40)
    private String telegramChatId;

    @Column(name = "device_key", nullable = false, unique = true, length = 64)
    private String deviceKey;
}
