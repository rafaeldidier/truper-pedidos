package mx.truper.pedidos.producto;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

	boolean existsByCodigo(String codigo);

	boolean existsByCodigoAndIdNot(String codigo, Long id);

	List<Producto> findAllByOrderByCodigoAsc();

	List<Producto> findByCodigoContainingIgnoreCaseOrNombreContainingIgnoreCaseOrderByCodigoAsc(String codigo,
			String nombre);

}
