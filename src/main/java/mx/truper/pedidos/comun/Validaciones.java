package mx.truper.pedidos.comun;

/** Validaciones compartidas por las entidades. */
public final class Validaciones {

	private Validaciones() {
	}

	/** Exige un texto con contenido y lo devuelve sin espacios en los extremos. */
	public static String textoObligatorio(String campo, String valor, int maximo) {
		if (valor == null || valor.isBlank()) {
			throw new ReglaNegocioException("Falta el dato obligatorio: " + campo + ".");
		}
		String limpio = valor.strip();
		if (limpio.length() > maximo) {
			throw new ReglaNegocioException("El dato " + campo + " admite máximo " + maximo + " caracteres.");
		}
		return limpio;
	}

}
