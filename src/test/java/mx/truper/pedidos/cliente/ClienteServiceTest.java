package mx.truper.pedidos.cliente;

import jakarta.persistence.EntityManager;
import mx.truper.pedidos.comun.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(ClienteService.class)
class ClienteServiceTest {

	@Autowired
	private ClienteService servicio;

	@Autowired
	private EntityManager entidades;

	@Test
	void comienzaSinClientes() {
		assertThat(servicio.listar()).isEmpty();
	}

	@Test
	void creaClientesYLosListaPorNombre() {
		ClienteDto lopez = crearLopez();
		ClienteDto garcia = crearGarcia();

		assertThat(lopez.id()).isNotNull();
		assertThat(servicio.listar()).containsExactly(lopez, garcia);
	}

	@Test
	void guardaElRfcEnMayusculas() {
		ClienteDto creado = servicio.crear("Ferretería López", " flo010203ab1 ", "Ferretería López SA de CV");

		assertThat(guardado(creado.id()).rfc()).isEqualTo("FLO010203AB1");
	}

	@ParameterizedTest
	@ValueSource(strings = { "FLO010203AB1", "GARM850101AB2", "Ñ&O010203AB1", "XAXX010101000" })
	void aceptaRfcDePersonaMoralYFisica(String rfc) {
		assertThat(servicio.crear("Cliente", rfc, "Cliente SA").rfc()).isEqualTo(rfc);
	}

	@ParameterizedTest
	@ValueSource(strings = { "ABC", "FL010203AB1", "FLO011303AB1", "FLO010232AB1", "FLO-010203-AB", "FLO010203AB",
			"FLO010203AB1234", "1LO010203AB1" })
	void rechazaRfcInvalido(String rfc) {
		assertThatThrownBy(() -> servicio.crear("Ferretería López", rfc, "Ferretería López SA de CV"))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("RFC");
	}

	@Test
	void rechazaRfcDuplicadoAunqueCambienLasMayusculas() {
		crearLopez();

		assertThatThrownBy(() -> servicio.crear("Otro", "flo010203ab1", "Otro SA"))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("Ya existe un cliente con el RFC FLO010203AB1");
	}

	@Test
	void rechazaDatosFaltantes() {
		assertThatThrownBy(() -> servicio.crear(" ", "FLO010203AB1", "Razón")).hasMessageContaining("nombre");
		assertThatThrownBy(() -> servicio.crear("López", null, "Razón")).hasMessageContaining("RFC");
		assertThatThrownBy(() -> servicio.crear("López", "FLO010203AB1", "")).hasMessageContaining("razón social");
	}

	@ParameterizedTest
	@ValueSource(strings = { "lópez", "FERRETERÍA L", "flo010203ab1", "FLO01" })
	void buscaPorNombreORfc(String texto) {
		ClienteDto lopez = crearLopez();
		crearGarcia();

		assertThat(servicio.buscar(texto)).containsExactly(lopez);
	}

	@Test
	void buscarDevuelveTodasLasCoincidenciasONinguna() {
		ClienteDto lopez = crearLopez();
		ClienteDto garcia = crearGarcia();

		assertThat(servicio.buscar("a")).containsExactly(lopez, garcia);
		assertThat(servicio.buscar("no existe")).isEmpty();
	}

	@Test
	void buscarExigeUnTexto() {
		assertThatThrownBy(() -> servicio.buscar(" ")).isInstanceOf(ReglaNegocioException.class);
	}

	@Test
	void actualizarSoloElNombreConservaLosDemasDatos() {
		ClienteDto antes = crearLopez();

		servicio.actualizar(antes.id(), "López Centro", null, null);

		assertThat(guardado(antes.id()))
			.isEqualTo(new ClienteDto(antes.id(), "López Centro", antes.rfc(), antes.razonSocial()));
	}

	@Test
	void actualizaTodosLosDatos() {
		Long id = crearLopez().id();

		servicio.actualizar(id, "Tornillos Sol", "tso020304cd5", "Tornillos Sol SA de CV");

		assertThat(guardado(id))
			.isEqualTo(new ClienteDto(id, "Tornillos Sol", "TSO020304CD5", "Tornillos Sol SA de CV"));
	}

	@Test
	void actualizarRechazaRfcInvalidoODeOtroClienteSinCambiarNada() {
		ClienteDto lopez = crearLopez();
		ClienteDto garcia = crearGarcia();

		assertThatThrownBy(() -> servicio.actualizar(garcia.id(), "Otro", lopez.rfc(), null))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("Ya existe un cliente");
		assertThatThrownBy(() -> servicio.actualizar(garcia.id(), "Otro", "ABC", null))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("no es válido");
		assertThat(guardado(garcia.id())).isEqualTo(garcia);
	}

	@Test
	void actualizarAceptaElMismoRfcDelCliente() {
		ClienteDto lopez = crearLopez();

		assertThat(servicio.actualizar(lopez.id(), null, lopez.rfc(), null)).isEqualTo(lopez);
	}

	@Test
	void actualizarExigeAlMenosUnDato() {
		Long id = crearLopez().id();

		assertThatThrownBy(() -> servicio.actualizar(id, null, null, null))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("al menos un dato");
	}

	@Test
	void eliminaSoloElClienteIndicado() {
		ClienteDto lopez = crearLopez();
		ClienteDto garcia = crearGarcia();

		assertThat(servicio.eliminar(lopez.id())).isEqualTo(lopez);

		assertThat(servicio.listar()).containsExactly(garcia);
	}

	@Test
	void rechazaUnClienteInexistente() {
		assertThatThrownBy(() -> servicio.actualizar(999L, "Otro", null, null))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("No existe un cliente con id 999");
		assertThatThrownBy(() -> servicio.eliminar(999L)).isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("No existe un cliente con id 999");
	}

	private ClienteDto crearLopez() {
		return servicio.crear("Ferretería López", "FLO010203AB1", "Ferretería López SA de CV");
	}

	private ClienteDto crearGarcia() {
		return servicio.crear("María García", "GARM850101AB2", "María García Ruiz");
	}

	/** Lee el cliente desde la base de datos, no desde la memoria de JPA. */
	private ClienteDto guardado(Long id) {
		entidades.flush();
		entidades.clear();
		return ClienteDto.de(entidades.find(Cliente.class, id));
	}

}
