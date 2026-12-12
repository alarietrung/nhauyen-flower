package com.nhauyen.flower.repository;

import com.nhauyen.flower.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"orderDetails", "orderDetails.product"})
    List<Order> findByAccountUsernameOrderByIdDesc(String accountUsername);

    List<Order> findByAccountUsername(String accountUsername);
}
