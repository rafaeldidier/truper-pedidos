package mx.truper.pedidos.cliente;

/** Datos de un cliente tal como los recibe el agente. */
public record ClienteDto(Long id, String nombre, String rfc, String razonSocial) {

	static ClienteDto de(Cliente cliente) {
		return new ClienteDto(cliente.getId(), cliente.getNombre(), cliente.getRfc(), cliente.getRazonSocial());
	}

}
