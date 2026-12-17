package mx.truper.pedidos.pedido;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import jakarta.persistence.EntityManager;
import mx.truper.pedidos.cliente.ClienteService;
import mx.truper.pedidos.comun.ReglaNegocioException;
import mx.truper.pedidos.pedido.PedidoDto.DetalleDto;
import mx.truper.pedidos.producto.ProductoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({ PedidoService.class, ClienteService.class, ProductoService.class })
class PedidoServiceTest {

	@Autowired
	private PedidoService servicio;

	@Autowired
	private ClienteService clientes;

	@Autowired
	private ProductoService productos;

	@Autowired
	private EntityManager entidades;

	private Long clienteId;

	private Long martilloId;

	private Long desarmadorId;

	@BeforeEach
	void prepararDatos() {
		clienteId = clientes.crear("Ferretería López", "FLO010203AB1", "Ferretería López SA de CV").id();
		martilloId = productos.crear("MAR-16", "Martillo 16 oz", "Martillo de uña", new BigDecimal("100")).id();
		desarmadorId = productos.crear("DES-01", "Desarmador plano", "Punta de 1/4", new BigDecimal("50.50")).id();
	}

	@Test
	void calculaElTotalYGuardaElPrecioUnitario() {
		Long id = crearPedido().id();

		PedidoDto pedido = leer(id);
		assertThat(pedido.total()).isEqualTo(new BigDecimal("351.50"));
		assertThat(pedido.clienteId()).isEqualTo(clienteId);
		assertThat(pedido.fecha()).isNotNull();
		assertThat(pedido.detalles()).containsExactly(
				new DetalleDto(martilloId, "MAR-16", "Martillo 16 oz", 2, new BigDecimal("100.00"),
						new BigDecimal("200.00")),
				new DetalleDto(desarmadorId, "DES-01", "Desarmador plano", 3, new BigDecimal("50.50"),
						new BigDecimal("151.50")));
	}

	@Test
	void unCambioDePrecioNoAlteraPedidosAnteriores() {
		Long anterior = crearPedido().id();

		productos.actualizar(martilloId, null, null, null, new BigDecimal("120"));
		Long nuevo = crearPedido().id();

		assertThat(leer(anterior).total()).isEqualTo(new BigDecimal("351.50"));
		assertThat(leer(anterior).detalles().getFirst().precioUnitario()).isEqualTo(new BigDecimal("100.00"));
		assertThat(leer(nuevo).total()).isEqualTo(new BigDecimal("391.50"));
	}

	@Test
	void listaLosPedidosSinDuplicarlosPorSusDetalles() {
		assertThat(servicio.listar()).isEmpty();
		PedidoDto primero = crearPedido();
		PedidoDto segundo = crearPedido();
		entidades.flush();
		entidades.clear();

		assertThat(servicio.listar()).containsExactly(primero, segundo);
	}

	@Test
	void rechazaUnClienteInexistente() {
		assertRechazado(999L, List.of(new ItemPedido(martilloId, 1)), "No existe un cliente con id 999");
		assertRechazado(null, List.of(new ItemPedido(martilloId, 1)), "clienteId");
	}

	@Test
	void unProductoInexistenteImpideGuardarTodoElPedido() {
		assertRechazado(clienteId, List.of(new ItemPedido(martilloId, 1), new ItemPedido(999L, 1)),
				"No existe un producto con id 999");
		assertRechazado(clienteId, List.of(new ItemPedido(null, 1)), "productoId");
		assertRechazado(clienteId, Arrays.asList((ItemPedido) null), "productoId");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 0, -1 })
	void rechazaCantidadesInvalidas(Integer cantidad) {
		assertRechazado(clienteId, List.of(new ItemPedido(martilloId, cantidad)), "mayor que 0");
	}

	@Test
	void exigeAlMenosUnProducto() {
		assertRechazado(clienteId, List.of(), "al menos un producto");
		assertRechazado(clienteId, null, "al menos un producto");
	}

	@Test
	void rechazaProductosRepetidos() {
		assertRechazado(clienteId, List.of(new ItemPedido(martilloId, 1), new ItemPedido(martilloId, 2)),
				"MAR-16 está repetido");
	}

	@Test
	void eliminarUnPedidoEliminaSoloSusDetalles() {
		PedidoDto eliminado = crearPedido();
		PedidoDto conservado = crearPedido();
		assertThat(contarDetalles()).isEqualTo(4);

		assertThat(servicio.eliminar(eliminado.id())).isEqualTo(eliminado);

		assertThat(contarDetalles()).isEqualTo(2);
		assertThat(servicio.listar()).containsExactly(conservado);
		assertThat(productos.listar()).hasSize(2);
		assertThat(clientes.listar()).hasSize(1);
	}

	@Test
	void rechazaUnPedidoInexistente() {
		assertThatThrownBy(() -> servicio.obtener(999L)).isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("No existe un pedido con id 999");
		assertThatThrownBy(() -> servicio.eliminar(999L)).isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("No existe un pedido con id 999");
	}

	@Test
	void noPermiteEliminarClientesNiProductosConPedidos() {
		Long id = crearPedido().id();

		assertThatThrownBy(() -> clientes.eliminar(clienteId)).isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("tiene pedidos");
		assertThatThrownBy(() -> productos.eliminar(martilloId)).isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("aparece en pedidos");

		servicio.eliminar(id);
		productos.eliminar(martilloId);
		clientes.eliminar(clienteId);
		entidades.flush();
		assertThat(clientes.listar()).isEmpty();
	}

	private PedidoDto crearPedido() {
		return servicio.crear(clienteId, List.of(new ItemPedido(martilloId, 2), new ItemPedido(desarmadorId, 3)));
	}

	private void assertRechazado(Long cliente, List<ItemPedido> items, String mensaje) {
		assertThatThrownBy(() -> servicio.crear(cliente, items)).isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining(mensaje);
		assertThat(servicio.listar()).isEmpty();
		assertThat(contarDetalles()).isZero();
	}

	/** Lee el pedido desde la base de datos, no desde la memoria de JPA. */
	private PedidoDto leer(Long id) {
		entidades.flush();
		entidades.clear();
		return servicio.obtener(id);
	}

	private long contarDetalles() {
		return entidades.createQuery("select count(d) from PedidoDetalle d", Long.class).getSingleResult();
	}

}
