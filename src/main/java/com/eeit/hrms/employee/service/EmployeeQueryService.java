package com.eeit.hrms.employee.service;

import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.PositionDto;

import java.util.List;
import java.util.Optional;

/**
 * 模組 A 對外提供之跨模組唯讀查詢契約（供模組 B / C / D 注入呼叫）。
 */
public interface EmployeeQueryService {

    /**
     * 依門禁卡號 card_uid 查詢在職員工（供模組 B 考勤打卡呼叫）。
     */
    Optional<EmployeeSummaryDto> findActiveByCardUid(String cardUid);

    /**
     * 依直屬主管 employeeId 查詢直屬在職團隊成員（供模組 B 考勤／請假簽核呼叫）。
     */
    List<EmployeeSummaryDto> findDirectReportsByManagerId(Long managerId);

    /**
     * 依員工 ID 查詢員工摘要（供模組 B / C / D 呼叫）。
     */
    Optional<EmployeeSummaryDto> findEmployeeById(Long employeeId);

    /**
     * 查詢所有啟用中部門清單（供模組 D 開立職缺 / 模組 C 薪資報表呼叫）。
     */
    List<DepartmentDto> findActiveDepartments();

    /**
     * 查詢所有啟用中職位清單（供模組 D 開立職缺 / 模組 C 呼叫）。
     */
    List<PositionDto> findActivePositions();

    /**
     * 查詢所有在職員工清單（排除 TERMINATED，供模組 C 計薪 / 模組 D 指派面試官呼叫）。
     */
    List<EmployeeSummaryDto> findActiveEmployees();
}
