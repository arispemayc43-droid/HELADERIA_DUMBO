package com.dumbo.repo;

import com.dumbo.model.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ProductoRepo extends JpaRepository<Producto, Integer> {
    List<Producto> findByActivoTrue();
    List<Producto> findByActivoTrueOrderByIdProductoAsc();
    List<Producto> findAllByOrderByIdProductoAsc();
    Optional<Producto> findFirstByNombreAndActivoTrue(String nombre);

    /** Bloquea la fila mientras se descuenta el stock, para que dos pedidos a la vez no lo pasen de cero. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.idProducto = :id")
    Optional<Producto> bloquear(@Param("id") Integer id);
}
