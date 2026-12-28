package com.arpit.foodordering.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.arpit.foodordering.entity.Order;
import com.arpit.foodordering.enums.Status;

public interface OrderRepository extends JpaRepository<Order, Long> {
	@EntityGraph(attributePaths = {"orderItems.menuItem", "customer", "payment"})
	List<Order> findAll();

	@EntityGraph(attributePaths = {"orderItems.menuItem", "customer", "payment"})
	Optional<Order> findById(Long id);


	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from Order o where o.id = :id")
	Optional<Order> lockById(@Param("id") Long id);

	@EntityGraph(attributePaths = {"orderItems.menuItem", "customer", "payment"})
	List<Order> findByCustomer_Id(Long id);

	@EntityGraph(attributePaths = {"orderItems.menuItem", "customer", "payment"})
	List<Order> findAllByStatus(Status status);
	@EntityGraph(attributePaths = {"orderItems.menuItem", "customer", "payment"})
	public List<Order> findByOrderDateTime(LocalDateTime orderDateTime);
	
	@EntityGraph(attributePaths = {"orderItems.menuItem", "customer", "payment"})
	@Query("""
		    SELECT DISTINCT o
		    FROM Order o
		    JOIN o.orderItems oi
		    JOIN oi.menuItem mi
		    WHERE mi.restaurant.restaurantId = :restaurantId
		    """)
		List<Order> findOrdersByRestaurantId(
		        @Param("restaurantId") Long restaurantId);
}
