CREATE TABLE IF NOT EXISTS public.m_vendor (
    vendor_id           BIGSERIAL PRIMARY KEY,
    vendor_idf          UUID         NOT NULL UNIQUE,
    vendor_code         VARCHAR(50)  NOT NULL UNIQUE,
    vendor_name         VARCHAR(255) NOT NULL,
    vendor_email        VARCHAR(255) NOT NULL UNIQUE,
    vendor_phone_number VARCHAR(50),
    vendor_address      TEXT,
    vendor_city         VARCHAR(100),
    vendor_country      VARCHAR(100),
    vendor_status       INTEGER,
    vendor_created_by   VARCHAR(255),
    vendor_created_at   TIMESTAMP,
    vendor_updated_by   VARCHAR(255),
    vendor_updated_at   TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_m_vendor_status ON public.m_vendor (vendor_status);
CREATE INDEX IF NOT EXISTS idx_m_vendor_name ON public.m_vendor (vendor_name);
CREATE INDEX IF NOT EXISTS idx_m_vendor_code ON public.m_vendor (vendor_code);
