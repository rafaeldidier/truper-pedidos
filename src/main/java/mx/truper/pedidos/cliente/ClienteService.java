package mx.truper.pedidos.cliente;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import mx.truper.pedidos.comun.ReglaNegocioException;
import mx.truper.pedidos.pedido.PedidoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static mx.truper.pedidos.comun.Validaciones.textoObligatorio;

@Service
public class ClienteService {

	/**
	 * 3 letras (persona moral) o 4 (persona física), fecha AAMMDD y homoclave de 3 caracteres.
	 * Solo revisa el formato: no comprueba el dígito verificador ni que el RFC exista en el SAT.
	 */
	private static final Pattern FORMATO_RFC = Pattern
		.compile("[A-ZÑ&]{3,4}\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])[A-Z\\d]{2}[A\\d]");

	private final ClienteRepository repositorio;

	private final PedidoRepository pedidos;

	public ClienteService(ClienteRepository repositorio, PedidoRepository pedidos) {
		this.repositorio = repositorio;
		this.pedidos = pedidos;
	}

	@Transactional
	public ClienteDto crear(String nombre, String rfc, String razonSocial) {
		String nombreValido = validarNombre(nombre);
		String rfcValido = validarRfc(rfc);
		String razonSocialValida = validarRazonSocial(razonSocial);

		if (repositorio.existsByRfc(rfcValido)) {
			throw rfcDuplicado(rfcValido);
		}
		return ClienteDto.de(repositorio.save(new Cliente(nombreValido, rfcValido, razonSocialValida)));
	}

	@Transactional(readOnly = true)
	public List<ClienteDto> listar() {
		return repositorio.findAllByOrderByNombreAscIdAsc().stream().map(ClienteDto::de).toList();
	}

	/** Busca por coincidencia parcial. Devuelve todas las coincidencias para que el agente pregunte si hay varias. */
	@Transactional(readOnly = true)
	public List<ClienteDto> buscar(String nombreORfc) {
		if (nombreORfc == null || nombreORfc.isBlank()) {
			throw new ReglaNegocioException("Indica el nombre o el RFC que se debe buscar.");
		}
		String texto = nombreORfc.strip();
		return repositorio.findByNombreContainingIgnoreCaseOrRfcContainingIgnoreCaseOrderByNombreAscIdAsc(texto, texto)
			.stream()
			.map(ClienteDto::de)
			.toList();
	}

	/** Actualización parcial: los datos en null conservan su valor actual. */
	@Transactional
	public ClienteDto actualizar(Long id, String nombre, String rfc, String razonSocial) {
		if (nombre == null && rfc == null && razonSocial == null) {
			throw new ReglaNegocioException("Indica al menos un dato para actualizar.");
		}
		Cliente cliente = obtener(id);

		String nombreNuevo = nombre == null ? cliente.getNombre() : validarNombre(nombre);
		String rfcNuevo = rfc == null ? cliente.getRfc() : validarRfc(rfc);
		String razonSocialNueva = razonSocial == null ? cliente.getRazonSocial() : validarRazonSocial(razonSocial);

		if (repositorio.existsByRfcAndIdNot(rfcNuevo, id)) {
			throw rfcDuplicado(rfcNuevo);
		}
		cliente.actualizar(nombreNuevo, rfcNuevo, razonSocialNueva);
		return ClienteDto.de(cliente);
	}

	/** Elimina el cliente y devuelve sus datos para que el agente pueda informar qué se borró. */
	@Transactional
	public ClienteDto eliminar(Long id) {
		Cliente cliente = obtener(id);
		if (pedidos.existsByClienteId(id)) {
			throw new ReglaNegocioException(
					"No se puede eliminar el cliente " + cliente.getNombre() + " porque tiene pedidos.");
		}
		repositorio.delete(cliente);
		return ClienteDto.de(cliente);
	}

	private Cliente obtener(Long id) {
		if (id == null) {
			throw new ReglaNegocioException("Falta el dato obligatorio: id.");
		}
		return repositorio.findById(id)
			.orElseThrow(() -> new ReglaNegocioException(
					"No existe un cliente con id " + id + ". Usa buscarCliente para encontrar el id correcto."));
	}

	private static ReglaNegocioException rfcDuplicado(String rfc) {
		return new ReglaNegocioException("Ya existe un cliente con el RFC " + rfc + ".");
	}

	private static String validarNombre(String nombre) {
		return textoObligatorio("nombre", nombre, Cliente.MAX_NOMBRE);
	}

	private static String validarRazonSocial(String razonSocial) {
		return textoObligatorio("razón social", razonSocial, Cliente.MAX_RAZON_SOCIAL);
	}

	private static String validarRfc(String rfc) {
		String normalizado = textoObligatorio("RFC", rfc, Cliente.MAX_RFC).toUpperCase(Locale.ROOT);
		if (!FORMATO_RFC.matcher(normalizado).matches()) {
			throw new ReglaNegocioException("El RFC " + normalizado + " no es válido. Debe tener 3 o 4 letras, "
					+ "una fecha AAMMDD y 3 caracteres de homoclave, sin espacios ni guiones.");
		}
		return normalizado;
	}

}
