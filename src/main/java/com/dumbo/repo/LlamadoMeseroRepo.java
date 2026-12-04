package com.dumbo.repo;

import com.dumbo.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface LlamadoMeseroRepo extends JpaRepository<LlamadoMesero, Integer> {
    List<LlamadoMesero> findByEstadoOrderByFechaDesc(String estado);
    List<LlamadoMesero> findByEstadoInOrderByFechaAsc(Collection<String> estados);
    List<LlamadoMesero> findByMeseroIdMeseroAndEstadoOrderByFechaAsc(Integer idMesero, String estado);
    long countByEstado(String estado);
}
