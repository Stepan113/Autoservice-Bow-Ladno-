package org.lab.kpoproject.unit.repair;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.repair.AdminRepairRequestInput;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.event.RepairStatusChanged;
import org.lab.kpoproject.exception.InvalidRepairStatusTransitionException;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.service.repair.AdminRepairRequestService;
import org.lab.kpoproject.service.repair.RepairAssignmentService;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminRepairRequestServiceTest {

    private static final String ID = "repair-id";
    private static final String EMAIL = "customer@example.test";
    private final RepairRequestRepository requests =
            mock(RepairRequestRepository.class);
    private final RepairRequestMapper mapper = mock(RepairRequestMapper.class);
    private final RepairAssignmentService assignments =
            mock(RepairAssignmentService.class);
    private final ApplicationEventPublisher events =
            mock(ApplicationEventPublisher.class);
    private final AdminRepairRequestService service =
            new AdminRepairRequestService(requests, mapper, assignments,
                    events);
    private final RepairRequest request = new RepairRequest();

    @BeforeEach
    void registerRepair() {
        when(requests.findForUpdate(ID)).thenReturn(Optional.of(request));
    }

    @Test
    void cancellationReleasesPartsAndPublishesNewStatus() {
        final User owner = new User();
        owner.setEmail(EMAIL);
        request.setOwner(owner);
        final var input = changeTo(RepairRequestStatus.CANCELLED);

        service.update(ID, input);

        assertThat(request.getStatus())
                .isEqualTo(RepairRequestStatus.CANCELLED);
        final var order = inOrder(assignments, mapper, events);
        order.verify(assignments).returnUnusedParts(request);
        order.verify(mapper).update(input, request);
        order.verify(events).publishEvent(new RepairStatusChanged(
                ID, EMAIL, RepairRequestStatus.CANCELLED));
    }

    @Test
    void invalidTransitionLeavesRequestAndStockUntouched() {
        request.setStatus(RepairRequestStatus.COMPLETED);
        final var input = changeTo(RepairRequestStatus.IN_PROGRESS);

        assertThatThrownBy(() -> service.update(ID, input))
                .isInstanceOf(InvalidRepairStatusTransitionException.class);
        assertThat(request.getStatus())
                .isEqualTo(RepairRequestStatus.COMPLETED);
        verifyNoInteractions(mapper, assignments, events);
    }

    @Test
    void sameStatusWithOwnerDoesNotPublishNewEvent() {
        request.setOwner(new User());

        service.update(ID, changeTo(RepairRequestStatus.NEW));

        verifyNoInteractions(events, assignments);
    }

    @Test
    void ownerlessRequestChangesStatusWithoutSendingEvent() {
        service.update(ID, changeTo(RepairRequestStatus.IN_PROGRESS));

        assertThat(request.getStatus())
                .isEqualTo(RepairRequestStatus.IN_PROGRESS);
        verifyNoInteractions(events);
    }

    private AdminRepairRequestInput changeTo(final RepairRequestStatus status) {
        final var input = new AdminRepairRequestInput();
        input.setStatus(status);
        return input;
    }
}
