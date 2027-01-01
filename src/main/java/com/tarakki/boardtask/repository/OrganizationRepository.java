package com.tarakki.boardtask.repository;

import com.tarakki.common.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    boolean existsByOrgIdAndOwnerId(Long orgId, UUID ownerId);
}
