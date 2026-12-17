package mx.truper.pedidos.producto;

import java.math.BigDecimal;

/** Datos de un producto tal como los recibe el agente. */
public record ProductoDto(Long id, String codigo, String nombre, String descripcion, BigDecimal precio) {

	static ProductoDto de(Producto producto) {
		return new ProductoDto(producto.getId(), producto.getCodigo(), producto.getNombre(),
				producto.getDescripcion(), producto.getPrecio());
	}

}
