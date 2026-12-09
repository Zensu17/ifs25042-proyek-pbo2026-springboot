package org.delcom.ifs25042springbootcrisissim.domain.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;

import java.util.List;

public interface IResponseUnitRepository extends IRepository<ResponseUnit, String> {

    List<ResponseUnit> findByUserId(String userId);

    List<ResponseUnit> findByAssignedIncidentId(String incidentId);

    List<ResponseUnit> saveAll(List<ResponseUnit> units);
}

