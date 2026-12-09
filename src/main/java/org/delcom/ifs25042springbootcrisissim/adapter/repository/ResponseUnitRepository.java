package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IResponseUnitRepository;

import java.util.Comparator;
import java.util.List;

public class ResponseUnitRepository extends InMemoryRepository<ResponseUnit, String>
        implements IResponseUnitRepository {

    public ResponseUnitRepository() {
        super(ResponseUnit::getId);
    }

    @Override
    public List<ResponseUnit> findByUserId(String userId) {
        return findAll().stream()
                .filter(u -> u.getUserId().equals(userId))
                .sorted(Comparator.comparing(ResponseUnit::getCreatedAt).reversed())
                .toList();
    }

    @Override
    public List<ResponseUnit> findByAssignedIncidentId(String incidentId) {
        return findAll().stream()
                .filter(u -> incidentId.equals(u.getAssignedIncidentId()))
                .toList();
    }

    @Override
    public List<ResponseUnit> saveAll(List<ResponseUnit> units) {
        for (ResponseUnit unit : units) {
            save(unit);
        }
        return units;
    }
}

