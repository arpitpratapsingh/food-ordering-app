package com.arpit.foodordering.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.arpit.foodordering.dto.ResponseStructure;
import com.arpit.foodordering.entity.Payment;
import com.arpit.foodordering.enums.*;
import com.arpit.foodordering.service.PaymentService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class PaymentController {
	private final PaymentService service;

	@Value("${app.payments.allow-manual-status:false}")
	private boolean manualStatus;

	public record Request(PaymentMethod paymentMethod) {}

	@PostMapping("/orders/{orderId}/payment")
	@ResponseStatus(HttpStatus.CREATED)
	public ResponseStructure<Payment> create(@PathVariable Long orderId, @RequestBody Request body) {
		return ResponseStructure.of("Payment pending", service.create(orderId, body.paymentMethod()));
	}

	@GetMapping("/payments")
	public ResponseStructure<List<Payment>> list() {
		return ResponseStructure.of("Payments", service.list());
	}

	@GetMapping("/payments/{id}")
	public ResponseStructure<Payment> get(@PathVariable Long id) {
		return ResponseStructure.of("Payment", service.get(id));
	}

	@GetMapping("/orders/{orderId}/payment")
	public ResponseStructure<Payment> forOrder(@PathVariable Long orderId) {
		return ResponseStructure.of("Order payment", service.forOrder(orderId));
	}

	@PatchMapping("/orders/{orderId}/payment")
	public ResponseEntity<ResponseStructure<Payment>> update(
			@PathVariable Long orderId, @RequestParam PaymentStatus status) {
		if (!manualStatus) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
		return ResponseEntity.ok(ResponseStructure.of("Payment updated",
				service.transition(orderId, status)));
	}
}
