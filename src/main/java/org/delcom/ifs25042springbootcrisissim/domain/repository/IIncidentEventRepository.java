package org.delcom.ifs25042springbootcrisissim.domain.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;

import java.util.List;

public interface IIncidentEventRepository extends IRepository<IncidentEvent, String> {

    List<IncidentEvent> findByIncidentId(String incidentId);

    void deleteByIncidentId(String incidentId);
}