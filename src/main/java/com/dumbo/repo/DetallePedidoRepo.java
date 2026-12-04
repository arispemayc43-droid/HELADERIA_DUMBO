package com.dumbo.repo;

import com.dumbo.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface DetallePedidoRepo extends JpaRepository<DetallePedido, Integer> {
    List<DetallePedido> findByPedidoIdPedido(Integer idPedido);
}
