package com.queenbee.api.admin.repository;

import com.queenbee.api.admin.entity.JournalAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface JournalAuditRepository extends JpaRepository<JournalAudit, Long>, JpaSpecificationExecutor<JournalAudit> {

    Page<JournalAudit> findAllByOrderByHorodatageAuditDesc(Pageable pageable);

    List<JournalAudit> findTop1000ByOrderByHorodatageAuditDesc();

    Page<JournalAudit> findByIdUtilisateurAndActionNotInOrderByHorodatageAuditDesc(
            UUID idUtilisateur, Collection<String> hiddenActions, Pageable pageable);
}
