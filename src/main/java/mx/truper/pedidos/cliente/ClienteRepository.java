package mx.truper.pedidos.cliente;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

	boolean existsByRfc(String rfc);

	boolean existsByRfcAndIdNot(String rfc, Long id);

	List<Cliente> findAllByOrderByNombreAscIdAsc();

	List<Cliente> findByNombreContainingIgnoreCaseOrRfcContainingIgnoreCaseOrderByNombreAscIdAsc(String nombre,
			String rfc);

}
