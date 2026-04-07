-- Lusan POS — Initial Schema
-- Flyway migration V1

CREATE TABLE IF NOT EXISTS usuarios (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    nombre_completo VARCHAR(200) NOT NULL,
    rol             VARCHAR(20)  NOT NULL DEFAULT 'CAJERO',
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS stock_items (
    id           BIGSERIAL PRIMARY KEY,
    sku_id       VARCHAR(50)    NOT NULL,
    nombre       VARCHAR(200)   NOT NULL,
    categoria    VARCHAR(100),
    codigo_barra VARCHAR(50),
    location_id  BIGINT         NOT NULL DEFAULT 0,
    cantidad     INTEGER        NOT NULL DEFAULT 0,
    precio_venta NUMERIC(15,2)  NOT NULL,
    precio_costo NUMERIC(15,2),
    version      BIGINT         NOT NULL DEFAULT 0,
    UNIQUE (sku_id, location_id)
);
CREATE INDEX idx_stock_sku ON stock_items(sku_id);
CREATE INDEX idx_stock_barcode ON stock_items(codigo_barra);

CREATE TABLE IF NOT EXISTS cufd_log (
    id              BIGSERIAL PRIMARY KEY,
    cufd            VARCHAR(100) NOT NULL UNIQUE,
    codigo_control  VARCHAR(100),
    cuis            VARCHAR(100),
    fecha_vigencia  TIMESTAMP,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS sales (
    id                  BIGSERIAL PRIMARY KEY,
    pos_terminal_id     VARCHAR(50),
    cashier_user_id     VARCHAR(100),
    nit_cliente         VARCHAR(20),
    nombre_cliente      VARCHAR(200),
    monto_total         NUMERIC(15,2) NOT NULL,
    descuento_adicional NUMERIC(15,2) DEFAULT 0,
    codigo_metodo_pago  INTEGER       DEFAULT 1,
    status              VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    cuf                 VARCHAR(100),
    codigo_recepcion    VARCHAR(100),
    siat_status         VARCHAR(20),
    created_at          TIMESTAMP     NOT NULL DEFAULT NOW(),
    completed_at        TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sale_lines (
    id              BIGSERIAL PRIMARY KEY,
    sale_id         BIGINT        NOT NULL REFERENCES sales(id),
    sku_id          VARCHAR(50)   NOT NULL,
    descripcion     VARCHAR(200)  NOT NULL,
    cantidad        NUMERIC(10,2) NOT NULL,
    precio_unitario NUMERIC(15,2) NOT NULL,
    monto_descuento NUMERIC(15,2) DEFAULT 0,
    sub_total       NUMERIC(15,2) NOT NULL
);

CREATE TABLE IF NOT EXISTS issued_invoices (
    id               BIGSERIAL PRIMARY KEY,
    cuf              VARCHAR(100) UNIQUE,
    cufd             VARCHAR(100) NOT NULL,
    cuis             VARCHAR(100),
    nit_emisor       BIGINT,
    nit_cliente      VARCHAR(20),
    nombre_cliente   VARCHAR(200),
    fecha_emision    TIMESTAMP,
    monto_total      NUMERIC(15,2),
    siat_status      VARCHAR(20),
    codigo_recepcion VARCHAR(100),
    error_message    VARCHAR(500),
    contingency      BOOLEAN DEFAULT FALSE,
    xml_firmado      TEXT,
    created_at       TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_inv_nit    ON issued_invoices(nit_cliente);
CREATE INDEX idx_inv_status ON issued_invoices(siat_status);

CREATE TABLE IF NOT EXISTS outbox_events (
    id            BIGSERIAL PRIMARY KEY,
    event_type    VARCHAR(100) NOT NULL,
    aggregate_id  VARCHAR(100),
    payload_json  TEXT         NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW(),
    delivered_at  TIMESTAMP,
    retry_count   INTEGER      NOT NULL DEFAULT 0
);
CREATE INDEX idx_outbox_status ON outbox_events(status);
