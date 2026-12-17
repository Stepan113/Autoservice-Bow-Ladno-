package org.lab.kpoproject.service.warehouse;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.exception.RepairConflictException;
import org.lab.kpoproject.repository.PartRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RepairStockService {

    private final PartRepository parts;

    @Transactional(propagation = Propagation.MANDATORY)
    public Map<String, Part> adjust(final Map<String, Long> changes) {
        if (changes.isEmpty()) {
            return Map.of();
        }
        final Map<String, Part> partsById = parts
                .findAllForUpdate(changes.keySet()).stream()
                .collect(Collectors.toMap(Part::getId, Function.identity()));
        if (partsById.size() != changes.size()) {
            throw new EntityNotFoundException("Part not found");
        }
        for (final Part part : partsById.values()) {
            final long remaining =
                    part.getQuantity() + changes.get(part.getId());
            updateQuantity(part, remaining);
        }
        return partsById;
    }

    private void updateQuantity(final Part part, final long remaining) {
        if (remaining < 0) {
            throw new RepairConflictException(
                    "Недостаточно деталей с артикулом " + part.getSku());
        }
        if (remaining > Integer.MAX_VALUE) {
            throw new RepairConflictException(
                    "Превышен максимальный остаток для " + part.getSku());
        }
        part.setQuantity((int) remaining);
    }
}
