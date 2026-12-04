package com.dumbo.repo;

import com.dumbo.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface MesaRepo extends JpaRepository<Mesa, Integer> {
    Optional<Mesa> findByNumero(Integer numero);
    List<Mesa> findAllByOrderByNumeroAsc();
}
