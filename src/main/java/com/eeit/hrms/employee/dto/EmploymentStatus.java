package com.eeit.hrms.employee.dto;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public enum EmploymentStatus {
    ACTIVE("正職", "badge-soft-success", false, true),
    PROBATION("試用期", "badge-soft-warning", false, true),
    PENDING_ONBOARD("待報到", "badge-soft-info", false, false),
    CONTRACT("約聘", "badge-soft-teal", false, true),
    PART_TIME("兼職", "badge-soft-teal", false, true),
    INTERN("實習", "badge-soft-teal", false, true),
    ON_LEAVE("留職停薪", "badge-soft-neutral", false, false),
    SUSPENDED("停職調查", "badge-soft-danger", false, false),
    RESIGNING("離職辦理中", "bg-theme-soft", false, true),
    TERMINATED("離職", "badge-soft-danger", true, false),
    RETIRED("退休", "badge-soft-neutral", true, false);

    public static final List<String> SEPARATED_CODES = List.of(TERMINATED.name(), RETIRED.name());
    public static final List<String> CLOCK_IN_ELIGIBLE_CODES = Arrays.stream(values())
            .filter(EmploymentStatus::isCanClockIn)
            .map(Enum::name)
            .toList();
    public static final Set<String> HR_EDITABLE_CODES = Arrays.stream(values())
            .filter(s -> !s.separated)
            .map(Enum::name)
            .collect(Collectors.toUnmodifiableSet());

    private final String label;
    private final String badgeClass;
    private final boolean separated;
    private final boolean canClockIn;

    EmploymentStatus(String label, String badgeClass, boolean separated, boolean canClockIn) {
        this.label = label;
        this.badgeClass = badgeClass;
        this.separated = separated;
        this.canClockIn = canClockIn;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public boolean isSeparated() {
        return separated;
    }

    public boolean isCanClockIn() {
        return canClockIn;
    }

    public static Optional<EmploymentStatus> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(EmploymentStatus.valueOf(code.trim().toUpperCase()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public static String labelOf(String code) {
        return fromCode(code).map(EmploymentStatus::getLabel).orElse(code != null ? code : "-");
    }

    public static String badgeClassOf(String code) {
        return fromCode(code).map(EmploymentStatus::getBadgeClass).orElse("badge-soft-neutral");
    }

    public static boolean isSeparatedCode(String code) {
        return fromCode(code).map(EmploymentStatus::isSeparated).orElse(false);
    }
}
