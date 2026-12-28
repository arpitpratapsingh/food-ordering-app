package com.arpit.foodordering.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.arpit.foodordering.entity.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
	@EntityGraph(attributePaths = "menuItems")
	List<Restaurant> findAll();

	@EntityGraph(attributePaths = "menuItems")
	Optional<Restaurant> findById(Long id);

	public boolean existsByRestaurantName(String restaurantName);
	@EntityGraph(attributePaths = "menuItems")
	public List<Restaurant> findByRestaurantLocation(String restaurantLocation);
	@EntityGraph(attributePaths = "menuItems")
	public Optional<Restaurant> findByRestaurantName(String restaurantName);
	@EntityGraph(attributePaths = "menuItems")
	public List<Restaurant> findByRestaurantRating(Double restaurantRating);
}
