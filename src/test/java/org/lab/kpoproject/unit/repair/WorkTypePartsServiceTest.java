package org.lab.kpoproject.unit.repair;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.lab.kpoproject.dto.repair.WorkTypePartsInput;
import org.lab.kpoproject.dto.repair.WorkTypePartsResponse.PartRequirement;
import org.lab.kpoproject.dto.warehouse.PartQuantityInput;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.WorkType;
import org.lab.kpoproject.repository.PartRepository;
import org.lab.kpoproject.repository.WorkTypeRepository;
import org.lab.kpoproject.service.repair.WorkTypePartsService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkTypePartsServiceTest {

    private static final String CODE = "OIL_CHANGE";
    private static final String FILTER = "oil-filter";

    private final WorkTypeRepository types = mock(WorkTypeRepository.class);
    private final PartRepository parts = mock(PartRepository.class);
    private final WorkTypePartsService service =
            new WorkTypePartsService(types, parts);

    @Test
    void distinguishesMissingConfigurationFromEmptyConfiguration() {
        final WorkType work = new WorkType();
        when(types.findWithPartRequirements(List.of(CODE)))
                .thenReturn(List.of(work));
        when(types.findForUpdate(CODE)).thenReturn(Optional.of(work));

        final var before = service.get(CODE);
        final var input = new WorkTypePartsInput();
        input.setParts(List.of());
        final var after = service.replace(CODE, input);

        assertThat(before.configured()).isFalse();
        assertThat(after.configured()).isTrue();
        assertThat(after.parts()).isEmpty();
    }

    @Test
    void replacesExistingRequirementForKnownPart() {
        final WorkType work = new WorkType();
        work.configureParts(Map.of(FILTER, 1));
        when(types.findForUpdate(CODE)).thenReturn(Optional.of(work));
        when(parts.findAllById(Set.of(FILTER))).thenReturn(List.of(new Part()));

        final var response = service.replace(CODE, input(FILTER));

        verify(types).flush();
        assertThat(response.parts())
                .containsExactly(new PartRequirement(FILTER, 4));
    }

    @Test
    void unknownPartDoesNotRemovePreviousConfiguration() {
        final WorkType work = new WorkType();
        work.configureParts(Map.of(FILTER, 1));
        when(types.findForUpdate(CODE)).thenReturn(Optional.of(work));
        final var input = input("missing");

        assertThatThrownBy(() -> service.replace(CODE, input))
                .isInstanceOf(EntityNotFoundException.class);
        assertThat(work.getPartRequirements()).hasSize(1);
        verify(types, never()).flush();
    }

    private WorkTypePartsInput input(final String id) {
        final var part = new PartQuantityInput();
        part.setPartId(id);
        part.setQuantity(BigDecimal.valueOf(4));
        final var input = new WorkTypePartsInput();
        input.setParts(List.of(part));
        return input;
    }
}
