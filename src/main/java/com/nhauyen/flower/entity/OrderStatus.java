package com.nhauyen.flower.entity;

public enum OrderStatus {
    PENDING("CHỜ DUYỆT", "bg-yellow-100 text-yellow-800 border border-yellow-200"),
    SHIPPING("ĐANG GIAO", "bg-blue-100 text-blue-700 border border-blue-200"),
    COMPLETED("HOÀN THÀNH", "bg-green-100 text-green-700 border border-green-200"),
    CANCELLED("ĐÃ HỦY", "bg-red-100 text-red-700 border border-red-200");

    private final String label;
    private final String badgeClass;

    OrderStatus(String label, String badgeClass) {
        this.label = label;
        this.badgeClass = badgeClass;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeClass() {
        return badgeClass;
    }

    public static OrderStatus fromInput(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        for (OrderStatus status : values()) {
            if (status.name().equalsIgnoreCase(trimmed) || status.label.equalsIgnoreCase(trimmed)) {
                return status;
            }
        }
        return null;
    }
}
