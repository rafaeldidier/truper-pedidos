package mx.truper.pedidos.cliente;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "clientes")
public class Cliente {

	static final int MAX_NOMBRE = 150;
	static final int MAX_RFC = 13;
	static final int MAX_RAZON_SOCIAL = 250;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = MAX_NOMBRE)
	private String nombre;

	@Column(nullable = false, unique = true, length = MAX_RFC)
	private String rfc;

	@Column(name = "razon_social", nullable = false, length = MAX_RAZON_SOCIAL)
	private String razonSocial;

	/** Requerido por JPA. */
	protected Cliente() {
	}

	public Cliente(String nombre, String rfc, String razonSocial) {
		this.nombre = nombre;
		this.rfc = rfc;
		this.razonSocial = razonSocial;
	}

	void actualizar(String nombre, String rfc, String razonSocial) {
		this.nombre = nombre;
		this.rfc = rfc;
		this.razonSocial = razonSocial;
	}

	public Long getId() {
		return id;
	}

	public String getNombre() {
		return nombre;
	}

	public String getRfc() {
		return rfc;
	}

	public String getRazonSocial() {
		return razonSocial;
	}

}
