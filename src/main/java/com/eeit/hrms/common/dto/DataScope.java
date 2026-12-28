package com.eeit.hrms.common.dto;

/**
 * 角色權限 4 層資料可視範圍（對應 DB CHECK: SELF / DIRECT_REPORTS / ASSIGNED / ALL）。
 * 一人多角色時，同一個 permission_code 的資料範圍取最大聯集（rank 較高者）。
 */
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
