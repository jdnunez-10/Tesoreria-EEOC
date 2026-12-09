-- =====================================================================
-- V1__esquema_inicial.sql  ·  Flyway  ·  PostgreSQL
-- Sistema de Tesorería EEOC (Escuela Espírita Orientación Cristiana)
-- Convenciones: dinero NUMERIC(12,2) · estados como VARCHAR + CHECK
-- (se mapean con @Enumerated(EnumType.STRING)) · fechas en TIMESTAMPTZ
-- =====================================================================

-- ---------- CATÁLOGOS BASE -------------------------------------------

CREATE TABLE filial (
  id         SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  codigo     VARCHAR(30)  NOT NULL UNIQUE,
  nombre     VARCHAR(100) NOT NULL UNIQUE,
  ubicacion  VARCHAR(150) NOT NULL,
  es_central BOOLEAN      NOT NULL DEFAULT FALSE,
  activa     BOOLEAN      NOT NULL DEFAULT TRUE
);

-- ---------- PERSONAS Y ACCESO ----------------------------------------

CREATE TABLE hermano (
  id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  nombre_completo       VARCHAR(150) NOT NULL,
  dni                   VARCHAR(15)  NOT NULL,            -- formato 0801-1985-12345
  fecha_nacimiento      DATE         NOT NULL,
  telefono              VARCHAR(20)  NOT NULL,            -- celular / WhatsApp
  correo                VARCHAR(150),                     -- opcional
  direccion             VARCHAR(300) NOT NULL,
  filial_id             SMALLINT     NOT NULL REFERENCES filial(id),
  ref_nombre            VARCHAR(150) NOT NULL,
  ref_telefono          VARCHAR(20)  NOT NULL,
  tipo_miembro          VARCHAR(20)  NOT NULL DEFAULT 'HERMANO',
  estado                VARCHAR(12)  NOT NULL DEFAULT 'ACTIVO',   -- el censo entra directo
  consentimiento_datos  BOOLEAN      NOT NULL DEFAULT FALSE,
  fecha_consentimiento  TIMESTAMPTZ,
  creado_en             TIMESTAMPTZ  NOT NULL DEFAULT now(),
  actualizado_en        TIMESTAMPTZ  NOT NULL DEFAULT now(),
  CONSTRAINT uq_hermano_dni    UNIQUE (dni),
  CONSTRAINT ck_hermano_dni CHECK (dni ~ '^[0-9]{4}-[0-9]{4}-[0-9]{5}$'),
  CONSTRAINT ck_hermano_tipo   CHECK (tipo_miembro IN ('HERMANO','JUNTA_DIRECTIVA')),
  CONSTRAINT ck_hermano_estado CHECK (estado IN ('PENDIENTE','ACTIVO','INACTIVO'))
);

CREATE TABLE usuario (
  id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  hermano_id          BIGINT      NOT NULL UNIQUE REFERENCES hermano(id),
  clave_hash          VARCHAR(100) NOT NULL,              -- BCrypt / Argon2
  rol                 VARCHAR(10) NOT NULL DEFAULT 'HERMANO',
  debe_cambiar_clave  BOOLEAN     NOT NULL DEFAULT FALSE, -- cada hermano define su propia clave
  intentos_fallidos   SMALLINT    NOT NULL DEFAULT 0,
  bloqueado_hasta     TIMESTAMPTZ,
  ultimo_acceso       TIMESTAMPTZ,
  activo              BOOLEAN     NOT NULL DEFAULT TRUE,
  creado_en           TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT ck_usuario_rol CHECK (rol IN ('HERMANO','TESORERO','ADMIN'))
);

-- ---------- CATÁLOGOS FINANCIEROS ------------------------------------

CREATE TABLE cuenta (
  id                SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  codigo            VARCHAR(50)   NOT NULL UNIQUE,
  nombre            VARCHAR(80)   NOT NULL,
  es_cuota_mensual  BOOLEAN       NOT NULL DEFAULT FALSE,
  monto_mensual     NUMERIC(12,2),
  solo_junta        BOOLEAN       NOT NULL DEFAULT FALSE,
  solo_sede_central BOOLEAN       NOT NULL DEFAULT FALSE, -- TRUE = filiales no la pagan a Tesorería General
  solo_tesoreria    BOOLEAN       NOT NULL DEFAULT FALSE, -- TRUE = colectas globales (ofrenda, cocina), oculta al hermano
  activa            BOOLEAN       NOT NULL DEFAULT TRUE,
  CONSTRAINT ck_cuenta_monto CHECK (
    (es_cuota_mensual AND monto_mensual > 0) OR (NOT es_cuota_mensual AND monto_mensual IS NULL))
);

