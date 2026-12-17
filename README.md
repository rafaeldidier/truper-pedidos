# Gestión de pedidos de Truper

Microservicio que administra clientes, productos y pedidos, y los expone como herramientas MCP. Claude Code actúa como agente: entrevista al usuario, reúne los datos que faltan y registra el pedido.

```
Usuario <-> Claude Code --MCP, Streamable HTTP--> Tools -> Service -> Repository -> H2
            entrevista y confirma                 adapta   reglas     JPA           memoria
```

El agente conversa y el servidor decide: las validaciones, los precios y los totales están en Java. El agente no puede enviar el precio ni el total de un pedido.

| Recurso | Dirección |
|---|---|
| Servidor MCP | `http://localhost:8080/mcp` |
| Consola H2 | `http://localhost:8080/h2-console` |

## Requisitos

- **JDK 21.**
- **Claude Code** con sesión iniciada: extensión de VS Code o terminal.
- **Internet** en la primera ejecución, para descargar Maven y las dependencias.
- **Puerto 8080** libre.

No hace falta instalar Maven ni una base de datos.

## Versiones

| Componente | Versión |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Spring AI | 2.1.0 |
| H2 | 2.5.252 |
| Maven (lo descarga el wrapper) | 3.10.2 |
| Claude Code usado en las pruebas | 2.1.347 |

El proyecto se probó en Windows 11.

## Instalación

1. Copia o descomprime el proyecto y abre PowerShell en la carpeta que contiene `pom.xml`.

2. Indica dónde está el JDK 21. Cambia la ruta por la de tu equipo:

   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
   ```

   Este valor solo dura mientras la terminal esté abierta.

3. Comprueba que se use Java 21:

   ```powershell
   .\mvnw.cmd -version
   ```

   El resultado debe incluir `Java version: 21`.

En macOS o Linux, usa `export JAVA_HOME=/ruta/al/jdk-21` y reemplaza `.\mvnw.cmd` por `sh mvnw`.

## Ejecución

```powershell
.\mvnw.cmd spring-boot:run
```

El servidor está listo cuando aparece `Started PedidosApplication`. Deja esa terminal abierta. Para detenerlo, presiona `Ctrl+C`.

**Los datos están en memoria: al detener el servidor se borran.**

## Conexión de Claude Code

El archivo `.mcp.json` incluido ya contiene la conexión.

1. Con el servidor en ejecución, abre una sesión nueva de Claude Code **en la carpeta del proyecto**.
2. Aprueba el servidor `truper` cuando Claude Code lo pregunte.
3. Escribe `/mcp` y comprueba que `truper` aparezca conectado.

Si reinicias el servidor, vuelve a conectar `truper` desde `/mcp`. Claude Code puede pedirte permiso la primera vez que use cada herramienta.

## Herramientas MCP

| Entidad | Herramienta | Uso |
|---|---|---|
| Producto | `listarProductos()` | Muestra el catálogo |
| | `buscarProducto(nombreOCodigo)` | Busca por código o parte del nombre |
| | `crearProducto(codigo, nombre, descripcion, precio)` | Da de alta un producto |
| | `actualizarProducto(id, codigo?, nombre?, descripcion?, precio?)` | Cambia solo los datos enviados |
| | `eliminarProducto(id)` | Elimina un producto sin pedidos |
| Cliente | `listarClientes()` | Muestra los clientes |
| | `buscarCliente(nombreORfc)` | Busca por parte del nombre o del RFC |
| | `crearCliente(nombre, rfc, razonSocial)` | Da de alta un cliente |
| | `actualizarCliente(id, nombre?, rfc?, razonSocial?)` | Cambia solo los datos enviados |
| | `eliminarCliente(id)` | Elimina un cliente sin pedidos |
| Pedido | `crearPedido(clienteId, items[])` | Crea un pedido; cada item lleva `productoId` y `cantidad` |
| | `listarPedidos()` | Muestra los pedidos con detalles y total |
| | `obtenerPedido(id)` | Muestra un pedido |
| | `eliminarPedido(id)` | Elimina un pedido y sus detalles |

`?` indica un dato opcional.

## Demo

Empieza con el servidor recién iniciado y una sesión nueva de Claude Code. Los datos son ficticios. Claude puede redactar las respuestas de otra forma o agrupar preguntas; lo importante es el resultado esperado.

| # | Escribe | Resultado esperado |
|---|---|---|
| 1 | ¿Qué productos hay? | El catálogo está vacío |
| 2 | Regístrame estos productos: MAR-16, Martillo 16 oz, martillo de uña, $100; MAR-20, Martillo 20 oz, martillo de uña, $150; DES-01, Desarmador plano, punta de 1/4, $50.50 | Muestra los datos y pide confirmación |
| 3 | Confirmo | Registra 3 productos |
| 4 | Quiero 2 martillos y 3 desarmadores | Pregunta cuál martillo y para qué cliente |
| 5 | El de 16 oz, y sí, ese desarmador. Es para Ferretería López | No encuentra al cliente; pide RFC y razón social |
| 6 | El RFC es FLO010203AB1 y la razón social Ferretería López SA de CV | Muestra el resumen con total estimado de **$351.50** y pide confirmación |
| 7 | Confirmo | Crea el cliente y el pedido, con total de **$351.50** |
| 8 | Sube el martillo de 16 oz a $120 y muéstrame otra vez el pedido | El catálogo cambia a $120; el pedido sigue en **$351.50** |
| 9 | Elimina el martillo de 16 oz | Pide confirmación o avisa que está en un pedido |
| 10 | Sí, confirmo que elimines el martillo de 16 oz | El servidor lo rechaza porque aparece en un pedido |
| 11 | Deja el martillo como está. Elimina únicamente el pedido; lo confirmo | Elimina el pedido |
| 12 | ¿Qué pedidos hay? | No hay pedidos |

Entre los pasos 8 y 9 puedes ver los datos guardados en la consola H2.

## Consola H2

Con el servidor en ejecución, abre `http://localhost:8080/h2-console` en el navegador y escribe:

