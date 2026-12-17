package mx.truper.pedidos.cliente;

import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** Expone los clientes como herramientas MCP. Las reglas viven en {@link ClienteService}. */
@Component
public class ClienteTools {

	private final ClienteService servicio;

	public ClienteTools(ClienteService servicio) {
		this.servicio = servicio;
	}

	@McpTool(name = "crearCliente",
			description = "Da de alta un cliente y lo devuelve con su id. "
					+ "Comprueba antes con buscarCliente que no exista. "
					+ "Si falta el nombre, el RFC o la razón social, pídelo al usuario; no lo inventes ni lo deduzcas. "
					+ "Antes de usarla, muestra los datos al usuario y espera su confirmación.",
			annotations = @McpTool.McpAnnotations(title = "Crear cliente", readOnlyHint = false,
					destructiveHint = false, idempotentHint = false, openWorldHint = false))
	public ClienteDto crearCliente(
			@McpToolParam(description = "Nombre con el que se conoce al cliente") String nombre,
			@McpToolParam(description = "RFC de 12 o 13 caracteres, sin espacios ni guiones") String rfc,
			@McpToolParam(description = "Razón social registrada ante el SAT") String razonSocial) {
		return servicio.crear(nombre, rfc, razonSocial);
	}

	@McpTool(name = "listarClientes",
			description = "Devuelve todos los clientes ordenados por nombre. "
					+ "Si no hay clientes, devuelve una lista vacía.",
			annotations = @McpTool.McpAnnotations(title = "Listar clientes", readOnlyHint = true,
					destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public List<ClienteDto> listarClientes() {
		return servicio.listar();
	}

	@McpTool(name = "buscarCliente",
			description = "Busca clientes por parte del nombre o del RFC, sin distinguir mayúsculas pero sí acentos. "
					+ "Devuelve una lista: vacía si no hay coincidencias. "
					+ "Si hay varias, muéstralas y pregunta al usuario cuál es; no elijas por él.",
			annotations = @McpTool.McpAnnotations(title = "Buscar cliente", readOnlyHint = true,
					destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public List<ClienteDto> buscarCliente(
			@McpToolParam(description = "Nombre o RFC, completo o parcial") String nombreORfc) {
		return servicio.buscar(nombreORfc);
	}

	@McpTool(name = "actualizarCliente",
			description = "Modifica un cliente existente y lo devuelve actualizado. "
					+ "Solo se envían el id y los datos que cambian; los omitidos conservan su valor.",
			annotations = @McpTool.McpAnnotations(title = "Actualizar cliente", readOnlyHint = false,
					destructiveHint = true, idempotentHint = true, openWorldHint = false))
	public ClienteDto actualizarCliente(
			@McpToolParam(description = "Id del cliente, obtenido con buscarCliente o listarClientes") Long id,
			@McpToolParam(description = "Nombre nuevo", required = false) String nombre,
			@McpToolParam(description = "RFC nuevo, de 12 o 13 caracteres", required = false) String rfc,
			@McpToolParam(description = "Razón social nueva", required = false) String razonSocial) {
		return servicio.actualizar(id, nombre, rfc, razonSocial);
	}

	@McpTool(name = "eliminarCliente",
			description = "Elimina definitivamente un cliente y devuelve los datos del cliente eliminado. "
					+ "No se puede eliminar un cliente que tiene pedidos. "
					+ "Antes de usarla, di qué cliente se eliminará y espera la confirmación del usuario.",
			annotations = @McpTool.McpAnnotations(title = "Eliminar cliente", readOnlyHint = false,
					destructiveHint = true, idempotentHint = false, openWorldHint = false))
	public ClienteDto eliminarCliente(
			@McpToolParam(description = "Id del cliente, obtenido con buscarCliente o listarClientes") Long id) {
		return servicio.eliminar(id);
	}

}
