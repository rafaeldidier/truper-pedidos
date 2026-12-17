package mx.truper.pedidos.producto;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/** Expone los productos como herramientas MCP. Las reglas viven en {@link ProductoService}. */
@Component
public class ProductoTools {

	private final ProductoService servicio;

	public ProductoTools(ProductoService servicio) {
		this.servicio = servicio;
	}

	@McpTool(name = "crearProducto",
			description = "Da de alta un producto en el catálogo y lo devuelve con su id. "
					+ "Comprueba antes con buscarProducto que no exista. "
					+ "Si falta el código, el nombre, la descripción o el precio, pídelo al usuario; no lo inventes. "
					+ "Antes de usarla, muestra los datos al usuario y espera su confirmación. "
					+ "Para registrar varios, llámala una vez por producto; basta una confirmación para todos.",
			annotations = @McpTool.McpAnnotations(title = "Crear producto", readOnlyHint = false,
					destructiveHint = false, idempotentHint = false, openWorldHint = false))
	public ProductoDto crearProducto(
			@McpToolParam(description = "Código único del producto, por ejemplo MAR-16") String codigo,
			@McpToolParam(description = "Nombre del producto") String nombre,
			@McpToolParam(description = "Descripción del producto") String descripcion,
			@McpToolParam(description = "Precio unitario en MXN, mayor que 0 y con máximo 2 decimales") BigDecimal precio) {
		return servicio.crear(codigo, nombre, descripcion, precio);
	}

	@McpTool(name = "listarProductos",
			description = "Devuelve todos los productos del catálogo ordenados por código. "
					+ "Si el catálogo está vacío, devuelve una lista vacía.",
			annotations = @McpTool.McpAnnotations(title = "Listar productos", readOnlyHint = true,
					destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public List<ProductoDto> listarProductos() {
		return servicio.listar();
	}

	@McpTool(name = "buscarProducto",
			description = "Busca productos por código o por parte del nombre, sin distinguir mayúsculas pero sí acentos. "
					+ "Busca en singular: \"martillo\", no \"martillos\". "
					+ "Devuelve una lista con id y precio: vacía si no hay coincidencias. "
					+ "Si hay varias, muéstralas y pregunta al usuario cuál quiere; no elijas por él.",
			annotations = @McpTool.McpAnnotations(title = "Buscar producto", readOnlyHint = true,
					destructiveHint = false, idempotentHint = true, openWorldHint = false))
	public List<ProductoDto> buscarProducto(
			@McpToolParam(description = "Código o nombre, completo o parcial") String nombreOCodigo) {
		return servicio.buscar(nombreOCodigo);
	}

	@McpTool(name = "actualizarProducto",
			description = "Modifica un producto existente y lo devuelve actualizado. "
					+ "Solo se envían el id y los datos que cambian; los omitidos conservan su valor. "
					+ "Cambiar el precio no altera los pedidos ya creados.",
			annotations = @McpTool.McpAnnotations(title = "Actualizar producto", readOnlyHint = false,
					destructiveHint = true, idempotentHint = true, openWorldHint = false))
	public ProductoDto actualizarProducto(
			@McpToolParam(description = "Id del producto, obtenido con buscarProducto o listarProductos") Long id,
			@McpToolParam(description = "Código nuevo", required = false) String codigo,
			@McpToolParam(description = "Nombre nuevo", required = false) String nombre,
			@McpToolParam(description = "Descripción nueva", required = false) String descripcion,
			@McpToolParam(description = "Precio nuevo en MXN, mayor que 0 y con máximo 2 decimales",
					required = false) BigDecimal precio) {
		return servicio.actualizar(id, codigo, nombre, descripcion, precio);
	}

	@McpTool(name = "eliminarProducto",
			description = "Elimina definitivamente un producto del catálogo y devuelve los datos del producto eliminado. "
					+ "No se puede eliminar un producto que aparece en pedidos. "
					+ "Antes de usarla, di qué producto se eliminará y espera la confirmación del usuario.",
			annotations = @McpTool.McpAnnotations(title = "Eliminar producto", readOnlyHint = false,
					destructiveHint = true, idempotentHint = false, openWorldHint = false))
	public ProductoDto eliminarProducto(
			@McpToolParam(description = "Id del producto, obtenido con buscarProducto o listarProductos") Long id) {
		return servicio.eliminar(id);
	}

}
