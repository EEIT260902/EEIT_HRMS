package com.eeit.hrms.payroll.service;

import com.eeit.hrms.payroll.entity.EmployeeSalaryStructure;
import com.eeit.hrms.payroll.entity.EmployeeSalaryStructureItem;
import com.eeit.hrms.payroll.repository.EmployeeSalaryStructureRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EmployeeSalaryStructureService {

    @Autowired
    private EmployeeSalaryStructureRepository structureRepo;

    public List<EmployeeSalaryStructure> getAllStructures() {
        return structureRepo.findAll();
    }

    @Transactional
    public EmployeeSalaryStructure saveStructure(EmployeeSalaryStructure structure) {
        if (structure.getItems() == null || structure.getItems().isEmpty()) {
            throw new IllegalArgumentException("核薪版本至少必須包含一項薪資明細！");
        }

        // 1. 驗證明細金額不可為負數，並建立雙向關聯
        for (EmployeeSalaryStructureItem item : structure.getItems()) {
            if (item.getAmount() == null || item.getAmount().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("錯誤：核薪項目金額不可為負數！");
            }
            item.setSalaryStructure(structure);
        }

        // 2. 計算新版本號
        List<EmployeeSalaryStructure> history = structureRepo.findByEmployeeIdOrderByVersionDesc(structure.getEmployeeId());
        if (structure.getSalaryStructureId() == null) {
            int nextVersion = history.isEmpty() ? 1 : history.get(0).getVersion() + 1;
            structure.setVersion(nextVersion);
        }

        // 3. 若此版本設為 ACTIVE（生效），自動將該員工原本 ACTIVE 的舊版本改為 INACTIVE
        if ("ACTIVE".equalsIgnoreCase(structure.getStatus())) {
            List<EmployeeSalaryStructure> activeList = structureRepo.findByEmployeeIdAndStatus(structure.getEmployeeId(), "ACTIVE");
            for (EmployeeSalaryStructure old : activeList) {
                if (!old.getSalaryStructureId().equals(structure.getSalaryStructureId())) {
                    old.setStatus("INACTIVE");
                    if (old.getEffectiveTo() == null) {
                        old.setEffectiveTo(structure.getEffectiveFrom());
                    }
                    structureRepo.save(old);
                }
            }
        }

        return structureRepo.save(structure);
    }
}
