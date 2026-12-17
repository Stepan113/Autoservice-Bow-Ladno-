package org.lab.kpoproject.service.warehouse;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestInput;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestItemInput;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestResponse;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.PurchaseRequest;
import org.lab.kpoproject.mapper.PurchaseRequestMapper;
import org.lab.kpoproject.repository.PartRepository;
import org.lab.kpoproject.repository.PurchaseRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PurchaseRequestService {

    private final PurchaseRequestRepository requests;
    private final PartRepository parts;
    private final PurchaseRequestMapper mapper;

    @Transactional
    public PurchaseRequestResponse create(final PurchaseRequestInput input) {
        final List<PurchaseRequestItemInput> items = input.getItems();
        final Map<String, Part> partsById = findParts(items);
        final PurchaseRequest request = new PurchaseRequest();
        request.setCreatedAt(Instant.now());
        for (final PurchaseRequestItemInput item : items) {
            request.addItem(
                    partsById.get(item.getPartId()),
                    item.getQuantity().intValueExact());
        }
        return mapper.toDto(requests.save(request));
    }

    public PurchaseRequestResponse getById(final String id) {
        final PurchaseRequest request = requests.findWithItemsById(id)
                .orElseThrow(EntityNotFoundException::new);
        return mapper.toDto(request);
    }

    private Map<String, Part> findParts(
            final List<PurchaseRequestItemInput> items) {
        final List<String> partIds = items.stream()
                .map(PurchaseRequestItemInput::getPartId)
                .toList();
        if (new HashSet<>(partIds).size() != partIds.size()) {
            throw new IllegalArgumentException("Duplicate part in request");
        }
        final Map<String, Part> partsById = parts.findAllById(partIds).stream()
                .collect(Collectors.toMap(Part::getId, Function.identity()));
        if (partsById.size() != partIds.size()) {
            throw new EntityNotFoundException("Part not found");
        }
        return partsById;
    }
}
