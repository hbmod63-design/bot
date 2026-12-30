package me.ghosthit.detector.detection;

import java.util.UUID;

public final class PendingAttack {

    private final UUID targetUuid;
    private final long createdAt;
    private volatile boolean registered;

    public PendingAttack(UUID targetUuid, long createdAt) {
        this.targetUuid = targetUuid;
        this.createdAt = createdAt;
    }

    public UUID getTargetUuid() {
        return targetUuid;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public boolean isRegistered() {
        return registered;
    }

    public void markRegistered() {
        this.registered = true;
    }
}
