package com.infosys.vms.service;

import com.infosys.vms.entity.AuditLog;
import com.infosys.vms.entity.User;
import com.infosys.vms.enums.AuditAction;
import com.infosys.vms.repository.AuditLogRepository;
import com.infosys.vms.dto.response.AuditLogResponseDTO;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ModelMapper modelMapper;

    @Async
    @Transactional
    public void log(User user, AuditAction action, String entityType, Long entityId,
                    String oldValue, String newValue, String ipAddress) {
        if (user == null) return;
        AuditLog log = AuditLog.builder()
                .userId(user.getId())
                .userName(user.getName())
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .oldValue(oldValue)
                .newValue(newValue)
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(log);
    }

    @Async
    public void logAnonymous(String userName, AuditAction action, String entityType, Long entityId,
                             String details, String ipAddress) {
        AuditLog log = AuditLog.builder()
                .userId(0L)
                .userName(userName == null ? "anonymous" : userName)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .newValue(details)
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(log);
    }

    public Page<AuditLogResponseDTO> getLogs(String entityType, Long userId, AuditAction action,
                                             LocalDateTime from, LocalDateTime to, Pageable pageable) {
        LocalDateTime fromTime = from != null ? from : LocalDateTime.now().minusYears(10);
        LocalDateTime toTime = to != null ? to : LocalDateTime.now().plusDays(1);
        Page<AuditLog> page = auditLogRepository.findByFilters(entityType, userId, action, fromTime, toTime, pageable);
        return page.map(this::toDto);
    }

    /** Returns all audit entries for a given entity (ordered oldest → newest). */
    public List<AuditLog> findForEntity(String entityType, Long entityId,
                                        LocalDateTime from, LocalDateTime to) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByTimestampAsc(entityType, entityId).stream()
                .filter(l -> (from == null || !l.getTimestamp().isBefore(from))
                        && (to == null || !l.getTimestamp().isAfter(to)))
                .toList();
    }

    public List<AuditLog> getAllForExport(String entityType, Long userId, AuditAction action,
                                          LocalDateTime from, LocalDateTime to) {
        LocalDateTime fromTime = from != null ? from : LocalDateTime.now().minusYears(10);
        LocalDateTime toTime = to != null ? to : LocalDateTime.now().plusDays(1);
        return auditLogRepository.findAllByFilters(entityType, userId, action, fromTime, toTime);
    }

    private AuditLogResponseDTO toDto(AuditLog log) {
        return modelMapper.map(log, AuditLogResponseDTO.class);
    }
}