CREATE TABLE cuenta_bancaria (                           -- cuentas oficiales de la Escuela
  id       SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  banco    VARCHAR(80)  NOT NULL,
  tipo     VARCHAR(60)  NOT NULL,
  numero   VARCHAR(30)  NOT NULL,
  titular  VARCHAR(150) NOT NULL,
  activa   BOOLEAN      NOT NULL DEFAULT TRUE,
  CONSTRAINT uq_cuenta_bancaria UNIQUE (banco, numero)
);

CREATE TABLE categoria_gasto (
  id      SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  nombre  VARCHAR(100) NOT NULL UNIQUE,
  activa  BOOLEAN      NOT NULL DEFAULT TRUE
);

-- ---------- BANCO (estado de cuenta importado) -----------------------

CREATE TABLE movimiento_bancario (
  id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  cuenta_bancaria_id   SMALLINT     NOT NULL REFERENCES cuenta_bancaria(id),
  referencia           VARCHAR(60)  NOT NULL,
  fecha                DATE         NOT NULL,
  monto                NUMERIC(12,2) NOT NULL,
  concepto             VARCHAR(250),
  importado_en         TIMESTAMPTZ  NOT NULL DEFAULT now(),
  CONSTRAINT uq_mov_bancario UNIQUE (cuenta_bancaria_id, referencia)
);

-- ---------- PAGOS E INGRESOS -----------------------------------------

CREATE TABLE pago (
  id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  hermano_id              BIGINT        REFERENCES hermano(id), -- NULL permitido solo en cuentas solo_tesoreria
  cuenta_id               SMALLINT      NOT NULL REFERENCES cuenta(id),
  cuenta_bancaria_id      SMALLINT      REFERENCES cuenta_bancaria(id), -- NULL si fue en EFECTIVO
  monto                   NUMERIC(12,2) NOT NULL CHECK (monto > 0),
  canal                   VARCHAR(15)   NOT NULL DEFAULT 'DEPOSITO',
  referencia              VARCHAR(60),                    -- ref. del depósito/transferencia
  descripcion             VARCHAR(250)  NOT NULL,
  fecha_pago              DATE          NOT NULL DEFAULT CURRENT_DATE,
  estado                  VARCHAR(10)   NOT NULL DEFAULT 'PENDIENTE',
  motivo_rechazo          VARCHAR(300),
  numero_recibo           VARCHAR(20)   UNIQUE,           -- se asigna al CONFIRMAR
  comprobante_clave       VARCHAR(200),                   -- foto del depósito (futuro)
  comprobante_tipo        VARCHAR(60),
  movimiento_bancario_id  BIGINT REFERENCES movimiento_bancario(id),
  registrado_por          BIGINT        NOT NULL REFERENCES usuario(id),
  revisado_por            BIGINT REFERENCES usuario(id),
  revisado_en             TIMESTAMPTZ,
  creado_en               TIMESTAMPTZ   NOT NULL DEFAULT now(),
  CONSTRAINT ck_pago_canal   CHECK (canal IN ('DEPOSITO','TRANSFERENCIA','EFECTIVO')),
  CONSTRAINT ck_pago_estado  CHECK (estado IN ('PENDIENTE','CONFIRMADO','RECHAZADO')),
  CONSTRAINT ck_pago_ref     CHECK (canal = 'EFECTIVO' OR referencia IS NOT NULL),
  CONSTRAINT ck_pago_banco   CHECK (canal = 'EFECTIVO' OR cuenta_bancaria_id IS NOT NULL),
  CONSTRAINT ck_pago_rechazo CHECK (estado <> 'RECHAZADO' OR motivo_rechazo IS NOT NULL),
  -- El recibo es obligatorio al confirmar un pago de hermano; los ingresos globales
  -- (ofrenda, cocina: hermano_id NULL) no consumen número de recibo.
  CONSTRAINT ck_pago_recibo  CHECK (hermano_id IS NULL OR (estado = 'CONFIRMADO') = (numero_recibo IS NOT NULL))
);

