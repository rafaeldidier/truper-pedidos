package mx.truper.pedidos;

import java.util.List;
import java.util.Map;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import mx.truper.pedidos.cliente.ClienteRepository;
import mx.truper.pedidos.pedido.PedidoRepository;
import mx.truper.pedidos.producto.ProductoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.assertj.core.api.Assertions.assertThat;

/** Recorre el servidor como lo hace un agente: un cliente MCP real por HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "spring.datasource.url=jdbc:h2:mem:mcp-integracion;DB_CLOSE_DELAY=-1")
class McpIntegracionTest {

	@LocalServerPort
	private int puerto;

	@Autowired
	private ProductoRepository productos;

	@Autowired
	private ClienteRepository clientes;

	@Autowired
	private PedidoRepository pedidos;

	private McpSyncClient cliente;

	@BeforeEach
	void conectar() {
		pedidos.deleteAll();
		productos.deleteAll();
		clientes.deleteAll();
		cliente = McpClient
			.sync(HttpClientStreamableHttpTransport.builder("http://localhost:" + puerto).endpoint("/mcp").build())
			.build();
		cliente.initialize();
	}

	@AfterEach
	void desconectar() {
		cliente.close();
	}

	@Test
	void descubreLasCatorceHerramientas() {
		assertThat(cliente.listTools().tools()).extracting(Tool::name)
			.containsExactlyInAnyOrder("crearProducto", "listarProductos", "buscarProducto",
					"actualizarProducto", "eliminarProducto", "crearCliente", "listarClientes", "buscarCliente",
					"actualizarCliente", "eliminarCliente", "crearPedido", "listarPedidos", "obtenerPedido",
					"eliminarPedido");
	}

	@Test
	void entregaLasInstruccionesDeLaEntrevistaSinExcederElLimiteDeClaudeCode() {
		assertThat(cliente.getServerInstructions()).contains("Busca antes de crear", "No inventes", "confirme")
			.hasSizeLessThanOrEqualTo(4096);
	}

	@Test
	void elCatalogoComienzaVacioYMuestraElProductoCreado() {
		assertThat(texto(llamar("listarProductos", Map.of()))).isEqualTo("[]");

		CallToolResult creado = llamar("crearProducto", Map.of("codigo", "MAR-16", "nombre", "Martillo 16 oz",
				"descripcion", "Martillo de uña", "precio", 100));

		assertThat(creado.isError()).isNotEqualTo(true);
		assertThat(texto(llamar("listarProductos", Map.of()))).contains("MAR-16", "Martillo de uña", "100.00");
	}

	@Test
	void unaReglaIncumplidaLlegaAlAgenteComoError() {
		CallToolResult resultado = llamar("crearProducto",
				Map.of("codigo", "MAR-16", "nombre", "Martillo", "descripcion", "De uña", "precio", 0));

		assertThat(resultado.isError()).isTrue();
		assertThat(texto(resultado)).contains("El precio debe ser mayor que 0");
		assertThat(productos.count()).isZero();
	}

	@Test
	void buscaActualizaYEliminaUnProducto() {
		llamar("crearProducto", Map.of("codigo", "MAR-16", "nombre", "Martillo 16 oz", "descripcion",
				"Martillo de uña", "precio", 100));
		Long id = productos.findAll().getFirst().getId();

		assertThat(texto(llamar("buscarProducto", Map.of("nombreOCodigo", "martillo")))).contains("MAR-16");

		CallToolResult actualizado = llamar("actualizarProducto", Map.of("id", id, "precio", 120));
		assertThat(actualizado.isError()).isNotEqualTo(true);
		assertThat(texto(actualizado)).contains("MAR-16", "Martillo 16 oz", "Martillo de uña", "120.00");

		assertThat(llamar("eliminarProducto", Map.of("id", id)).isError()).isNotEqualTo(true);
		assertThat(texto(llamar("listarProductos", Map.of()))).isEqualTo("[]");
	}

	@Test
	void unProductoInexistenteLlegaAlAgenteComoError() {
		CallToolResult resultado = llamar("eliminarProducto", Map.of("id", 999));

		assertThat(resultado.isError()).isTrue();
		assertThat(texto(resultado)).contains("No existe un producto con id 999");
	}

	@Test
	void recorreElCrudDeClientes() {
		assertThat(texto(llamar("listarClientes", Map.of()))).isEqualTo("[]");

		CallToolResult creado = llamar("crearCliente", Map.of("nombre", "Ferretería López", "rfc", "flo010203ab1",
				"razonSocial", "Ferretería López SA de CV"));
		assertThat(creado.isError()).isNotEqualTo(true);
		Long id = clientes.findAll().getFirst().getId();

		assertThat(texto(llamar("buscarCliente", Map.of("nombreORfc", "lópez")))).contains("FLO010203AB1");

		assertThat(texto(llamar("actualizarCliente", Map.of("id", id, "nombre", "López Centro"))))
			.contains("López Centro", "FLO010203AB1", "Ferretería López SA de CV");

		assertThat(llamar("eliminarCliente", Map.of("id", id)).isError()).isNotEqualTo(true);
		assertThat(texto(llamar("listarClientes", Map.of()))).isEqualTo("[]");
	}

	@Test
	void losErroresDeClientesLleganAlAgente() {
		CallToolResult rfcInvalido = llamar("crearCliente",
				Map.of("nombre", "López", "rfc", "ABC", "razonSocial", "López SA"));
		assertThat(rfcInvalido.isError()).isTrue();
		assertThat(texto(rfcInvalido)).contains("El RFC ABC no es válido");

		CallToolResult inexistente = llamar("eliminarCliente", Map.of("id", 999));
		assertThat(inexistente.isError()).isTrue();
		assertThat(texto(inexistente)).contains("No existe un cliente con id 999");
	}

	@Test
	void recorreElFlujoCompletoDeUnPedido() {
		prepararClienteYProductos();
		Long clienteId = clientes.findAll().getFirst().getId();
		Long martilloId = idProducto("MAR-16");

		CallToolResult creado = llamar("crearPedido", Map.of("clienteId", clienteId, "items", List
			.of(Map.of("productoId", martilloId, "cantidad", 2), Map.of("productoId", idProducto("DES-01"), "cantidad", 3))));
		assertThat(creado.isError()).isNotEqualTo(true);
		assertThat(texto(creado)).contains("Ferretería López", "\"total\":351.50");
		Long pedidoId = pedidos.findAll().getFirst().getId();

		llamar("actualizarProducto", Map.of("id", martilloId, "precio", 120));
		assertThat(texto(llamar("obtenerPedido", Map.of("id", pedidoId)))).contains("\"precioUnitario\":100.00",
				"\"total\":351.50");
		assertThat(texto(llamar("listarPedidos", Map.of()))).contains("\"total\":351.50");

		CallToolResult rechazado = llamar("eliminarProducto", Map.of("id", martilloId));
		assertThat(rechazado.isError()).isTrue();
		assertThat(texto(rechazado)).contains("aparece en pedidos");

		assertThat(llamar("eliminarPedido", Map.of("id", pedidoId)).isError()).isNotEqualTo(true);
		assertThat(texto(llamar("listarPedidos", Map.of()))).isEqualTo("[]");
	}

	@Test
	void unaCantidadNoEnteraNoSeRedondea() {
		prepararClienteYProductos();

		CallToolResult resultado = llamar("crearPedido", Map.of("clienteId", clientes.findAll().getFirst().getId(),
				"items", List.of(Map.of("productoId", idProducto("MAR-16"), "cantidad", 2.5))));

		assertThat(resultado.isError()).isTrue();
		assertThat(pedidos.count()).isZero();
	}

	private void prepararClienteYProductos() {
		llamar("crearCliente", Map.of("nombre", "Ferretería López", "rfc", "FLO010203AB1", "razonSocial",
				"Ferretería López SA de CV"));
		llamar("crearProducto", Map.of("codigo", "MAR-16", "nombre", "Martillo 16 oz", "descripcion",
				"Martillo de uña", "precio", 100));
		llamar("crearProducto", Map.of("codigo", "DES-01", "nombre", "Desarmador plano", "descripcion",
				"Punta de 1/4", "precio", 50.5));
	}

	private Long idProducto(String codigo) {
		return productos.findAll()
			.stream()
			.filter(producto -> producto.getCodigo().equals(codigo))
			.findFirst()
			.orElseThrow()
			.getId();
	}

	private CallToolResult llamar(String herramienta, Map<String, Object> argumentos) {
		return cliente.callTool(CallToolRequest.builder(herramienta).arguments(argumentos).build());
	}

	private static String texto(CallToolResult resultado) {
		return ((TextContent) resultado.content().getFirst()).text();
	}

}
