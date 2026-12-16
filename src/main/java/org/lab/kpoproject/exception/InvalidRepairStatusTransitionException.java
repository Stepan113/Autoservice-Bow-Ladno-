package org.lab.kpoproject.exception;

import org.lab.kpoproject.entity.RepairRequestStatus;

public class InvalidRepairStatusTransitionException extends RuntimeException {

    public InvalidRepairStatusTransitionException(
            final RepairRequestStatus from, final RepairRequestStatus to) {
        super("Нельзя изменить статус заявки с " + from + " на " + to);
    }
}
