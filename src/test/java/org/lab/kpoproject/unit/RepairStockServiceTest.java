package org.lab.kpoproject.unit;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.exception.RepairConflictException;
import org.lab.kpoproject.repository.PartRepository;
import org.lab.kpoproject.service.warehouse.RepairStockService;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RepairStockServiceTest {

    private static final String ID = "oil-filter";

    private final PartRepository parts = mock(PartRepository.class);
    private final RepairStockService stock = new RepairStockService(parts);

    @Test
    void adjustsOnlyTheDifference() {
        final Part part = stockedPart(5);
        stock.adjust(Map.of(ID, 2L), Map.of(ID, 4L));
        assertThat(part.getQuantity()).isEqualTo(3);
        stock.adjust(Map.of(ID, 4L), Map.of());
        assertThat(part.getQuantity()).isEqualTo(7);
    }

    @Test
    void rejectsNegativeStockAndOverflow() {
        final Part part = stockedPart(1);
        assertThatThrownBy(() -> stock.adjust(Map.of(), Map.of(ID, 2L)))
                .isInstanceOf(RepairConflictException.class);
        part.setQuantity(Integer.MAX_VALUE);
        assertThatThrownBy(() -> stock.adjust(Map.of(ID, 1L), Map.of()))
                .isInstanceOf(RepairConflictException.class);
    }

    @Test
    void emptyAdjustmentDoesNotRequestStockLocks() {
        assertThat(stock.adjust(Map.of(), Map.of())).isEmpty();

        verifyNoInteractions(parts);
    }

    @Test
    void canReserveTheExactAvailableQuantity() {
        final Part part = stockedPart(5);

        assertThat(stock.adjust(Map.of(), Map.of(ID, 5L)))
                .containsEntry(ID, part);
        assertThat(part.getQuantity()).isZero();
    }

    @Test
    void rejectsUnknownParts() {
        assertThatThrownBy(() -> stock.adjust(Map.of(), Map.of(ID, 1L)))
                .isInstanceOf(EntityNotFoundException.class);
    }

    private Part stockedPart(final int quantity) {
        final Part part = new Part();
        part.setId(ID);
        part.setSku("FILTER");
        part.setQuantity(quantity);
        when(parts.findAllForUpdate(Set.of(ID))).thenReturn(List.of(part));
        return part;
    }
}
