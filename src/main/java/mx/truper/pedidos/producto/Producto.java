package mx.truper.pedidos.producto;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "productos")
public class Producto {

	static final int MAX_CODIGO = 50;
	static final int MAX_NOMBRE = 150;
	static final int MAX_DESCRIPCION = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = MAX_CODIGO)
	private String codigo;

	@Column(nullable = false, length = MAX_NOMBRE)
	private String nombre;

	@Column(nullable = false, length = MAX_DESCRIPCION)
	private String descripcion;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal precio;

	/** Requerido por JPA. */
	protected Producto() {
	}

	public Producto(String codigo, String nombre, String descripcion, BigDecimal precio) {
		this.codigo = codigo;
		this.nombre = nombre;
		this.descripcion = descripcion;
		this.precio = precio;
	}

	void actualizar(String codigo, String nombre, String descripcion, BigDecimal precio) {
		this.codigo = codigo;
		this.nombre = nombre;
		this.descripcion = descripcion;
		this.precio = precio;
	}

	public Long getId() {
		return id;
	}

	public String getCodigo() {
		return codigo;
	}

	public String getNombre() {
		return nombre;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public BigDecimal getPrecio() {
		return precio;
	}

}
