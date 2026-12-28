package com.arpit.foodordering.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.arpit.foodordering.entity.*;
import com.arpit.foodordering.enums.Status;
import com.arpit.foodordering.exception.*;
import com.arpit.foodordering.repository.*;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderItemsService {
	private final OrderRepository orders;
	private final MenuItemsRepository menu;
	private final OrderItemsRepository items;

	@Transactional(readOnly = true)
	public List<OrderItems> list(Long orderId) {
		return List.copyOf(orders.findById(orderId)
				.orElseThrow(() -> new OrderNotFoundException("Order not found")).getOrderItems());
	}

	public OrderItems find(List<OrderItems> lines, Long itemId) {
		return lines.stream().filter(line -> itemId.equals(line.getOrderItemId())).findFirst()
				.orElseThrow(() -> new OrderNotFoundException("Item not found in this order"));
	}

	private Order editable(Long id) {
		Order order = orders.lockById(id).orElseThrow(() -> new OrderNotFoundException("Order not found"));
		if (order.getStatus() != Status.PENDING || order.getPayment() != null) {
			throw new IllegalArgumentException("Only pending orders without payment records can be edited");
		}
		return order;
	}

	public OrderItems add(Long orderId, Long menuId, Integer quantity) {
		Order order = editable(orderId);
		MenuItems dish = menu.findById(menuId)
				.orElseThrow(() -> new MenuItemNotFoundException("Menu item not found"));
		for (OrderItems line : order.getOrderItems()) {
			if (menuId.equals(line.getMenuItem().getItemId())) {
				throw new IllegalArgumentException("Update the existing item's quantity");
			}
			if (!dish.getRestaurant().getRestaurantId().equals(line.getMenuItem().getRestaurant().getRestaurantId())) {
				throw new IllegalArgumentException("Order items must belong to one restaurant");
			}
		}
		OrderItems line = new OrderItems();
		line.setOrder(order);
		line.setMenuItem(dish);
		order.getOrderItems().add(line);
		price(order, line, quantity);
		return items.save(line);
	}

	public OrderItems update(Long orderId, Long itemId, Integer quantity) {
		Order order = editable(orderId);
		OrderItems line = find(order.getOrderItems(), itemId);
		price(order, line, quantity);
		return line;
	}

	public void remove(Long orderId, Long itemId) {
		Order order = editable(orderId);
		OrderItems line = find(order.getOrderItems(), itemId);
		order.getOrderItems().remove(line);
		items.delete(line);
		total(order);
	}

	private void price(Order order, OrderItems line, Integer quantity) {
		Double price = line.getMenuItem().getItemPrice();
		if (!Boolean.TRUE.equals(line.getMenuItem().getItemAvailability()) || price == null
				|| !Double.isFinite(price) || price <= 0) {
			throw new IllegalArgumentException("Item unavailable or invalid price");
		}
		if (quantity == null || quantity < 1) {
			throw new IllegalArgumentException("Quantity must be positive");
		}
		line.setQuantity(quantity);
		line.setSubTotal(BigDecimal.valueOf(price).multiply(BigDecimal.valueOf(quantity)).doubleValue());
		total(order);
	}

	private void total(Order order) {
		order.setTotalAmount(order.getOrderItems().stream().map(line -> BigDecimal.valueOf(line.getSubTotal()))
				.reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
	}
}
