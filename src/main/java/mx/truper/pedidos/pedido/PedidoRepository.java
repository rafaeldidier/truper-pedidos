package mx.truper.pedidos.pedido;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

	/** Trae cliente, detalles y productos en una sola consulta. */
	@EntityGraph(attributePaths = { "cliente", "detalles.producto" })
	List<Pedido> findAllByOrderByIdAsc();

	boolean existsByClienteId(Long clienteId);

	boolean existsByDetallesProductoId(Long productoId);

}
