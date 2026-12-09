package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentRepository;

import java.util.List;

public class IncidentRepository extends InMemoryRepository<AbstractDisasterIncident, String>
        implements IIncidentRepository {

    public IncidentRepository() {
        super(AbstractDisasterIncident::getId);
    }

    @Override
    public List<AbstractDisasterIncident> findByUserId(String userId, IncidentStatusFilter statusFilter,
                                                       IncidentTypeFilter typeFilter, SortOption sortOption) {
        return findAll().stream()
                .filter(i -> i.getUserId().equals(userId))
                .filter(i -> statusFilter.matches(i.getStatus()))
                .filter(i -> typeFilter.matches(i.getIncidentType()))
                .sorted(sortOption.comparator())
                .toList();
    }

    @Override
    public List<AbstractDisasterIncident> saveAll(List<AbstractDisasterIncident> incidents) {
        for (AbstractDisasterIncident incident : incidents) {
            save(incident);
        }
        return incidents;
    }
}

