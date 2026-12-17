package mx.truper.pedidos.pedido;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import mx.truper.pedidos.cliente.Cliente;
import mx.truper.pedidos.cliente.ClienteRepository;
import mx.truper.pedidos.comun.ReglaNegocioException;
import mx.truper.pedidos.producto.Producto;
import mx.truper.pedidos.producto.ProductoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

	private final PedidoRepository pedidos;

	private final ClienteRepository clientes;

	private final ProductoRepository productos;

	public PedidoService(PedidoRepository pedidos, ClienteRepository clientes, ProductoRepository productos) {
		this.pedidos = pedidos;
		this.clientes = clientes;
		this.productos = productos;
	}

	/** Crea el pedido completo o, si algún dato es inválido, no guarda nada. */
	@Transactional
	public PedidoDto crear(Long clienteId, List<ItemPedido> items) {
		Pedido pedido = new Pedido(obtenerCliente(clienteId), LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
		agregarItems(pedido, items);
		return PedidoDto.de(pedidos.save(pedido));
	}

	@Transactional(readOnly = true)
	public List<PedidoDto> listar() {
		return pedidos.findAllByOrderByIdAsc().stream().map(PedidoDto::de).toList();
	}

	@Transactional(readOnly = true)
	public PedidoDto obtener(Long id) {
		return PedidoDto.de(obtenerPedido(id));
	}

	/** Elimina el pedido con sus detalles y devuelve sus datos para que el agente informe qué se borró. */
	@Transactional
	public PedidoDto eliminar(Long id) {
		Pedido pedido = obtenerPedido(id);
		PedidoDto eliminado = PedidoDto.de(pedido);
		pedidos.delete(pedido);
		return eliminado;
	}

	private void agregarItems(Pedido pedido, List<ItemPedido> items) {
		if (items == null || items.isEmpty()) {
			throw new ReglaNegocioException("El pedido debe tener al menos un producto.");
		}
		Set<Long> agregados = new HashSet<>();
		for (ItemPedido item : items) {
			if (item == null || item.productoId() == null) {
				throw new ReglaNegocioException("Cada producto del pedido debe indicar su productoId.");
			}
			Producto producto = productos.findById(item.productoId())
				.orElseThrow(() -> new ReglaNegocioException("No existe un producto con id " + item.productoId()
						+ ". Usa buscarProducto para encontrar el id correcto."));
			if (item.cantidad() == null || item.cantidad() <= 0) {
				throw new ReglaNegocioException(
						"La cantidad del producto " + producto.getCodigo() + " debe ser un entero mayor que 0.");
			}
			if (!agregados.add(producto.getId())) {
				throw new ReglaNegocioException("El producto " + producto.getCodigo()
						+ " está repetido en el pedido. Envíalo una sola vez con la cantidad total.");
			}
			pedido.agregar(producto, item.cantidad());
		}
	}

	private Cliente obtenerCliente(Long id) {
		if (id == null) {
			throw new ReglaNegocioException("Falta el dato obligatorio: clienteId.");
		}
		return clientes.findById(id)
			.orElseThrow(() -> new ReglaNegocioException(
					"No existe un cliente con id " + id + ". Usa buscarCliente para encontrar el id correcto."));
	}

	private Pedido obtenerPedido(Long id) {
		if (id == null) {
			throw new ReglaNegocioException("Falta el dato obligatorio: id.");
		}
		return pedidos.findById(id)
			.orElseThrow(() -> new ReglaNegocioException(
					"No existe un pedido con id " + id + ". Usa listarPedidos para encontrar el id correcto."));
	}

}
