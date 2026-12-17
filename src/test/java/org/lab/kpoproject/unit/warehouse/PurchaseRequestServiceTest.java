package org.lab.kpoproject.unit.warehouse;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestInput;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestItemInput;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.PurchaseRequest;
import org.lab.kpoproject.mapper.PurchaseRequestMapper;
import org.lab.kpoproject.repository.PartRepository;
import org.lab.kpoproject.repository.PurchaseRequestRepository;
import org.lab.kpoproject.service.warehouse.PurchaseRequestService;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PurchaseRequestServiceTest {

    private static final String FILTER = "filter";
    private final PurchaseRequestRepository purchases =
            mock(PurchaseRequestRepository.class);
    private final PartRepository parts = mock(PartRepository.class);
    private final PurchaseRequestService service = new PurchaseRequestService(
            purchases, parts, mock(PurchaseRequestMapper.class));

    @Test
    void createsPurchasePositionWithoutChangingOnHandQuantity() {
        final Part part = filter();
        when(parts.findAllById(List.of(FILTER))).thenReturn(List.of(part));
        when(purchases.save(any(PurchaseRequest.class)))
                .thenAnswer(call -> call.getArgument(0));

        service.create(input(item(FILTER, "7")));

        final var saved = ArgumentCaptor.forClass(PurchaseRequest.class);
        verify(purchases).save(saved.capture());
        assertThat(saved.getValue().getCreatedAt()).isNotNull();
        assertThat(saved.getValue().getItems()).singleElement()
                .satisfies(line -> {
                    assertThat(line.getPart()).isSameAs(part);
                    assertThat(line.getQuantity()).isEqualTo(7);
                });
        assertThat(part.getQuantity()).isEqualTo(3);
    }

    @Test
    void duplicateItemIsRejectedBeforeLoadingStock() {
        final var input = input(item(FILTER, "1"), item(FILTER, "2"));

        assertThatThrownBy(() -> service.create(input))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(parts, purchases);
    }

    @Test
    void unknownPartPreventsSavingAnyPurchasePosition() {
        when(parts.findAllById(List.of(FILTER, "missing")))
                .thenReturn(List.of(filter()));
        final var input = input(item(FILTER, "1"), item("missing", "2"));

        assertThatThrownBy(() -> service.create(input))
                .isInstanceOf(EntityNotFoundException.class);
        verifyNoInteractions(purchases);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.5", "2147483648"})
    void quantityMustBeRepresentableAsAnExactInteger(final String quantity) {
        when(parts.findAllById(List.of(FILTER))).thenReturn(List.of(filter()));
        final var input = input(item(FILTER, quantity));

        assertThatThrownBy(() -> service.create(input))
                .isInstanceOf(ArithmeticException.class);
        verifyNoInteractions(purchases);
    }

    private PurchaseRequestInput input(
            final PurchaseRequestItemInput... items) {
        final var input = new PurchaseRequestInput();
        input.setItems(List.of(items));
        return input;
    }

    private PurchaseRequestItemInput item(
            final String id, final String quantity) {
        final var item = new PurchaseRequestItemInput();
        item.setPartId(id);
        item.setQuantity(new BigDecimal(quantity));
        return item;
    }

    private Part filter() {
        final Part part = new Part();
        part.setId(FILTER);
        part.setQuantity(3);
        return part;
    }
}
