package mx.truper.pedidos.producto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

import mx.truper.pedidos.comun.ReglaNegocioException;
import mx.truper.pedidos.pedido.PedidoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static mx.truper.pedidos.comun.Validaciones.textoObligatorio;

@Service
public class ProductoService {

	private static final BigDecimal PRECIO_MAXIMO = new BigDecimal("9999999999.99");

	private final ProductoRepository repositorio;

	private final PedidoRepository pedidos;

	public ProductoService(ProductoRepository repositorio, PedidoRepository pedidos) {
		this.repositorio = repositorio;
		this.pedidos = pedidos;
	}

	@Transactional
	public ProductoDto crear(String codigo, String nombre, String descripcion, BigDecimal precio) {
		String codigoValido = validarCodigo(codigo);
		String nombreValido = textoObligatorio("nombre", nombre, Producto.MAX_NOMBRE);
		String descripcionValida = textoObligatorio("descripción", descripcion, Producto.MAX_DESCRIPCION);
		BigDecimal precioValido = validarPrecio(precio);

		if (repositorio.existsByCodigo(codigoValido)) {
			throw codigoDuplicado(codigoValido);
		}
		Producto producto = new Producto(codigoValido, nombreValido, descripcionValida, precioValido);
		return ProductoDto.de(repositorio.save(producto));
	}

	@Transactional(readOnly = true)
	public List<ProductoDto> listar() {
		return repositorio.findAllByOrderByCodigoAsc().stream().map(ProductoDto::de).toList();
	}

	/** Busca por coincidencia parcial. Devuelve todas las coincidencias para que el agente pregunte si hay varias. */
	@Transactional(readOnly = true)
	public List<ProductoDto> buscar(String nombreOCodigo) {
		if (nombreOCodigo == null || nombreOCodigo.isBlank()) {
			throw new ReglaNegocioException("Indica el nombre o el código que se debe buscar.");
		}
		String texto = nombreOCodigo.strip();
		return repositorio.findByCodigoContainingIgnoreCaseOrNombreContainingIgnoreCaseOrderByCodigoAsc(texto, texto)
			.stream()
			.map(ProductoDto::de)
			.toList();
	}

	/** Actualización parcial: los datos en null conservan su valor actual. */
	@Transactional
	public ProductoDto actualizar(Long id, String codigo, String nombre, String descripcion, BigDecimal precio) {
		if (codigo == null && nombre == null && descripcion == null && precio == null) {
			throw new ReglaNegocioException("Indica al menos un dato para actualizar.");
		}
		Producto producto = obtener(id);

		String codigoNuevo = codigo == null ? producto.getCodigo() : validarCodigo(codigo);
		String nombreNuevo = nombre == null ? producto.getNombre()
				: textoObligatorio("nombre", nombre, Producto.MAX_NOMBRE);
		String descripcionNueva = descripcion == null ? producto.getDescripcion()
				: textoObligatorio("descripción", descripcion, Producto.MAX_DESCRIPCION);
		BigDecimal precioNuevo = precio == null ? producto.getPrecio() : validarPrecio(precio);

		if (repositorio.existsByCodigoAndIdNot(codigoNuevo, id)) {
			throw codigoDuplicado(codigoNuevo);
		}
		producto.actualizar(codigoNuevo, nombreNuevo, descripcionNueva, precioNuevo);
		return ProductoDto.de(producto);
	}

	/** Elimina el producto y devuelve sus datos para que el agente pueda informar qué se borró. */
	@Transactional
	public ProductoDto eliminar(Long id) {
		Producto producto = obtener(id);
		if (pedidos.existsByDetallesProductoId(id)) {
			throw new ReglaNegocioException(
					"No se puede eliminar el producto " + producto.getCodigo() + " porque aparece en pedidos.");
		}
		repositorio.delete(producto);
		return ProductoDto.de(producto);
	}

	private Producto obtener(Long id) {
		if (id == null) {
			throw new ReglaNegocioException("Falta el dato obligatorio: id.");
		}
		return repositorio.findById(id)
			.orElseThrow(() -> new ReglaNegocioException(
					"No existe un producto con id " + id + ". Usa buscarProducto para encontrar el id correcto."));
	}

	private static ReglaNegocioException codigoDuplicado(String codigo) {
		return new ReglaNegocioException("Ya existe un producto con el código " + codigo + ".");
	}

	private static String validarCodigo(String codigo) {
		return textoObligatorio("código", codigo, Producto.MAX_CODIGO).toUpperCase(Locale.ROOT);
	}

	private static BigDecimal validarPrecio(BigDecimal precio) {
		if (precio == null) {
			throw new ReglaNegocioException("Falta el dato obligatorio: precio.");
		}
		if (precio.signum() <= 0) {
			throw new ReglaNegocioException("El precio debe ser mayor que 0.");
		}
		if (precio.compareTo(PRECIO_MAXIMO) > 0) {
			throw new ReglaNegocioException("El precio máximo permitido es " + PRECIO_MAXIMO + ".");
		}
		if (precio.stripTrailingZeros().scale() > 2) {
			throw new ReglaNegocioException("El precio admite máximo 2 decimales.");
		}
		return precio.setScale(2, RoundingMode.UNNECESSARY);
	}

}
