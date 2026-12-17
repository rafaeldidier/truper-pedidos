package mx.truper.pedidos.pedido;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/** Producto solicitado por el agente. No incluye precio: lo toma el servidor del catálogo. */
public record ItemPedido(
		@JsonPropertyDescription("Id del producto, obtenido con buscarProducto o listarProductos") Long productoId,
		@JsonPropertyDescription("Cantidad de piezas: número entero mayor que 0") Integer cantidad) {
}
