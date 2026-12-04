package com.dumbo.repo;

import com.dumbo.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public interface PedidoRepo extends JpaRepository<Pedido, Integer> {
    List<Pedido> findAllByOrderByFechaDesc();
    List<Pedido> findByMesaNumeroAndPagadoFalse(Integer numero);

    List<Pedido> findByClienteIdClienteOrderByFechaDescIdPedidoDesc(Integer idCliente);
    List<Pedido> findByMesaIdMesaAndPagadoFalseAndEstadoNot(Integer idMesa, String estado);
    List<Pedido> findByTipoAndEstadoOrderByFechaAsc(String tipo, String estado);

    /** Pedidos de hoy más cualquier pedido todavía activo de días anteriores. */
    @Query("select p from Pedido p where p.fecha >= :desde or p.estado in ('RECIBIDO','EN_COCINA','LISTO') order by p.fecha desc")
    List<Pedido> delDiaOActivos(@Param("desde") LocalDateTime desde);

    /** Pedidos que mantienen ocupada una mesa: sin cobrar o todavía sin entregar. */
    @Query("select count(p) from Pedido p where p.mesa.idMesa = :m and p.estado <> 'CANCELADO' and (p.pagado = false or p.estado <> 'ENTREGADO')")
    long abiertosEnMesa(@Param("m") Integer idMesa);

    @Query("select count(p) from Pedido p where p.fecha >= :desde and p.estado <> 'CANCELADO'")
    long contarDesde(@Param("desde") LocalDateTime desde);

    @Query("select sum(p.total) from Pedido p where p.fecha >= :desde and p.estado <> 'CANCELADO'")
    BigDecimal ventasDesde(@Param("desde") LocalDateTime desde);
}
