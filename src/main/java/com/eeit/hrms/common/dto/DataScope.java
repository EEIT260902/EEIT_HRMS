package com.eeit.hrms.common.dto;

public enum DataScope {
    SELF(1, "僅限本人"),
    DIRECT_REPORTS(2, "直屬部屬"),
    ASSIGNED(3, "指定範圍"),
    ALL(4, "全公司");

    private final int rank;
    private final String label;

    DataScope(int rank, String label) {
        this.rank = rank;
        this.label = label;
    }

    public int getRank() {
        return rank;
    }

    public String getLabel() {
        return label;
    }

    public static DataScope max(DataScope a, DataScope b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.rank >= b.rank ? a : b;
    }
}
