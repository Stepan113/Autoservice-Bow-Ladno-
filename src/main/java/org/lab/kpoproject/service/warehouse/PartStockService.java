package org.lab.kpoproject.service.warehouse;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.warehouse.PartStockResponse;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.mapper.PartMapper;
import org.lab.kpoproject.repository.PartRepository;
import org.lab.kpoproject.utils.Pagination;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PartStockService {

    private final PartRepository parts;
    private final PartMapper mapper;

    public Page<PartStockResponse> getPage(final int page, final int size) {
        return parts.findAllByOrderBySkuAsc(Pagination.of(page, size))
                .map(mapper::toDto);
    }

    public PartStockResponse getById(final String id) {
        final Part part = parts.findById(id)
                .orElseThrow(EntityNotFoundException::new);
        return mapper.toDto(part);
    }
}
