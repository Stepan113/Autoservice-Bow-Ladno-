package org.lab.kpoproject.unit.repair;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.repair.RepairRequestInput;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.repository.UserRepository;
import org.lab.kpoproject.service.repair.RepairAssignmentService;
import org.lab.kpoproject.service.repair.RepairRequestService;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RepairRequestServiceTest {

    private static final String OWNER = "owner";
    private static final String REQUEST = "request-id";

    private final RepairRequestRepository requests =
            mock(RepairRequestRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final RepairRequestMapper mapper = mock(RepairRequestMapper.class);
    private final RepairAssignmentService assignments =
            mock(RepairAssignmentService.class);
    private final RepairRequestService service =
            new RepairRequestService(requests, users, mapper, assignments);

    @Test
    void createsNewRequestUsingLockedOwner() {
        final User locked = owner(2);
        when(users.findForUpdate(OWNER)).thenReturn(Optional.of(locked));
        when(requests.save(any(RepairRequest.class)))
                .thenAnswer(call -> call.getArgument(0));

        service.create(owner(2), new RepairRequestInput());

        final var saved = ArgumentCaptor.forClass(RepairRequest.class);
        verify(requests).save(saved.capture());
        final var request = saved.getValue();
        assertThat(request.getOwner()).isSameAs(locked);
        assertThat(request.getStatus()).isEqualTo(RepairRequestStatus.NEW);
        assertThat(request.getCreatedAt()).isNotNull()
                .isEqualTo(request.getUpdatedAt());
    }

    @Test
    void rejectsMutationUsingStaleAccountVersionBeforeLoadingRequest() {
        when(users.findForUpdate(OWNER)).thenReturn(Optional.of(owner(3)));

        assertThatThrownBy(() -> service.delete(owner(2), REQUEST))
                .isInstanceOf(TokenIsntValidException.class);
        verifyNoInteractions(requests, assignments);
    }

    @Test
    void returnsNotFoundWhenRequestDoesNotBelongToOwner() {
        final User current = owner(2);
        when(users.findForUpdate(OWNER)).thenReturn(Optional.of(current));

        assertThatThrownBy(() -> service.delete(current, REQUEST))
                .isInstanceOf(EntityNotFoundException.class);
        verify(requests).findForUpdateByIdAndOwnerId(REQUEST, OWNER);
        verifyNoInteractions(assignments);
    }

    @Test
    void pagingKeepsOwnerFilterAndNewestFirstOrder() {
        final var page = PageRequest.of(1, 10,
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        when(requests.findAllByOwnerId(OWNER, page)).thenReturn(Page.empty());

        assertThat(service.getPage(owner(2), 1, 10)).isEmpty();

        verify(requests).findAllByOwnerId(OWNER, page);
    }

    @Test
    void returnsReservationsBeforeDeletingOwnRequest() {
        final User current = owner(2);
        final var request = new RepairRequest();
        when(users.findForUpdate(OWNER)).thenReturn(Optional.of(current));
        when(requests.findForUpdateByIdAndOwnerId(REQUEST, OWNER))
                .thenReturn(Optional.of(request));

        service.delete(current, REQUEST);

        final var order = inOrder(assignments, requests);
        order.verify(assignments).returnUnusedParts(request);
        order.verify(requests).delete(request);
    }

    private User owner(final long version) {
        final User user = new User();
        user.setId(OWNER);
        user.setAuthVersion(version);
        return user;
    }
}
