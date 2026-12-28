package com.arpit.foodordering.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.arpit.foodordering.entity.Order;
import com.arpit.foodordering.entity.Payment;
import com.arpit.foodordering.enums.*;
import com.arpit.foodordering.exception.*;
import com.arpit.foodordering.repository.*;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {
	private final OrderRepository orders;
	private final PaymentRepository payments;

	public List<Payment> list() {
		return payments.findAll();
	}

	public Payment get(Long id) {
		return payments.findById(id).orElseThrow(() -> new PaymentNotFoundException("Payment not found"));
	}

	public Payment forOrder(Long id) {
		return payments.findByOrder_Id(id).orElseThrow(() -> new PaymentNotFoundException("Payment not found"));
	}

	private Order lock(Long id) {
		return orders.lockById(id).orElseThrow(() -> new OrderNotFoundException("Order not found"));
	}

	@Transactional
	public Payment create(Long orderId, PaymentMethod method) {
		Order order = lock(orderId);
		if (method == null || order.getStatus() == Status.COMPLETED || order.getStatus() == Status.CANCELLED || order.getOrderItems().isEmpty()
				|| order.getTotalAmount() == null || order.getTotalAmount() <= 0) {
			throw new IllegalArgumentException("A payment method and a non-empty, active order are required");
		}
		Payment payment = order.getPayment();
		if (payment == null) {
			payment = new Payment();
			payment.setOrder(order);
			order.setPayment(payment);
		} else if (payment.getPaymentStatus() != PaymentStatus.FAILED
				&& payment.getPaymentStatus() != PaymentStatus.CANCELLED) {
			throw new IllegalArgumentException("Payment already exists");
		}
		payment.setPaymentMethod(method);
		payment.setPaymentAmount(BigDecimal.valueOf(order.getTotalAmount()));
		payment.setPaymentStatus(PaymentStatus.PENDING);
		return payments.save(payment);
	}

	@Transactional
	public Payment transition(Long orderId, PaymentStatus next) {
		Payment payment = lock(orderId).getPayment();
		if (payment == null) throw new PaymentNotFoundException("Payment not found");
		boolean allowed = switch (payment.getPaymentStatus()) {
			case PENDING -> next == PaymentStatus.SUCCESS || next == PaymentStatus.FAILED
					|| next == PaymentStatus.CANCELLED;
			case SUCCESS -> next == PaymentStatus.REFUNDED;
			default -> false;
		};
		if (!allowed) throw new IllegalArgumentException("Invalid payment status change");
		payment.setPaymentStatus(next);
		return payment;
	}
}
