package com.dumbo.repo;

import com.dumbo.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface ClienteRepo extends JpaRepository<Cliente, Integer> {
    Optional<Cliente> findByEmail(String email);
}
