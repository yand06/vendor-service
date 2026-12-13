package com.laawe.purchasing.vendor.constant;

public class AppConstant {

    public static final String BASE_API_URL = "/api/v1/vendor";
    public static final String VENDORS_API = "/vendors";
    public static final String VENDOR_BY_IDF_API = "/vendors/{idf}";

    public static final String PUBLIC = "public";

    /* M_VENDOR TABLE */
    public static final String TABLE_VENDOR = "m_vendor";
    public static final String VENDOR_ID = "vendor_id";
    public static final String VENDOR_IDF = "vendor_idf";
    public static final String VENDOR_CODE = "vendor_code";
    public static final String VENDOR_NAME = "vendor_name";
    public static final String VENDOR_EMAIL = "vendor_email";
    public static final String VENDOR_PHONE_NUMBER = "vendor_phone_number";
    public static final String VENDOR_ADDRESS = "vendor_address";
    public static final String VENDOR_CITY = "vendor_city";
    public static final String VENDOR_COUNTRY = "vendor_country";
    public static final String VENDOR_STATUS = "vendor_status";
    public static final String VENDOR_CREATED_BY = "vendor_created_by";
    public static final String VENDOR_CREATED_AT = "vendor_created_at";
    public static final String VENDOR_UPDATED_BY = "vendor_updated_by";
    public static final String VENDOR_UPDATED_AT = "vendor_updated_at";

    public static final String HEADER_X_USER_ID = "X-User-ID";
    public static final String HEADER_X_USER_NAME = "X-User-Name";
    public static final String HEADER_X_USER_ROLES = "X-User-Roles";
    public static final String ROLE_PREFIX = "ROLE_";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_SUPERUSER = "SUPERUSER";

    public static final Integer STATUS_ACTIVE = 1;
    public static final Integer STATUS_INACTIVE = 2;
    public static final Integer STATUS_DELETED = 3;

    public static final String ACTION_VENDOR_CREATED = "VENDOR_CREATED";
    public static final String ACTION_VENDOR_UPDATED = "VENDOR_UPDATED";
    public static final String ACTION_VENDOR_DELETED = "VENDOR_DELETED";

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    public static final String SERVICE_NAME = "VENDOR-SERVICE";
    public static final String TEXT = "TEXT";
}
