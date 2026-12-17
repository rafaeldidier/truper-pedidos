package mx.truper.pedidos.pedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Datos de un pedido tal como los recibe el agente. */
public record PedidoDto(Long id, Long clienteId, String cliente, LocalDateTime fecha, List<DetalleDto> detalles,
		BigDecimal total) {

	public record DetalleDto(Long productoId, String codigo, String producto, int cantidad,
			BigDecimal precioUnitario, BigDecimal importe) {

		static DetalleDto de(PedidoDetalle detalle) {
			return new DetalleDto(detalle.getProducto().getId(), detalle.getProducto().getCodigo(),
					detalle.getProducto().getNombre(), detalle.getCantidad(), detalle.getPrecioUnitario(),
					detalle.getImporte());
		}

	}

	static PedidoDto de(Pedido pedido) {
		return new PedidoDto(pedido.getId(), pedido.getCliente().getId(), pedido.getCliente().getNombre(),
				pedido.getFecha(), pedido.getDetalles().stream().map(DetalleDto::de).toList(), pedido.getTotal());
	}

}
