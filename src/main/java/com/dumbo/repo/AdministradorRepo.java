package com.dumbo.repo;

import com.dumbo.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface AdministradorRepo extends JpaRepository<Administrador, Integer> {
    Optional<Administrador> findByUsername(String username);
    List<Administrador> findAllByOrderByNombreAsc();
}
