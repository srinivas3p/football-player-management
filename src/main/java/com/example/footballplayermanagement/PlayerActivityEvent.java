package com.example.footballplayermanagement;

import java.time.Instant;

public record PlayerActivityEvent(PlayerActivityType activityType, Player player, Instant occurredAt) {
}