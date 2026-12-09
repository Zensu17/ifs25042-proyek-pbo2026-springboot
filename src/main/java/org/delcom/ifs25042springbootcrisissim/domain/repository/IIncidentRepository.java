package org.delcom.ifs25042springbootcrisissim.domain.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;

import java.util.List;

public interface IIncidentRepository extends IRepository<AbstractDisasterIncident, String> {

    List<AbstractDisasterIncident> findByUserId(
            String userId,
            IncidentStatusFilter statusFilter,
            IncidentTypeFilter typeFilter,
            SortOption sortOption
    );

    List<AbstractDisasterIncident> saveAll(List<AbstractDisasterIncident> incidents);
}

