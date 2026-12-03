package com.queenbee.api.admin.repository;

import com.queenbee.api.admin.entity.JournalAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface JournalAuditRepository extends JpaRepository<JournalAudit, Long>, JpaSpecificationExecutor<JournalAudit> {

    Page<JournalAudit> findAllByOrderByHorodatageAuditDesc(Pageable pageable);

    List<JournalAudit> findTop1000ByOrderByHorodatageAuditDesc();
}
