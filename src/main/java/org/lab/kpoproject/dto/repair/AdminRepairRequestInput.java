package org.lab.kpoproject.dto.repair;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.lab.kpoproject.entity.RepairRequestStatus;

@Getter
@Setter
public class AdminRepairRequestInput extends RepairRequestInput {

    @NotNull(message = "Укажите статус заявки")
    private RepairRequestStatus status;
}
