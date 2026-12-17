package mx.truper.pedidos.producto;

import java.math.BigDecimal;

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
@Import(ProductoService.class)
class ProductoServiceTest {

	@Autowired
	private ProductoService servicio;

	@Autowired
	private EntityManager entidades;

	@Test
	void elCatalogoComienzaVacio() {
		assertThat(servicio.listar()).isEmpty();
	}

	@Test
	void creaUnProductoYApareceAlListar() {
		ProductoDto creado = servicio.crear("MAR-16", "Martillo 16 oz", "Martillo de uña", new BigDecimal("100"));

		assertThat(creado.id()).isNotNull();
		assertThat(creado.precio()).isEqualTo(new BigDecimal("100.00"));
		assertThat(servicio.listar()).containsExactly(creado);
	}

	@Test
	void normalizaElCodigoYOrdenaLaLista() {
		servicio.crear(" mar-16 ", "Martillo 16 oz", "Martillo de uña", new BigDecimal("100"));
		servicio.crear("DES-01", "Desarmador plano", "Punta de 1/4", new BigDecimal("50.50"));

		assertThat(servicio.listar()).extracting(ProductoDto::codigo).containsExactly("DES-01", "MAR-16");
	}

	@Test
	void rechazaUnCodigoDuplicadoAunqueCambienLasMayusculas() {
		servicio.crear("MAR-16", "Martillo 16 oz", "Martillo de uña", new BigDecimal("100"));

		assertThatThrownBy(() -> servicio.crear("mar-16", "Otro", "Otro", new BigDecimal("10")))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("MAR-16");
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "10.555", "10000000000" })
	void rechazaPreciosInvalidos(String precio) {
		assertThatThrownBy(() -> servicio.crear("MAR-16", "Martillo", "De uña", new BigDecimal(precio)))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("precio");
	}

	@Test
	void rechazaDatosFaltantes() {
		assertThatThrownBy(() -> servicio.crear("MAR-16", "  ", "De uña", new BigDecimal("100")))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("nombre");
	}

	@ParameterizedTest
	@ValueSource(strings = { "MAR-16", "mar-1", "16 OZ", " martillo 16 " })
	void buscaPorCodigoOParteDelNombre(String texto) {
		ProductoDto martillo = crearMartillo();
		crearDesarmador();

		assertThat(servicio.buscar(texto)).containsExactly(martillo);
	}

	@Test
	void buscarDevuelveTodasLasCoincidencias() {
		crearMartillo();
		servicio.crear("MAR-20", "Martillo 20 oz", "Martillo de uña", new BigDecimal("150"));
		crearDesarmador();

		assertThat(servicio.buscar("martillo")).extracting(ProductoDto::codigo).containsExactly("MAR-16", "MAR-20");
	}

	@Test
	void buscarSinCoincidenciasDevuelveListaVacia() {
		crearMartillo();

		assertThat(servicio.buscar("taladro")).isEmpty();
		assertThat(servicio.buscar("%")).isEmpty();
	}

	@Test
	void buscarExigeUnTexto() {
		assertThatThrownBy(() -> servicio.buscar(" ")).isInstanceOf(ReglaNegocioException.class);
	}

	@Test
	void actualizarSoloElPrecioConservaLosDemasDatos() {
		ProductoDto antes = crearMartillo();

		servicio.actualizar(antes.id(), null, null, null, new BigDecimal("120"));

		assertThat(guardado(antes.id())).isEqualTo(new ProductoDto(antes.id(), antes.codigo(), antes.nombre(),
				antes.descripcion(), new BigDecimal("120.00")));
	}

	@Test
	void actualizaTodosLosDatos() {
		Long id = crearMartillo().id();

		servicio.actualizar(id, "mar-17", "Martillo 17 oz", "Mango de fibra", new BigDecimal("130.50"));

		assertThat(guardado(id)).isEqualTo(
				new ProductoDto(id, "MAR-17", "Martillo 17 oz", "Mango de fibra", new BigDecimal("130.50")));
	}

	@Test
	void actualizarRechazaElCodigoDeOtroProducto() {
		crearMartillo();
		ProductoDto desarmador = crearDesarmador();

		assertThatThrownBy(() -> servicio.actualizar(desarmador.id(), "mar-16", null, null, null))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("Ya existe un producto con el código MAR-16");
		assertThat(guardado(desarmador.id())).isEqualTo(desarmador);
	}

	@Test
	void actualizarAceptaElMismoCodigoDelProducto() {
		ProductoDto martillo = crearMartillo();

		assertThat(servicio.actualizar(martillo.id(), "MAR-16", null, null, null)).isEqualTo(martillo);
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "10.555" })
	void actualizarRechazaPreciosInvalidosSinCambiarNada(String precio) {
		ProductoDto martillo = crearMartillo();

		assertThatThrownBy(() -> servicio.actualizar(martillo.id(), null, "Otro", null, new BigDecimal(precio)))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("precio");
		assertThat(guardado(martillo.id())).isEqualTo(martillo);
	}

	@Test
	void actualizarExigeAlMenosUnDato() {
		Long id = crearMartillo().id();

		assertThatThrownBy(() -> servicio.actualizar(id, null, null, null, null))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("al menos un dato");
	}

	@Test
	void eliminaSoloElProductoIndicado() {
		ProductoDto martillo = crearMartillo();
		ProductoDto desarmador = crearDesarmador();

		assertThat(servicio.eliminar(martillo.id())).isEqualTo(martillo);

		assertThat(servicio.listar()).containsExactly(desarmador);
	}

	@Test
	void rechazaUnProductoInexistente() {
		assertThatThrownBy(() -> servicio.actualizar(999L, null, null, null, BigDecimal.TEN))
			.isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("No existe un producto con id 999");
		assertThatThrownBy(() -> servicio.eliminar(999L)).isInstanceOf(ReglaNegocioException.class)
			.hasMessageContaining("No existe un producto con id 999");
	}

	private ProductoDto crearMartillo() {
		return servicio.crear("MAR-16", "Martillo 16 oz", "Martillo de uña", new BigDecimal("100"));
	}

	private ProductoDto crearDesarmador() {
		return servicio.crear("DES-01", "Desarmador plano", "Punta de 1/4", new BigDecimal("50.50"));
	}

	/** Lee el producto desde la base de datos, no desde la memoria de JPA. */
	private ProductoDto guardado(Long id) {
		entidades.flush();
		entidades.clear();
		return ProductoDto.de(entidades.find(Producto.class, id));
	}

}
