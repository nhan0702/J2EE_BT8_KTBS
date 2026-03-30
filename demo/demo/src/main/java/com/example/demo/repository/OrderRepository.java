package com.example.demo.repository;

import com.example.demo.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Integer> {
    @Query("""
            select distinct o
            from Order o
            left join fetch o.orderDetails od
            left join fetch od.product
            where o.account.login_name = :loginName
            order by o.orderDate desc
            """)
    List<Order> findOrderHistoryByLoginName(@Param("loginName") String loginName);

    @Query("""
            select o
            from Order o
            where o.id = :orderId and o.account.login_name = :loginName
            """)
    java.util.Optional<Order> findOwnedOrderById(@Param("orderId") Integer orderId, @Param("loginName") String loginName);
}
