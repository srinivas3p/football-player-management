package com.example.footballplayermanagement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PlayerActivityEmailListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlayerActivityEmailListener.class);

    private final JavaMailSender javaMailSender;
    private final NotificationProperties notificationProperties;

    public PlayerActivityEmailListener(JavaMailSender javaMailSender, NotificationProperties notificationProperties) {
        this.javaMailSender = javaMailSender;
        this.notificationProperties = notificationProperties;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPlayerActivity(PlayerActivityEvent event) {
        if (!notificationProperties.isEnabled()) {
            return;
        }

        if (notificationProperties.getRecipient() == null || notificationProperties.getRecipient().isBlank()) {
            LOGGER.warn("Skipping player activity email because app.notification.recipient is not configured.");
            return;
        }

        try {
            javaMailSender.send(buildMessage(event));
        } catch (MailException ex) {
            LOGGER.warn("Failed to send player activity email for player id {}.", event.player().getId(), ex);
        }
    }

    private SimpleMailMessage buildMessage(PlayerActivityEvent event) {
        Player player = event.player();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(notificationProperties.getRecipient());

        if (notificationProperties.getFrom() != null && !notificationProperties.getFrom().isBlank()) {
            message.setFrom(notificationProperties.getFrom());
        }

        message.setSubject("Player " + formatActivity(event.activityType()) + ": " + player.getName());
        message.setText("""
                Football Player Management System activity

                Activity: %s
                Time: %s
                Player ID: %s
                Name: %s
                Team: %s
                Position: %s
                Goals: %d
                Assists: %d
                """.formatted(
                formatActivity(event.activityType()),
                event.occurredAt(),
                player.getId(),
                player.getName(),
                player.getTeam(),
                player.getPosition(),
                player.getGoalsScored(),
                player.getAssists()
        ));
        return message;
    }

    private String formatActivity(PlayerActivityType activityType) {
        return switch (activityType) {
            case CREATED -> "created";
            case UPDATED -> "updated";
            case DELETED -> "deleted";
        };
    }
}