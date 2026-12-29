package com.arpit.foodordering.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import com.arpit.foodordering.enums.PaymentStatus;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.arpit.foodordering.dto.ResponseStructure;
import com.arpit.foodordering.entity.Customer;
import com.arpit.foodordering.entity.Order;
import com.arpit.foodordering.entity.Restaurant;
import com.arpit.foodordering.enums.Status;
import com.arpit.foodordering.exception.CustomerNotFoundException;
import com.arpit.foodordering.exception.OrderNotFoundException;
import com.arpit.foodordering.exception.RestaurantNotFoundException;
import com.arpit.foodordering.repository.CustomerRepository;
import com.arpit.foodordering.repository.OrderRepository;
import com.arpit.foodordering.repository.RestaurantRepository;

@Service
public class OrderService {

	@Autowired
	OrderRepository orderRepository;
	@Autowired
	CustomerRepository customerRepository;
	@Autowired
	RestaurantRepository restaurantRepository;
	
	@Transactional
	public ResponseStructure<Order> create(Long customerId) {
		Order order = new Order();
		order.setCustomer(customerRepository.findById(customerId)
				.orElseThrow(() -> new CustomerNotFoundException("Customer not found")));
		order.setOrderDateTime(LocalDateTime.now());
		order.setStatus(Status.PENDING);
		order.setTotalAmount(0.0);
		return ResponseStructure.of("Order created", orderRepository.save(order));
	}

	//1. get all orders
	public ResponseStructure<List<Order>> getAllOrders(){
		
		List<Order> orders = orderRepository.findAll();
		
		if(orders.isEmpty()) {
			throw new OrderNotFoundException("Orders do not exist");
		}
		
		ResponseStructure<List<Order>> response = new ResponseStructure<>();
		response.setMessage("Orders retrieved successfully");
		response.setData(orders);
		
		return response;
	}
	
	//2. get orders of a customer
	public ResponseStructure<List<Order>> getOrdersByCustomer(Long customerId){
		
		Optional<Customer> opt = customerRepository.findById(customerId);
		
		if(opt.isEmpty()) {
			throw new CustomerNotFoundException("Customer associated with customer id : "+ customerId +"does not exist");
		}
		
		
		List<Order> orderList = orderRepository.findByCustomer_Id(customerId);
		
		ResponseStructure<List<Order>> response = new ResponseStructure<List<Order>>();
		response.setMessage("Orders retrieved successfully");
		response.setData(orderList);
		
		return response;
		
	}
	
	//3. get by id
	public ResponseStructure<Order> getById(Long id){
		
		Optional<Order> opt = orderRepository.findById(id);
		
		if(opt.isEmpty()) {
			throw new OrderNotFoundException("Orders do not exist");
		}
		
		ResponseStructure<Order> response = new ResponseStructure<>();
		response.setMessage("Order retrieved successfully");
		response.setData(opt.get());
		
		return response;
	}
	
	@Transactional
	public ResponseStructure<Order> updateStatus(Long id, Status status) {
		Order order = orderRepository.lockById(id)
				.orElseThrow(() -> new OrderNotFoundException("Order not found"));
		if (status == null || order.getStatus() == Status.COMPLETED || order.getStatus() == Status.CANCELLED) {
			throw new IllegalArgumentException("Invalid status or order already closed");
		}
		order.getOrderItems().size(); // Load items before the transaction closes.
		if (status == Status.COMPLETED && (order.getPayment() == null
				|| order.getPayment().getPaymentStatus() != PaymentStatus.SUCCESS)) {
			throw new IllegalArgumentException("Complete payment before closing the order");
		}
		if (status == Status.CANCELLED) {
			if (order.getPayment() != null) {
				if (order.getPayment().getPaymentStatus() == PaymentStatus.SUCCESS) {
					throw new IllegalArgumentException("Refund the payment before cancelling");
				}
				if (order.getPayment().getPaymentStatus() == PaymentStatus.PENDING) {
					order.getPayment().setPaymentStatus(PaymentStatus.CANCELLED);
				}
			}
		} else if (order.getOrderItems().isEmpty()) {
			throw new IllegalArgumentException("Add items before processing the order");
		}
		order.setStatus(status);
		return ResponseStructure.of("Order status updated", order);
	}

	@Transactional
	public ResponseStructure<Order> cancelOrder(Long id) {
		return updateStatus(id, Status.CANCELLED);
	}

	//6. get by status
	public ResponseStructure<List<Order>> getByStatus(Status status){
		
		if(status == null) {
			throw new IllegalArgumentException("Status can not be null");
		}
		
		List<Order> orders = orderRepository.findAllByStatus(status);
		
		if(orders.isEmpty()) {
			throw new OrderNotFoundException("Order is empty");
		}
		
		ResponseStructure<List<Order>> response = new ResponseStructure<>();
		response.setMessage("Orders retrieved successfully");
		response.setData(orders);
		
		return response;
		
	}
	
	//7. get by date
	public ResponseStructure<List<Order>> getByOrderDate(LocalDateTime orderDateTime){
		
		if(orderDateTime == null) {
			throw new IllegalArgumentException("Date can not be null");
		}
		
		List<Order> orders = orderRepository.findByOrderDateTime(orderDateTime);
		
		if(orders.isEmpty()) {
			throw new OrderNotFoundException("Order is empty");
		}
		
		ResponseStructure<List<Order>> response = new ResponseStructure<>();
		response.setMessage("Orders retrieved successfully");
		response.setData(orders);
		
		return response;
		
	}
	
	//8. get all order placed in a restaurant
	public ResponseStructure<List<Order>> getOrdersByRestaurant(Long restaurantId){
		
		Optional<Restaurant> opt = restaurantRepository.findById(restaurantId);
		
		if(opt.isEmpty()) {
			throw new RestaurantNotFoundException("Restaurant not found");
		}
		
		List<Order> orderList = orderRepository.findOrdersByRestaurantId(restaurantId);
		
		if(orderList.isEmpty()) {
			throw new OrderNotFoundException("No orders found for this restaurant");
		}
		
		ResponseStructure<List<Order>> response = new ResponseStructure<List<Order>>();
		
		response.setMessage("Orders fetched successfully");
		response.setData(orderList);
		
		return response;
		
	}
}
