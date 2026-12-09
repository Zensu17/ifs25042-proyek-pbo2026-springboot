package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentEventRepository;

import java.util.Comparator;
import java.util.List;

public class IncidentEventRepository extends InMemoryRepository<IncidentEvent, String>
        implements IIncidentEventRepository {

    public IncidentEventRepository() {
        super(IncidentEvent::getId);
    }

    @Override
    public List<IncidentEvent> findByIncidentId(String incidentId) {
        if (incidentId == null || incidentId.isBlank()) {
            return List.of();
        }
        return findAll().stream()
                .filter(event -> event.getIncidentId().equals(incidentId))
                .sorted(Comparator.comparing(IncidentEvent::getOccurredAt).reversed()
                        .thenComparing(IncidentEvent::getId))
                .toList();
    }

    @Override
    public void deleteByIncidentId(String incidentId) {
        findByIncidentId(incidentId).forEach(event -> deleteById(event.getId()));
    }
}