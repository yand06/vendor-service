package com.laawe.purchasing.vendor.util;

public final class GeneralHelper {

    public static final String ACTIVE = "ACTIVE";
    public static final String INACTIVE = "INACTIVE";
    public static final String DELETED = "DELETED";
    public static final String ANOMALI = "ANOMALI";

    private GeneralHelper() {
    }

    public static String extractVendorStatus(Integer vendorStatus) {
        if (vendorStatus == null) return ANOMALI;
        return switch (vendorStatus) {
            case 1 -> ACTIVE;
            case 2 -> INACTIVE;
            case 3 -> DELETED;
            default -> ANOMALI;
        };
    }
}
