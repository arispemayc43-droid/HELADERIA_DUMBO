package com.dumbo.repo;

import com.dumbo.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface MeseroRepo extends JpaRepository<Mesero, Integer> {
    Optional<Mesero> findByUsername(String username);
    List<Mesero> findAllByOrderByNombreAsc();
}
