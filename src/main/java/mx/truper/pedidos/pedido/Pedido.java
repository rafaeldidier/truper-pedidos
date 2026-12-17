package mx.truper.pedidos.pedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import mx.truper.pedidos.cliente.Cliente;
import mx.truper.pedidos.producto.Producto;

@Entity
@Table(name = "pedidos")
public class Pedido {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cliente_id", nullable = false)
	private Cliente cliente;

	@Column(nullable = false)
	private LocalDateTime fecha;

	/** Los detalles se guardan y se eliminan junto con su pedido. */
	@OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id")
	private List<PedidoDetalle> detalles = new ArrayList<>();

	/** Requerido por JPA. */
	protected Pedido() {
	}

	public Pedido(Cliente cliente, LocalDateTime fecha) {
		this.cliente = cliente;
		this.fecha = fecha;
	}

	/** Agrega un detalle con el precio que el producto tiene en este momento. */
	void agregar(Producto producto, int cantidad) {
		detalles.add(new PedidoDetalle(this, producto, cantidad, producto.getPrecio()));
	}

	/** Se calcula siempre a partir de los detalles; no se guarda para que no pueda quedar desactualizado. */
	public BigDecimal getTotal() {
		return detalles.stream().map(PedidoDetalle::getImporte).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	public Long getId() {
		return id;
	}

	public Cliente getCliente() {
		return cliente;
	}

	public LocalDateTime getFecha() {
		return fecha;
	}

	public List<PedidoDetalle> getDetalles() {
		return Collections.unmodifiableList(detalles);
	}

}
