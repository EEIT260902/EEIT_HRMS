package com.eeit.hrms.employee.service;

import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.dto.JobHistoryDto;
import com.eeit.hrms.employee.dto.PositionDto;
import com.eeit.hrms.employee.dto.ResignationDto;
import com.eeit.hrms.employee.entity.Department;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.entity.EmployeeJobHistory;
import com.eeit.hrms.employee.entity.Position;
import com.eeit.hrms.employee.entity.ResignationRequest;

public final class EmployeeMapper {

    private EmployeeMapper() {
    }

    public static DepartmentDto toDepartmentDto(Department d, long activeEmpCount) {
        return new DepartmentDto(
                d.getDepartmentId(),
                d.getDepartmentCode(),
                d.getDepartmentName(),
                d.getLocation(),
                d.getIsActive(),
                activeEmpCount,
                d.getUpdatedAt()
        );
    }

    public static PositionDto toPositionDto(Position p, long activeEmpCount) {
        return new PositionDto(
                p.getPositionId(),
                p.getPositionCode(),
                p.getPositionName(),
                p.getDescription(),
                p.getIsActive(),
                activeEmpCount,
                p.getUpdatedAt()
        );
    }

    public static String genderLabelOf(String gender) {
        if ("MALE".equalsIgnoreCase(gender)) {
            return "男";
        }
        if ("FEMALE".equalsIgnoreCase(gender)) {
            return "女";
        }
        return "未設定";
    }

    public static EmployeeSummaryDto toEmployeeSummaryDto(Employee e, String avatarUrl) {
        Department dept = e.getDepartment();
        Position pos = e.getPosition();
        Employee mgr = e.getManager();
        String status = e.getEmploymentStatus();
        return new EmployeeSummaryDto(
                e.getEmployeeId(),
                e.getEmployeeNo(),
                e.getFullName(),
                e.getGender(),
                genderLabelOf(e.getGender()),
                e.getEmail(),
                e.getPhone(),
                dept != null ? dept.getDepartmentId() : null,
                dept != null ? dept.getDepartmentCode() : null,
                dept != null ? dept.getDepartmentName() : null,
                pos != null ? pos.getPositionId() : null,
                pos != null ? pos.getPositionCode() : null,
                pos != null ? pos.getPositionName() : null,
                mgr != null ? mgr.getEmployeeId() : null,
                mgr != null ? mgr.getFullName() : null,
                e.getHireDate(),
                e.getTerminationDate(),
                e.getCardUid(),
                status,
                EmploymentStatus.labelOf(status),
                EmploymentStatus.badgeClassOf(status),
                avatarUrl,
                e.getEmergencyContactName(),
                e.getEmergencyContactRelation(),
                e.getEmergencyContactPhone()
        );
    }

    public static JobHistoryDto toJobHistoryDto(EmployeeJobHistory h) {
        Employee emp = h.getEmployee();
        return new JobHistoryDto(
                h.getHistoryId(),
                emp.getEmployeeId(),
                emp.getEmployeeNo(),
                emp.getFullName(),
                h.getChangeType(),
                h.getEffectiveDate(),
                h.getOldDepartment() != null ? h.getOldDepartment().getDepartmentName() : null,
                h.getNewDepartment() != null ? h.getNewDepartment().getDepartmentName() : null,
                h.getOldPosition() != null ? h.getOldPosition().getPositionName() : null,
                h.getNewPosition() != null ? h.getNewPosition().getPositionName() : null,
                h.getOldManager() != null ? h.getOldManager().getFullName() : null,
                h.getNewManager() != null ? h.getNewManager().getFullName() : null,
                h.getReason(),
                h.getChangedBy(),
                h.getCreatedAt()
        );
    }

    public static ResignationDto toResignationDto(ResignationRequest r, String avatarUrl) {
        Employee e = r.getEmployee();
        Employee mgr = e.getManager();
        return new ResignationDto(
                r.getRequestId(),
                e.getEmployeeId(),
                e.getEmployeeNo(),
                e.getFullName(),
                avatarUrl,
                e.getDepartment() != null ? e.getDepartment().getDepartmentName() : null,
                e.getPosition() != null ? e.getPosition().getPositionName() : null,
                mgr != null ? mgr.getEmployeeId() : null,
                mgr != null ? mgr.getFullName() : null,
                e.getEmploymentStatus(),
                r.getResignationType(),
                r.getExpectedLastDay(),
                r.getReason(),
                r.getHandoverNotes(),
                r.getStatus(),
                r.getReviewedBy(),
                r.getReviewedAt(),
                r.getReviewComment(),
                r.getCreatedAt()
        );
    }
}
