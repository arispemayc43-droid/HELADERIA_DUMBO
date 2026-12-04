CREATE TABLE cliente (
    id_cliente  SERIAL PRIMARY KEY,
    nombre      VARCHAR(80)  NOT NULL,
    apellidos   VARCHAR(100) NOT NULL,
    telefono    VARCHAR(20),
    email       VARCHAR(120) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    puntos      INT          NOT NULL DEFAULT 0 CHECK (puntos >= 0)
);

CREATE TABLE mesero (
    id_mesero   SERIAL PRIMARY KEY,
    nombre      VARCHAR(80)  NOT NULL,
    apellidos   VARCHAR(100) NOT NULL,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    cargo       VARCHAR(50)  DEFAULT 'MESERO'
);

CREATE TABLE administrador (
    id_admin    SERIAL PRIMARY KEY,
    nombre      VARCHAR(80)  NOT NULL,
    apellidos   VARCHAR(100) NOT NULL,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL
);

CREATE TABLE mesa (
    id_mesa     SERIAL PRIMARY KEY,
    numero      INT         NOT NULL UNIQUE,
    estado      VARCHAR(20) NOT NULL DEFAULT 'LIBRE' CHECK (estado IN ('LIBRE', 'OCUPADA')),
    capacidad   INT         NOT NULL CHECK (capacidad > 0),
    codigo      VARCHAR(10) NOT NULL UNIQUE
);

CREATE TABLE producto (
    id_producto SERIAL PRIMARY KEY,
    nombre      VARCHAR(100)  NOT NULL,
    categoria   VARCHAR(15)   NOT NULL CHECK (categoria IN ('helados', 'pasteles', 'comidas')),
    descripcion VARCHAR(300),
    tamano      VARCHAR(30),
    precio      NUMERIC(10,2) NOT NULL CHECK (precio >= 0),
    stock       INT           NOT NULL DEFAULT 0 CHECK (stock >= 0),
    imagen      VARCHAR(40),
    etiqueta    VARCHAR(40),
    activo      BOOLEAN       NOT NULL DEFAULT TRUE
);

-- Cliente 1:N Pedido (Realiza) | Mesero 1:N Pedido (Registra) | Mesa 1:N Pedido (Se sirve en)
CREATE TABLE pedido (
    id_pedido       SERIAL PRIMARY KEY,
    fecha           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    metodo_pago     VARCHAR(30),
    tipo            VARCHAR(30)   NOT NULL CHECK (tipo IN ('MESA', 'DELIVERY', 'RECOJO')),
    estado          VARCHAR(20)   NOT NULL DEFAULT 'RECIBIDO'
                    CHECK (estado IN ('RECIBIDO', 'EN_COCINA', 'LISTO', 'ENTREGADO', 'CANCELADO')),
    total           NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (total >= 0),
    pagado          BOOLEAN       NOT NULL DEFAULT FALSE,
    nota            VARCHAR(200),
    nombre_contacto VARCHAR(100),
    telefono        VARCHAR(20),
    direccion       VARCHAR(200),
    id_cliente      INT NOT NULL REFERENCES cliente(id_cliente),
    id_mesero       INT REFERENCES mesero(id_mesero),
    id_mesa         INT REFERENCES mesa(id_mesa),
    CHECK (tipo <> 'MESA' OR id_mesa IS NOT NULL),
    CHECK (tipo <> 'DELIVERY' OR direccion IS NOT NULL)
);

-- Pedido 1:N Detalle (Tiene) | Producto 1:N Detalle (Aparece en)
CREATE TABLE detalle_pedido (
    id_detalle  SERIAL PRIMARY KEY,
    cantidad    INT           NOT NULL CHECK (cantidad > 0),
    subtotal    NUMERIC(10,2) NOT NULL CHECK (subtotal >= 0),
    id_pedido   INT NOT NULL REFERENCES pedido(id_pedido) ON DELETE CASCADE,
    id_producto INT NOT NULL REFERENCES producto(id_producto)
);

-- Cliente 1:N (Solicita) | Admin 1:N (Deriva) | Mesero 1:N (Atiende) | Mesa 1:N (Se hace desde)
CREATE TABLE llamado_mesero (
    id_llamado  SERIAL PRIMARY KEY,
    fecha       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motivo      VARCHAR(100) NOT NULL,
    descripcion TEXT,
    estado      VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE' CHECK (estado IN ('PENDIENTE', 'DERIVADO', 'ATENDIDO')),
    id_cliente  INT REFERENCES cliente(id_cliente),
    id_mesa     INT NOT NULL REFERENCES mesa(id_mesa),
    id_admin    INT REFERENCES administrador(id_admin),
    id_mesero   INT REFERENCES mesero(id_mesero),
    CHECK (estado = 'PENDIENTE' OR (id_admin IS NOT NULL AND id_mesero IS NOT NULL))
);

