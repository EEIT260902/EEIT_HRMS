package com.eeit.hrms.payroll.service;

import com.eeit.hrms.payroll.entity.InsuranceBracket;
import com.eeit.hrms.payroll.repository.InsuranceBracketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class InsuranceBracketService {

    @Autowired
    private InsuranceBracketRepository bracketRepo;

    public List<InsuranceBracket> getAllBrackets() {
        return bracketRepo.findAll();
    }

    public InsuranceBracket saveBracket(InsuranceBracket bracket) {
        if (bracket.getWageTo().compareTo(bracket.getWageFrom()) < 0) {
            throw new IllegalArgumentException("攔截：訖薪不可小於起薪！");
        }
        if (bracket.getEffectiveTo() != null && bracket.getEffectiveTo().isBefore(bracket.getEffectiveFrom())) {
            throw new IllegalArgumentException("攔截：結束日不可早於生效日！");
        }
        return bracketRepo.save(bracket);
    }

    public void deleteBracket(Long id) {
        bracketRepo.deleteById(id);
    }
}
