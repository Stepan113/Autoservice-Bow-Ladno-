package org.lab.kpoproject.unit.repair;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.lab.kpoproject.entity.RepairRequestStatus;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.lab.kpoproject.entity.RepairRequestStatus.CANCELLED;
import static org.lab.kpoproject.entity.RepairRequestStatus.COMPLETED;
import static org.lab.kpoproject.entity.RepairRequestStatus.IN_PROGRESS;
import static org.lab.kpoproject.entity.RepairRequestStatus.NEW;

class RepairRequestStatusTest {

    @ParameterizedTest
    @EnumSource(RepairRequestStatus.class)
    void exposesExactlyTheAllowedTransitions(final RepairRequestStatus status) {
        final RepairRequestStatus[] expected = switch (status) {
            case NEW -> new RepairRequestStatus[]{NEW, IN_PROGRESS, CANCELLED};
            case IN_PROGRESS -> new RepairRequestStatus[]{
                IN_PROGRESS, COMPLETED, CANCELLED};
            case COMPLETED -> new RepairRequestStatus[]{COMPLETED};
            case CANCELLED -> new RepairRequestStatus[]{CANCELLED};
        };

        assertThat(Arrays.stream(RepairRequestStatus.values())
                .filter(status::canChangeTo))
                .containsExactlyInAnyOrder(expected);
    }

    @ParameterizedTest
    @CsvSource({"NEW,true", "IN_PROGRESS,true", "CANCELLED,false",
        "COMPLETED,false"})
    void onlyUnfinishedRequestsAreOpen(
            final RepairRequestStatus status, final boolean open) {
        assertThat(status.isOpen()).isEqualTo(open);
    }
}
