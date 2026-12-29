package com.arpit.foodordering.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.arpit.foodordering.dto.ResponseStructure;
import com.arpit.foodordering.entity.OrderItems;
import com.arpit.foodordering.service.OrderItemsService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders/{orderId}/items")
public class OrderItemsController {
	private final OrderItemsService service;

	public record AddItem(Long menuItemId, Integer quantity) {}
	public record Quantity(Integer quantity) {}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ResponseStructure<OrderItems> add(@PathVariable Long orderId, @RequestBody AddItem body) {
		if (body.menuItemId() == null) throw new IllegalArgumentException("Menu item ID required");
		return ResponseStructure.of("Item added", service.add(orderId, body.menuItemId(), body.quantity()));
	}

	@GetMapping
	public ResponseStructure<List<OrderItems>> list(@PathVariable Long orderId) {
		return ResponseStructure.of("Order items", service.list(orderId));
	}

	@GetMapping("/{itemId}")
	public ResponseStructure<OrderItems> get(@PathVariable Long orderId, @PathVariable Long itemId) {
		return ResponseStructure.of("Order item", service.find(service.list(orderId), itemId));
	}

	@PatchMapping("/{itemId}")
	public ResponseStructure<OrderItems> update(@PathVariable Long orderId, @PathVariable Long itemId,
			@RequestBody Quantity body) {
		return ResponseStructure.of("Quantity updated", service.update(orderId, itemId, body.quantity()));
	}

	@DeleteMapping("/{itemId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void remove(@PathVariable Long orderId, @PathVariable Long itemId) {
		service.remove(orderId, itemId);
	}
}
