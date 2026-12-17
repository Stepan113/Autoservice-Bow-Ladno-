package org.lab.kpoproject.entity;

public enum RepairRequestStatus {
    NEW,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    public boolean isOpen() {
        return this == NEW || this == IN_PROGRESS;
    }

    public boolean canChangeTo(final RepairRequestStatus target) {
        return this == target || switch (this) {
            case NEW -> target == IN_PROGRESS || target == CANCELLED;
            case IN_PROGRESS -> target == COMPLETED || target == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
