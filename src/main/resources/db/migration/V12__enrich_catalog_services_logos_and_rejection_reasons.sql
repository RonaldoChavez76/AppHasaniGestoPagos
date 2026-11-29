UPDATE gestopago_catalog_products
SET servicio = 'AT&T',
    id_servicio = '108',
    tipo_front = CASE WHEN product_id IN ('272', '398') THEN '2' ELSE '1' END,
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND product_id IN ('577', '298', '299', '300', '301', '302', '495', '496', '578', '398', '272');

UPDATE gestopago_catalog_products
SET servicio = 'Telcel',
    id_servicio = '133',
    tipo_front = CASE WHEN product_id IN ('5880', '6671', '5878', '6668') THEN '2' ELSE '1' END,
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND (
      product_id IN (
          '582', '403', '404', '405', '406', '407', '408', '409', '410', '7222',
          '20246', '20247', '20302', '20303', '20304', '20305', '20319', '20320',
          '20321', '20322', '20323', '20324', '20325', '20326', '20327', '20328',
          '20329', '20330', '20331', '20332', '20333', '20334', '20335', '20336',
          '20337', '20338', '20339', '20340', '20341', '20342', '20349', '18723',
          '18467', '19598', '19599', '19600', '19602', '19603', '18841', '18842',
          '638', '639', '640', '641', '642', '643', '644', '5760', '7219',
          '543', '544', '545', '546', '547', '548', '552', '7033',
          '19721', '19722', '19723', '5880', '6671', '5878', '6668'
      )
      OR UPPER(name) LIKE '%TELCEL%'
      OR UPPER(name) LIKE '%AMIGO%'
  );

UPDATE gestopago_catalog_products
SET servicio = 'Unefon',
    id_servicio = '116',
    tipo_front = '1',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND (product_id IN ('579', '306', '307', '308', '309', '310', '499', '500', '580') OR UPPER(name) LIKE '%UNEFON%');

UPDATE gestopago_catalog_products
SET servicio = 'Movistar',
    tipo_front = CASE WHEN product_id IN ('5874', '217') THEN '2' ELSE '1' END,
    updated_at = NOW()
WHERE (servicio IS NULL OR BTRIM(servicio) = '')
  AND (
      product_id IN ('373', '374', '375', '376', '377', '378', '379', '380', '381', '382', '383', '384', '385', '386', '387', '388', '5874', '217')
      OR UPPER(name) LIKE '%MOVISTAR%'
  );

UPDATE gestopago_catalog_products
SET servicio = 'Amazon',
    id_servicio = '71',
    tipo_front = '1',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND (product_id IN ('200', '7513', '7516', '7519', '7522', '530', '9978', '9981') OR UPPER(name) LIKE '%AMAZON%');

UPDATE gestopago_catalog_products
SET servicio = 'Netflix',
    id_servicio = '178',
    tipo_front = '1',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND (product_id IN ('7030', '10364', '10331', '7459', '10334', '533') OR UPPER(name) LIKE '%NETFLIX%');

UPDATE gestopago_catalog_products
SET servicio = 'CFE',
    id_servicio = '166',
    tipo_front = '2',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND (product_id IN ('597', '7357') OR UPPER(name) LIKE '%CFE%');

UPDATE gestopago_catalog_products
SET servicio = 'Telmex',
    id_servicio = '107',
    tipo_front = '2',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND (product_id IN ('271', '7270') OR UPPER(name) LIKE '%TELMEX%');

UPDATE gestopago_catalog_products
SET servicio = 'Izzi Telecom',
    id_servicio = '76',
    tipo_front = '2',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND (product_id IN ('205', '520') OR UPPER(name) LIKE '%IZZI%');

UPDATE gestopago_catalog_products
SET servicio = 'Aguakan',
    id_servicio = '56',
    tipo_front = '2',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND product_id = '185';

UPDATE gestopago_catalog_products
SET servicio = 'Aguas de Saltillo',
    id_servicio = '187',
    tipo_front = '2',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND product_id = '656';

UPDATE gestopago_catalog_products
SET servicio = 'Avon',
    id_servicio = '79',
    tipo_front = '2',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND product_id = '209';

UPDATE gestopago_catalog_products
SET servicio = 'Zeta Gas',
    id_servicio = '128',
    tipo_front = '2',
    updated_at = NOW()
WHERE (id_servicio IS NULL OR BTRIM(id_servicio) = '')
  AND product_id = '5265';

UPDATE gestopago_catalog_products
SET servicio = 'App Store',
    tipo_front = '1',
    updated_at = NOW()
WHERE (servicio IS NULL OR BTRIM(servicio) = '')
  AND product_id IN ('12718', '12721', '12724', '12727', '12730');

UPDATE gestopago_transacciones
SET motivo_rechazo = 'Rechazo de GestoPago (código 55 - IP de origen no autorizada): Aunque el portal devolvió ''Origen Valido'', el código 55 con autorización -1 indica que la dirección IP pública actual del servidor no está autorizada en la lista blanca del distribuidor GestoPago. No se realizó ningún cargo a tu cuenta.'
WHERE estado <> 'EXITOSA'
  AND codigo_respuesta = '55'
  AND (
      motivo_rechazo IS NULL
      OR BTRIM(motivo_rechazo) = ''
      OR LOWER(BTRIM(motivo_rechazo)) IN ('origen valido', 'origen válido', 'rechazo de gestopago (código 55): origen valido')
  );

UPDATE gestopago_transacciones
SET motivo_rechazo = 'Rechazo de GestoPago (código 44 - Servicio no asignado al distribuidor): El servicio solicitado no está habilitado en el contrato del distribuidor GestoPago o el identificador de servicio no corresponde a un proveedor activo. No se realizó ningún cargo a tu cuenta.'
WHERE estado <> 'EXITOSA'
  AND codigo_respuesta = '44'
  AND (
      motivo_rechazo IS NULL
      OR BTRIM(motivo_rechazo) = ''
      OR LOWER(BTRIM(motivo_rechazo)) IN ('servicio no asignado', 'rechazo de gestopago (código 44): servicio no asignado')
  );
