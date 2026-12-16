package com.example.gate;

import org.jetbrains.annotations.Nullable;

public record JoinDecision(boolean allow, String status, @Nullable String message, boolean cached) {
}