-- Un mismo depósito puede cubrir varias cuentas, pero no repetirse para el
-- mismo hermano (o ingreso institucional) y cuenta.
CREATE UNIQUE INDEX uq_pago_ref_vigente
  ON pago (upper(referencia), COALESCE(cuenta_bancaria_id, 0), COALESCE(hermano_id, 0), cuenta_id)
  WHERE referencia IS NOT NULL AND estado IN ('PENDIENTE','CONFIRMADO');

-- Meses que el hermano declara pagar (solo cuentas mensuales)
CREATE TABLE pago_mes (
  pago_id  BIGINT   NOT NULL REFERENCES pago(id) ON DELETE CASCADE,
  anio     SMALLINT NOT NULL CHECK (anio BETWEEN 2020 AND 2100),
  mes      SMALLINT NOT NULL CHECK (mes BETWEEN 1 AND 12),
  PRIMARY KEY (pago_id, anio, mes)
);

-- Meses efectivamente pagados (la grilla Ene-Dic). Se llena al confirmar un
-- pago, por importación del Excel histórico o por ajuste manual del tesorero.
CREATE TABLE cuota_mes (
  id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  hermano_id      BIGINT      NOT NULL REFERENCES hermano(id),
  cuenta_id       SMALLINT    NOT NULL REFERENCES cuenta(id),
  anio            SMALLINT    NOT NULL CHECK (anio BETWEEN 2020 AND 2100),
  mes             SMALLINT    NOT NULL CHECK (mes BETWEEN 1 AND 12),
  origen          VARCHAR(15) NOT NULL DEFAULT 'PAGO',
  pago_id         BIGINT REFERENCES pago(id),
  nota            VARCHAR(250),
  registrado_por  BIGINT REFERENCES usuario(id),
  creado_en       TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT uq_cuota_mes     UNIQUE (hermano_id, cuenta_id, anio, mes),
  CONSTRAINT ck_cuota_origen  CHECK (origen IN ('PAGO','AJUSTE_MANUAL','IMPORTACION')),
  CONSTRAINT ck_cuota_pago    CHECK ((origen = 'PAGO') = (pago_id IS NOT NULL))
);

-- Numeración correlativa sin saltos: EEOC-<anio>-<ultimo, 4 dígitos>
CREATE TABLE recibo_contador (
  anio    SMALLINT PRIMARY KEY,
  ultimo  INTEGER  NOT NULL DEFAULT 0
);

-- ---------- GASTOS ---------------------------------------------------

CREATE TABLE gasto (
  id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  fecha              DATE          NOT NULL,
  categoria_id       SMALLINT      NOT NULL REFERENCES categoria_gasto(id),
  descripcion        VARCHAR(250)  NOT NULL,
  monto              NUMERIC(12,2) NOT NULL CHECK (monto > 0),
  comprobante_ref    VARCHAR(100)  NOT NULL,              -- ej. "Fact. ENEE #99281"
  comprobante_clave  VARCHAR(200),                        -- foto/PDF (futuro)
  estado             VARCHAR(10)   NOT NULL DEFAULT 'REGISTRADO',
  motivo_anulacion   VARCHAR(250),
  registrado_por     BIGINT        NOT NULL REFERENCES usuario(id),
  creado_en          TIMESTAMPTZ   NOT NULL DEFAULT now(),
  CONSTRAINT ck_gasto_estado CHECK (estado IN ('REGISTRADO','ANULADO'))
);

-- ---------- NOTIFICACIONES Y AUDITORÍA -------------------------------

