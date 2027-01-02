package com.eeit.hrms.common.service;

import com.eeit.hrms.common.dto.LeaveBalanceItemDto;

import java.time.LocalDate;
import java.util.List;

public interface LeaveBalanceSummaryProvider {

    List<LeaveBalanceItemDto> getPersonalLeaveBalances(Long employeeId, LocalDate hireDate);
}
