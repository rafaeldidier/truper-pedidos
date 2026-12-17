package mx.truper.pedidos.pedido;

import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** Expone los pedidos como herramientas MCP. Las reglas viven en {@link PedidoService}. */
@Component
public class PedidoTools {

	private final PedidoService servicio;

	public PedidoTools(PedidoService servicio) {
		this.servicio = servicio;
	}

	@McpTool(name = "crearPedido",
			description = "Crea un pedido para un cliente existente y lo devuelve con su id, precios y total. "
					+ "El servidor toma los precios del catálogo y calcula el total. "
					+ "Usa solo las cantidades que indicó el usuario. "
					+ "Antes de usarla, muestra un resumen con cliente, productos, cantidades, precios y total estimado, "
					+ "y espera la confirmación del usuario. Después, informa el id y el total devueltos.",
			annotations = @McpTool.McpAnnotations(title = "Crear pedido", readOnlyHint = false,
					destructiveHint = false, idempotentHint = false, openWorldHint = false))
	public PedidoDto crearPedido(
			@McpToolParam(description = "Id del cliente, obtenido con buscarCliente o listarClientes") Long clienteId,
			@McpToolParam(description = "Productos del pedido: al menos uno y sin repetir") List<ItemPedido> items) {
		return servicio.crear(clienteId, items);
	}

	@McpTool(name = "listarPedidos",
			description = "Devuelve todos los pedidos con su cliente, detalles y total, del más antiguo al más reciente. "
					+ "Si no hay pedidos, devuelve una lista vacía.",
			annotations = @McpTool.McpAnnotations(title = "Listar pedidos", readOnlyHint = true,
					destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public List<PedidoDto> listarPedidos() {
		return servicio.listar();
	}

	@McpTool(name = "obtenerPedido",
			description = "Devuelve un pedido con su cliente, detalles y total. "
					+ "Los precios son los que tenían los productos al crear el pedido.",
			annotations = @McpTool.McpAnnotations(title = "Obtener pedido", readOnlyHint = true,
					destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public PedidoDto obtenerPedido(@McpToolParam(description = "Id del pedido") Long id) {
		return servicio.obtener(id);
	}

	@McpTool(name = "eliminarPedido",
			description = "Elimina definitivamente un pedido con sus detalles y devuelve los datos del pedido eliminado. "
					+ "Antes de usarla, di qué pedido se eliminará y espera la confirmación del usuario.",
			annotations = @McpTool.McpAnnotations(title = "Eliminar pedido", readOnlyHint = false,
					destructiveHint = true, idempotentHint = false, openWorldHint = false))
	public PedidoDto eliminarPedido(@McpToolParam(description = "Id del pedido") Long id) {
		return servicio.eliminar(id);
	}

}