CREATE INDEX idx_pedido_cliente  ON pedido(id_cliente);
CREATE INDEX idx_pedido_mesero   ON pedido(id_mesero);
CREATE INDEX idx_pedido_mesa     ON pedido(id_mesa);
CREATE INDEX idx_pedido_estado   ON pedido(estado);
CREATE INDEX idx_detalle_pedido  ON detalle_pedido(id_pedido);
CREATE INDEX idx_detalle_prod    ON detalle_pedido(id_producto);
CREATE INDEX idx_llamado_cliente ON llamado_mesero(id_cliente);
CREATE INDEX idx_llamado_mesa    ON llamado_mesero(id_mesa);
CREATE INDEX idx_llamado_estado  ON llamado_mesero(estado);

CREATE VIEW v_ventas_por_dia AS
SELECT fecha::date AS dia, COUNT(*) AS pedidos, SUM(total) AS ventas
FROM pedido WHERE estado <> 'CANCELADO' GROUP BY fecha::date;

CREATE VIEW v_productos_mas_vendidos AS
SELECT p.id_producto, p.nombre, SUM(d.cantidad) AS unidades, SUM(d.subtotal) AS ventas
FROM detalle_pedido d
JOIN producto p ON p.id_producto = d.id_producto
JOIN pedido pe ON pe.id_pedido = d.id_pedido AND pe.estado <> 'CANCELADO'
GROUP BY p.id_producto, p.nombre;

-- DATOS INICIALES
INSERT INTO mesa (numero, capacidad, codigo)
SELECT g, CASE WHEN g <= 4 THEN 2 WHEN g <= 8 THEN 4 WHEN g <= 11 THEN 6 ELSE 8 END,
       'M' || g || '-' || lpad(((g * 7919) % 100)::text, 2, '0')
FROM generate_series(1, 12) g;

-- admin / admin123  y  mesero / mesero123
INSERT INTO administrador (nombre, apellidos, username, password) VALUES
 ('Administrador', 'Dumbo', 'admin', '$2b$10$125rD97XLd9Im.PfIo3PxOlC82yKuxiOHAGsOVnq55ZxQLrql1/z2');
INSERT INTO mesero (nombre, apellidos, username, password) VALUES
 ('Mesero', 'Dumbo', 'mesero', '$2b$10$Iz2XReu2KZ3Tz.CwZr8oSuY3eGlceCKdy1w9cerRE6.8bjgZ9nSpC');

INSERT INTO producto (nombre, categoria, descripcion, precio, stock, imagen, etiqueta) VALUES
 ('Helado de chocolate','helados','Dos bolas de chocolate intenso con salsa de cacao.',15,50,'h1','Favorito'),
 ('Copa Dumbo','helados','Tres sabores, crema batida, frutas y barquillo.',28,50,'h2','La casa'),
 ('Milkshake','helados','Batido espeso de vainilla, frutilla o chocolate.',20,50,'h3',NULL),
 ('Cono de frutilla','helados','Helado cremoso en cono crocante.',10,50,'h4',NULL),
 ('Torta de chocolate','pasteles','Porción húmeda con relleno de dulce de leche.',18,50,'p1','Más pedido'),
 ('Pastel de frutilla','pasteles','Bizcocho suave, crema y frutillas frescas.',18,50,'p2',NULL),
 ('Brownie con helado','pasteles','Brownie tibio con bola de vainilla.',20,50,'p3',NULL),
 ('Rollo de canela','pasteles','Recién horneado con glaseado de vainilla.',10,50,'p4',NULL),
 ('Silpancho','comidas','Carne apanada, arroz, papa, huevo y llajua.',35,50,'c1','Cochabamba'),
 ('Pique macho','comidas','Carne, salchicha, papas, huevo y locoto.',55,50,'c2','Para compartir'),
 ('Sopa de maní','comidas','Clásica boliviana con papas fritas.',22,50,'c3',NULL),
 ('Hamburguesa Dumbo','comidas','Carne, queso, lechuga, tomate y papas.',28,50,'c4',NULL),
 ('Salchipapa','comidas','Papas crocantes, salchicha y salsas de la casa.',20,50,'c5',NULL),
 ('Pizza personal','comidas','Masa fina con queso derretido y orégano.',25,50,'c6',NULL);

SELECT (SELECT COUNT(*) FROM mesa) AS mesas, (SELECT COUNT(*) FROM producto) AS productos,
       (SELECT COUNT(*) FROM mesero) AS meseros, (SELECT COUNT(*) FROM administrador) AS administradores;
