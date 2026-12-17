package mx.truper.pedidos.comun;

/**
 * Regla de negocio incumplida. Es una RuntimeException para que Spring AI entregue
 * el mensaje al agente como error de la herramienta y este pueda corregir o explicar.
 */
public class ReglaNegocioException extends RuntimeException {

	public ReglaNegocioException(String mensaje) {
		super(mensaje);
	}

}