CREATE TABLE notificacion (                              -- bandeja de salida con reintentos
  id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  hermano_id     BIGINT      NOT NULL REFERENCES hermano(id),
  pago_id        BIGINT REFERENCES pago(id),
  tipo           VARCHAR(15) NOT NULL,
  canal          VARCHAR(10) NOT NULL,
  destino        VARCHAR(150) NOT NULL,
  estado         VARCHAR(10) NOT NULL DEFAULT 'PENDIENTE',
  intentos       SMALLINT    NOT NULL DEFAULT 0,
  ultimo_error   VARCHAR(300),
  programado_en  TIMESTAMPTZ NOT NULL DEFAULT now(),
  enviado_en     TIMESTAMPTZ,
  creado_en      TIMESTAMPTZ NOT NULL DEFAULT now(),
  CONSTRAINT ck_notif_tipo   CHECK (tipo IN ('RECIBO','CLAVE_TEMPORAL')),
  CONSTRAINT ck_notif_canal  CHECK (canal IN ('CORREO','WHATSAPP','SMS')),
  CONSTRAINT ck_notif_estado CHECK (estado IN ('PENDIENTE','ENVIADO','ERROR'))
);

CREATE TABLE auditoria (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  usuario_id  BIGINT REFERENCES usuario(id),
  accion      VARCHAR(40) NOT NULL,       -- CONFIRMAR_PAGO, RECHAZAR_PAGO, AJUSTE_CUOTA...
  entidad     VARCHAR(40) NOT NULL,
  entidad_id  BIGINT,
  detalle     JSONB,
  ip          VARCHAR(45),
  creado_en   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------- ÍNDICES --------------------------------------------------

CREATE INDEX ix_pago_hermano   ON pago (hermano_id, creado_en DESC);
CREATE INDEX ix_hermano_filial ON hermano (filial_id);
CREATE INDEX ix_pago_estado    ON pago (estado, creado_en DESC);
CREATE INDEX ix_pago_cuenta    ON pago (cuenta_id);
CREATE INDEX ix_cuota_hermano  ON cuota_mes (hermano_id, anio);
CREATE INDEX ix_gasto_fecha    ON gasto (fecha);
CREATE INDEX ix_notif_estado   ON notificacion (estado, programado_en);
CREATE INDEX ix_auditoria_ent  ON auditoria (entidad, entidad_id);

-- ---------- VISTAS PARA REPORTES -------------------------------------

CREATE VIEW v_ingresos_mensuales AS
SELECT date_trunc('month', p.fecha_pago)::date AS mes, c.codigo AS cuenta, SUM(p.monto) AS total
FROM pago p JOIN cuenta c ON c.id = p.cuenta_id
WHERE p.estado = 'CONFIRMADO'
GROUP BY 1, 2;

CREATE VIEW v_egresos_mensuales AS
SELECT date_trunc('month', g.fecha)::date AS mes, cg.nombre AS categoria, SUM(g.monto) AS total
FROM gasto g JOIN categoria_gasto cg ON cg.id = g.categoria_id
WHERE g.estado = 'REGISTRADO'
GROUP BY 1, 2;

-- ---------- DATOS INICIALES ------------------------------------------

INSERT INTO filial (codigo, nombre, ubicacion, es_central) VALUES
  ('CENTRAL_LAS_MESAS', 'Sede Central',                'Aldea Las Mesas',    TRUE),
  ('LUZ_DEL_MAS_ALLA',  'Luz del Más Allá',            'Danlí, El Paraíso',  FALSE),
  ('BERNABE_SALGADO',   'Dr. Bernabé Salgado',         'Nacaome, Valle',     FALSE),
  ('JERONIMO_MURILLO',  'Dr. Jerónimo Murillo Sosa',   'Catacamas, Olancho', FALSE),
  ('LUZ_Y_VERDAD',      'Luz y Verdad',                'Comayagua',          FALSE);

INSERT INTO cuenta (codigo, nombre, es_cuota_mensual, monto_mensual, solo_junta, solo_sede_central, solo_tesoreria) VALUES
  ('CUOTA_VOLUNTARIA',               'Cuota voluntaria',               TRUE,  100.00, FALSE, TRUE,  FALSE),
  ('CUOTA_DIRECTIVOS',               'Cuota de directivos',            TRUE,  100.00, TRUE,  FALSE, FALSE),
  ('PRO_CONSTRUCCION',               'Pro-construcción',               FALSE, NULL,   FALSE, FALSE, FALSE),
  ('DONACIONES_VARIAS',              'Donaciones varias',              FALSE, NULL,   FALSE, FALSE, FALSE),
  ('RIFA',                           'Rifa',                           FALSE, NULL,   FALSE, FALSE, FALSE),
  ('CUOTA_CONTRIBUCION_DIA_ABUELITO','Cuota Contrib. Día del Abuelito',FALSE, NULL,   FALSE, FALSE, FALSE),
  ('VENTA_DE_LIBROS',                'Venta de libros',                FALSE, NULL,   FALSE, FALSE, FALSE),
  ('INGRESOS_OFRENDA_DOMINICAL',     'Ingresos por ofrenda dominical', FALSE, NULL,   FALSE, FALSE, TRUE),
  ('INGRESOS_COCINA',                'Ingresos por cocina',            FALSE, NULL,   FALSE, FALSE, TRUE),
  ('DONACIONES_CONTINGENCIA',        'Donaciones por contingencia',    FALSE, NULL,   FALSE, FALSE, FALSE);

INSERT INTO cuenta_bancaria (banco, tipo, numero, titular) VALUES
  ('BAC Credomatic Honduras', 'Cuenta de Ahorro en Lempiras', '743773491',
   'Marlen Lizbeeth Oyuela Rodriguez'),
  ('BAC Credomatic Honduras', 'Cuenta de Contingencia', '755119871',
   'Marlen Lizbeeth Oyuela Rodriguez');

INSERT INTO categoria_gasto (nombre) VALUES
  ('Servicios públicos (ENEE / UMAPS)'),
  ('Mantenimiento del local'),
  ('Papelería y librería espírita'),
  ('Asistencia social fraterna'),
  ('Insumos de limpieza');

-- ---------- FUNCIONES Y TRIGGERS -------------------------------------

CREATE OR REPLACE FUNCTION fn_validar_elegibilidad_cuenta()
RETURNS TRIGGER AS $$
DECLARE
  v_es_central        BOOLEAN;
  v_tipo_miembro      VARCHAR(20);
  v_solo_sede_central BOOLEAN;
  v_solo_junta        BOOLEAN;
  v_solo_tesoreria    BOOLEAN;
  v_nombre_cuenta     VARCHAR(80);
BEGIN
  SELECT c.solo_sede_central, c.solo_junta, c.solo_tesoreria, c.nombre
    INTO v_solo_sede_central, v_solo_junta, v_solo_tesoreria, v_nombre_cuenta
    FROM cuenta c
   WHERE c.id = NEW.cuenta_id;

  -- Validar si la cuenta exige un hermano asociado o es una colecta global de tesorería
  IF NEW.hermano_id IS NULL AND NOT v_solo_tesoreria THEN
    RAISE EXCEPTION 'La cuenta "%" requiere asociar un hermano registrado en el censo.', v_nombre_cuenta
      USING ERRCODE = 'not_null_violation';
  END IF;

  IF NEW.hermano_id IS NOT NULL THEN
    SELECT f.es_central, h.tipo_miembro
      INTO v_es_central, v_tipo_miembro
      FROM hermano h
      JOIN filial f ON f.id = h.filial_id
     WHERE h.id = NEW.hermano_id;

    IF v_solo_sede_central AND NOT v_es_central THEN
      RAISE EXCEPTION 'La cuenta "%" aplica únicamente a hermanos de la Sede Central (Aldea Las Mesas). Los hermanos de filiales solo pueden aportar a las demás cuentas.', v_nombre_cuenta
        USING ERRCODE = 'check_violation';
    END IF;

    IF v_solo_junta AND v_tipo_miembro <> 'JUNTA_DIRECTIVA' THEN
      RAISE EXCEPTION 'La cuenta "%" está restringida a miembros de la Junta Directiva.', v_nombre_cuenta
        USING ERRCODE = 'check_violation';
    END IF;
  END IF;

  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Protege tanto el registro de pagos como la grilla anual de cuotas
CREATE TRIGGER trg_pago_validar_cuenta
  BEFORE INSERT OR UPDATE OF hermano_id, cuenta_id ON pago
  FOR EACH ROW
  EXECUTE FUNCTION fn_validar_elegibilidad_cuenta();

CREATE TRIGGER trg_cuota_mes_validar_cuenta
  BEFORE INSERT OR UPDATE OF hermano_id, cuenta_id ON cuota_mes
  FOR EACH ROW
  EXECUTE FUNCTION fn_validar_elegibilidad_cuenta();