| Campo | Valor |
|---|---|
| JDBC URL | `jdbc:h2:mem:truper` |
| User Name | `sa` |
| Password | (vacío) |

Consulta de ejemplo:

```sql
SELECT p.id AS pedido, c.nombre AS cliente, pr.codigo, d.cantidad, d.precio_unitario,
       d.cantidad * d.precio_unitario AS importe
FROM pedidos p
JOIN clientes c ON c.id = p.cliente_id
JOIN pedido_detalles d ON d.pedido_id = p.id
JOIN productos pr ON pr.id = d.producto_id
ORDER BY p.id, d.id;
```

## Pruebas

```powershell
.\mvnw.cmd clean test
```

No hace falta iniciar el servidor. Resultado: **80 pruebas, 0 fallos**.

| Clase | Pruebas | Qué comprueba |
|---|---|---|
| `ProductoServiceTest` | 26 | CRUD, código único, precios inválidos, búsqueda y actualización parcial |
| `ClienteServiceTest` | 30 | CRUD, formato y unicidad del RFC, búsqueda y actualización parcial |
| `PedidoServiceTest` | 13 | Total, precio congelado, validaciones, eliminación de detalles y borrado protegido |
| `McpIntegracionTest` | 10 | Un cliente MCP real recorre por HTTP las 14 herramientas |
| `PedidosApplicationTests` | 1 | La aplicación inicia |

La entrevista depende del modelo, así que no tiene prueba automática. Se verifica con la demo.

## Decisiones

- **Precio congelado:** cada detalle guarda el precio unitario al crear el pedido. Cambiar el catálogo no altera pedidos anteriores.
- **Total calculado:** se obtiene de los detalles y no se almacena, para que no quede desactualizado.
- **Pedido completo o nada:** si un dato es inválido, no se guarda ninguna parte.
- **Borrado protegido:** no se elimina un cliente ni un producto que tenga pedidos.
- **Búsquedas con varias coincidencias:** devuelven la lista completa, para que el agente pregunte.
- **RFC y códigos de producto:** se guardan en mayúsculas y no se repiten.
- **Entrevista definida en el servidor:** las instrucciones MCP están en `application.yml`, por lo que no dependen de la configuración de Claude Code.

## Limitaciones

- **No existe `actualizarPedido`.** Para corregir un pedido hay que eliminarlo y crearlo de nuevo.
- **Los datos se pierden al detener el servidor**, porque H2 está en memoria.
- **No hay autenticación.** El servidor solo acepta conexiones del mismo equipo. Publicarlo en una red exigiría agregar seguridad y desactivar la consola H2.
- **La confirmación previa depende del modelo.** Las instrucciones la piden, pero el servidor no la exige. Las reglas de datos sí las garantiza el servidor.
- **El RFC se valida por formato**, no contra el SAT. El RFC genérico solo puede usarse en un cliente.
- **Las búsquedas distinguen acentos:** "lopez" no encuentra "López".
- **Los montos son en MXN sin IVA.** No se manejan inventario, descuentos ni estados del pedido.

## Estructura

```
.mcp.json                          conexión de Claude Code
pom.xml, mvnw, mvnw.cmd            proyecto y Maven Wrapper
src/main/resources/application.yml puerto, base de datos e instrucciones del agente
src/main/java/mx/truper/pedidos/
  producto/  cliente/  pedido/     entidad, repositorio, servicio, herramientas y DTO
  comun/                           validaciones y error de negocio
src/test/java/mx/truper/pedidos/   pruebas
```

## Problemas frecuentes

| Síntoma | Solución |
|---|---|
| `No compiler is provided in this environment` o `release version 21 not supported` | `JAVA_HOME` no apunta a un JDK 21; repite el paso 2 de la instalación |
| `Port 8080 was already in use` | Cierra el programa que usa el puerto |
| `truper` no aparece en `/mcp` | Abre Claude Code en la carpeta que contiene `.mcp.json` y aprueba el servidor |
| `truper` aparece con error | Inicia el servidor y vuelve a conectarlo desde `/mcp` |
