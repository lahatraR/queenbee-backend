package com.queenbee.api.auth.service;

import com.queenbee.api.admin.entity.JournalAudit;
import com.queenbee.api.admin.repository.JournalAuditRepository;
import com.queenbee.api.auth.dto.ActivityResponse;
import com.queenbee.api.common.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** The signed-in user's own history, read from the audit log (profile screen). */
@Service
public class ActivityService {

    static final int MAX_PAGE_SIZE = 100;

    private final JournalAuditRepository journalAuditRepository;

    public ActivityService(JournalAuditRepository journalAuditRepository) {
        this.journalAuditRepository = journalAuditRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityResponse> history(UUID userId, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE));
        Page<JournalAudit> entries = journalAuditRepository
                .findByIdUtilisateurAndActionNotInOrderByHorodatageAuditDesc(
                        userId, TypeActivite.HIDDEN_ACTIONS, request);
        return PageResponse.from(entries, entries.getContent().stream().map(ActivityResponse::from).toList());
    }
}
