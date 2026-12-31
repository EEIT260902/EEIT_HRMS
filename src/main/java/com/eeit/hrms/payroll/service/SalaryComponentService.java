package com.eeit.hrms.payroll.service;

import com.eeit.hrms.payroll.entity.SalaryComponent;
import com.eeit.hrms.payroll.repository.EmployeeSalaryStructureItemRepository;
import com.eeit.hrms.payroll.repository.SalaryComponentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

@Service
public class SalaryComponentService {

    @Autowired
    private SalaryComponentRepository componentRepo;

    @Autowired
    private EmployeeSalaryStructureItemRepository structureItemRepo; // 注入核薪明細查詢

    public List<SalaryComponent> getAllComponents() {
        return componentRepo.findAll();
    }

    public SalaryComponent saveComponent(SalaryComponent component) {
        if (component.getDefaultAmount() == null || component.getDefaultAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("錯誤：預設金額不可為負數！");
        }
        return componentRepo.save(component);
    }

    public void deleteComponent(Long componentId) {
        SalaryComponent target = componentRepo.findById(componentId)
                .orElseThrow(() -> new IllegalArgumentException("找不到該薪資項目"));

        // 1. 保護核心本薪不可刪
        if ("BASE".equalsIgnoreCase(target.getComponentCode())) {
            throw new IllegalStateException("攔截：核心項目「本薪 (BASE)」禁止刪除！");
        }

        // 2. 檢查是否已被員工核薪版本引用（已引用禁硬刪！）
        if (structureItemRepo.existsByComponentId(componentId)) {
            throw new IllegalStateException("攔截：此項目已被員工核薪版本引用，禁止刪除！請改為「停用」狀態。");
        }

        // 通過檢查才允許真正從資料庫刪除
        componentRepo.delete(target);
    }
}
