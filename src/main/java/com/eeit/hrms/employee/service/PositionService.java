package com.eeit.hrms.employee.service;

import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.dto.PositionDto;
import com.eeit.hrms.employee.entity.Position;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.security.service.AuditLogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PositionService {

    private final PositionRepository positionRepository;
    private final EmployeeRepository employeeRepository;
    private final JdbcTemplate jdbcTemplate;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;

    public PositionService(PositionRepository positionRepository,
                           EmployeeRepository employeeRepository,
                           JdbcTemplate jdbcTemplate,
                           CurrentUserProvider currentUserProvider,
                           AuditLogService auditLogService) {
        this.positionRepository = positionRepository;
        this.employeeRepository = employeeRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.currentUserProvider = currentUserProvider;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<PositionDto> findAll() {
        return positionRepository.findAllByOrderByPositionCodeAsc()
                .stream()
                .map(p -> EmployeeMapper.toPositionDto(
                        p,
                        employeeRepository.countByPosition_PositionIdAndEmploymentStatusNotIn(
                                p.getPositionId(), EmploymentStatus.SEPARATED_CODES)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PositionDto> findActive() {
        return positionRepository.findByIsActiveTrueOrderByPositionCodeAsc()
                .stream()
                .map(p -> EmployeeMapper.toPositionDto(p, 0L))
                .toList();
    }

    @Transactional
    public PositionDto create(PositionDto.SaveRequest req) {
        String code = req.positionCode().trim().toUpperCase();
        if (positionRepository.existsByPositionCodeIgnoreCase(code)) {
            throw new BusinessException("職位代碼 [" + code + "] 已存在，請勿重複建檔");
        }
        Position pos = new Position();
        pos.setPositionCode(code);
        pos.setPositionName(req.positionName().trim());
        pos.setDescription(trimToNull(req.description()));
        pos.setIsActive(true);
        Position saved = positionRepository.save(pos);

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "POSITION_CREATE", "EMP", "positions", String.valueOf(saved.getPositionId()),
                "SUCCESS", null, "新增職位: " + saved.getPositionCode() + " " + saved.getPositionName());
        return EmployeeMapper.toPositionDto(saved, 0L);
    }

    @Transactional
    public PositionDto update(Long id, PositionDto.SaveRequest req) {
        Position pos = positionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("找不到職位 ID: " + id));
        String code = req.positionCode().trim().toUpperCase();
        if (positionRepository.existsByPositionCodeIgnoreCaseAndPositionIdNot(code, id)) {
            throw new BusinessException("職位代碼 [" + code + "] 已被其他職位使用");
        }
        pos.setPositionCode(code);
        pos.setPositionName(req.positionName().trim());
        pos.setDescription(trimToNull(req.description()));
        Position saved = positionRepository.save(pos);

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "POSITION_UPDATE", "EMP", "positions", String.valueOf(saved.getPositionId()),
                "SUCCESS", null, "更新職位資料：" + saved.getPositionCode() + " " + saved.getPositionName());

        long activeCount = employeeRepository.countByPosition_PositionIdAndEmploymentStatusNotIn(
                id, EmploymentStatus.SEPARATED_CODES);
        return EmployeeMapper.toPositionDto(saved, activeCount);
    }

    @Transactional
    public PositionDto toggleActive(Long id, boolean targetActive) {
        Position pos = positionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的職位資料"));

        long activeEmployees = employeeRepository.countByPosition_PositionIdAndEmploymentStatusNotIn(
                id, EmploymentStatus.SEPARATED_CODES);
        if (!targetActive) {
            if (activeEmployees > 0) {
                throw new BusinessException("目前尚有 " + activeEmployees + " 位在職同仁擔任此職位，請先調整職務後再停用");
            }
            long openJobCount = countOpenJobOpeningsByPosition(id);
            if (openJobCount > 0) {
                throw new BusinessException("此職位尚有 " + openJobCount + " 筆招募中職缺，請先關閉職缺後再停用");
            }
        }

        pos.setIsActive(targetActive);
        Position saved = positionRepository.save(pos);
        auditLogService.record(currentUserProvider.getCurrentUserId(),
                targetActive ? "POSITION_ENABLE" : "POSITION_DISABLE", "EMP", "positions",
                String.valueOf(id), "SUCCESS", null,
                (targetActive ? "啟用職位：" : "停用職位：") + saved.getPositionCode());
        return EmployeeMapper.toPositionDto(saved, activeEmployees);
    }

    private long countOpenJobOpeningsByPosition(Long positionId) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT CASE WHEN OBJECT_ID('dbo.job_openings', 'U') IS NOT NULL THEN 1 ELSE 0 END",
                Integer.class);
        if (exists == null || exists == 0) {
            return 0L;
        }
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM job_openings WHERE position_id = ? AND status = 'OPEN'",
                Long.class, positionId);
        return count != null ? count : 0L;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
