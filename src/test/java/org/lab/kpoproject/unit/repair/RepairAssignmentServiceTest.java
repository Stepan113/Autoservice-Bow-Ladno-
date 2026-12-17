package org.lab.kpoproject.unit.repair;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.lab.kpoproject.dto.repair.RepairAssignmentInput;
import org.lab.kpoproject.dto.repair.RepairWorkInput;
import org.lab.kpoproject.dto.warehouse.PartQuantityInput;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.RepairPartAssignment;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.entity.WorkType;
import org.lab.kpoproject.exception.RepairConflictException;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.repository.WorkTypeRepository;
import org.lab.kpoproject.service.repair.RepairAssignmentService;
import org.lab.kpoproject.service.warehouse.RepairStockService;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RepairAssignmentServiceTest {

    private static final String REQUEST = "request-id";
    private static final String FILTER = "filter-id";
    private static final String OIL_CHANGE = "OIL_CHANGE";
    private static final String DIAGNOSTICS = "DIAGNOSTICS";
    private final RepairRequestRepository requests =
            mock(RepairRequestRepository.class);
    private final WorkTypeRepository workTypes = mock(WorkTypeRepository.class);
    private final RepairStockService stock = mock(RepairStockService.class);
    private final RepairAssignmentService service = new RepairAssignmentService(
            requests, workTypes, stock);
    private final RepairRequest request = new RepairRequest();

    @BeforeEach
    void loadRequest() {
        when(requests.findForUpdate(REQUEST)).thenReturn(Optional.of(request));
    }

    @Test
    void manualReplacementAggregatesAcrossWorksAndReleasesOldReservation() {
        final WorkType oil = type(OIL_CHANGE);
        final WorkType diagnostics = type(DIAGNOSTICS);
        final Part part = filter();
        request.addWork(oil).addPart(part, 1);
        when(workTypes.findAllById(Set.of(OIL_CHANGE, DIAGNOSTICS)))
                .thenReturn(List.of(oil, diagnostics));
        when(stock.adjust(Map.of(FILTER, -4L)))
                .thenReturn(Map.of(FILTER, part));
        doAnswer(call -> {
            assertThat(request.getWorks()).isEmpty();
            return null;
        }).when(requests).flush();

        service.replace(REQUEST, assignment(work(OIL_CHANGE, 2),
                work(DIAGNOSTICS, 3)));

        verify(stock).adjust(Map.of(FILTER, -4L));
        assertThat(request.getWorks()).hasSize(2);
        assertThat(request.getWorks().stream().flatMap(
                        work -> work.getParts().stream()))
                .extracting(RepairPartAssignment::getQuantity)
                .containsExactly(2, 3);
    }

    @Test
    void sameAssignmentKeepsPartAvailableForRecreatingWork() {
        final WorkType oil = type(OIL_CHANGE);
        final Part part = filter();
        request.addWork(oil).addPart(part, 2);
        when(workTypes.findAllById(Set.of(OIL_CHANGE)))
                .thenReturn(List.of(oil));
        when(stock.adjust(Map.of(FILTER, 0L)))
                .thenReturn(Map.of(FILTER, part));

        service.replace(REQUEST, assignment(work(OIL_CHANGE, 2)));

        assertThat(request.getWorks().get(0).getParts()).singleElement()
                .satisfies(assignment -> {
                    assertThat(assignment.getPart()).isSameAs(part);
                    assertThat(assignment.getQuantity()).isEqualTo(2);
                });
    }

    @Test
    void automaticAssignmentAcceptsExplicitlyConfiguredEmptyWork() {
        final WorkType oil = type(OIL_CHANGE);
        oil.configureParts(Map.of(FILTER, 3));
        final WorkType diagnostics = type(DIAGNOSTICS);
        diagnostics.configureParts(Map.of());
        final var codes = List.of(OIL_CHANGE, DIAGNOSTICS);
        when(workTypes.findWithPartRequirements(codes))
                .thenReturn(List.of(oil, diagnostics));
        when(stock.adjust(Map.of(FILTER, -3L)))
                .thenReturn(Map.of(FILTER, filter()));

        service.replaceAutomatically(REQUEST, codes);

        verify(stock).adjust(Map.of(FILTER, -3L));
        assertThat(request.getWorks()).hasSize(2);
        assertThat(request.getWorks().get(1).getParts()).isEmpty();
    }

    @Test
    void emptyAutomaticSelectionReleasesAllPreviousReservations() {
        request.addWork(type(OIL_CHANGE)).addPart(filter(), 2);

        service.replaceAutomatically(REQUEST, List.of());

        verify(stock).adjust(Map.of(FILTER, 2L));
        assertThat(request.getWorks()).isEmpty();
    }

    @Test
    void unconfiguredWorkDoesNotReplaceAssignments() {
        final WorkType current = type(OIL_CHANGE);
        request.addWork(current).addPart(filter(), 1);
        when(workTypes.findWithPartRequirements(List.of(DIAGNOSTICS)))
                .thenReturn(List.of(type(DIAGNOSTICS)));

        assertThatThrownBy(() ->
                service.replaceAutomatically(REQUEST, List.of(DIAGNOSTICS)))
                .isInstanceOf(RepairConflictException.class);
        assertThat(request.getWorks()).hasSize(1);
        verifyNoInteractions(stock);
    }

    @Test
    void rejectsDuplicateWorkCodesInBothModes() {
        final var duplicate = assignment(work(OIL_CHANGE, 1),
                work(OIL_CHANGE, 2));

        assertThatThrownBy(() -> service.replace(REQUEST, duplicate))
                .isInstanceOf(IllegalArgumentException.class);
        final var codes = List.of(OIL_CHANGE, OIL_CHANGE);
        assertThatThrownBy(() -> service.replaceAutomatically(REQUEST, codes))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(stock, workTypes);
    }

    @Test
    void duplicatePartInsideOneWorkDoesNotReachStockService() {
        final RepairWorkInput work = work(OIL_CHANGE, 1);
        final var detail = work.getParts().get(0);
        work.setParts(List.of(detail, detail));
        final var input = assignment(work);

        assertThatThrownBy(() -> service.replace(REQUEST, input))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(stock);
    }

    @Test
    void unknownWorkCodeDoesNotChangeStock() {
        final var input = assignment(work("UNKNOWN", 1));

        assertThatThrownBy(() -> service.replace(REQUEST, input))
                .isInstanceOf(EntityNotFoundException.class);
        verifyNoInteractions(stock);
    }

    @Test
    void insufficientStockLeavesExistingAssignments() {
        final WorkType oil = type(OIL_CHANGE);
        final var previous = request.addWork(oil);
        previous.addPart(filter(), 1);
        when(workTypes.findAllById(Set.of(OIL_CHANGE)))
                .thenReturn(List.of(oil));
        when(stock.adjust(Map.of(FILTER, -9L)))
                .thenThrow(RepairConflictException.class);
        final var input = assignment(work(OIL_CHANGE, 10));

        assertThatThrownBy(() -> service.replace(REQUEST, input))
                .isInstanceOf(RepairConflictException.class);
        assertThat(request.getWorks()).containsExactly(previous);
        assertThat(previous.getParts()).hasSize(1);
    }

    @Test
    void returnsUnusedPartsWithoutDeletingWorkList() {
        request.addWork(type(OIL_CHANGE)).addPart(filter(), 2);

        service.returnUnusedParts(request);

        verify(stock).adjust(Map.of(FILTER, 2L));
        assertThat(request.getWorks()).hasSize(1);
        assertThat(request.getWorks().get(0).getParts()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = RepairRequestStatus.class,
            names = {"COMPLETED", "CANCELLED"})
    void closedRequestCannotAssignOrReturnParts(
            final RepairRequestStatus state) {
        request.setStatus(state);
        final var work = request.addWork(type(OIL_CHANGE));
        work.addPart(filter(), 2);

        assertThatThrownBy(() ->
                service.replaceAutomatically(REQUEST, List.of(OIL_CHANGE)))
                .isInstanceOf(RepairConflictException.class);
        service.returnUnusedParts(request);

        verifyNoInteractions(stock);
        assertThat(work.getParts()).hasSize(1);
    }

    private RepairAssignmentInput assignment(final RepairWorkInput... works) {
        final var input = new RepairAssignmentInput();
        input.setWorks(List.of(works));
        return input;
    }

    private RepairWorkInput work(final String code, final int count) {
        final var part = new PartQuantityInput();
        part.setPartId(FILTER);
        part.setQuantity(BigDecimal.valueOf(count));
        final var work = new RepairWorkInput();
        work.setWorkCode(code);
        work.setParts(List.of(part));
        return work;
    }

    private WorkType type(final String code) {
        final WorkType work = new WorkType();
        ReflectionTestUtils.setField(work, "code", code);
        return work;
    }

    private Part filter() {
        final Part part = new Part();
        part.setId(FILTER);
        return part;
    }
}
