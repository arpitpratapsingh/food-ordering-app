package com.arpit.foodordering;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import com.arpit.foodordering.entity.*;
import com.arpit.foodordering.enums.PaymentStatus;
import com.arpit.foodordering.repository.*;
import com.arpit.foodordering.service.*;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class OrderingApiTests {
	@Autowired WebApplicationContext context;
	@Autowired CustomerRepository customers;
	@Autowired MenuItemsRepository menu;
	@Autowired RestaurantRepository restaurants;
	@Autowired PaymentService payments;
	@Autowired OrderService orders;
	MockMvc mvc;
	Long customerId, orderId, dishId, restaurantId;
	String items, payment;

	@BeforeEach
	void setup() throws Exception {
		mvc = MockMvcBuilders.webAppContextSetup(context).build();
		customerId = customers.save(new Customer()).getId();
		Restaurant restaurant = restaurants.save(new Restaurant());
		restaurantId = restaurant.getRestaurantId();
		MenuItems dish = new MenuItems();
		dish.setRestaurant(restaurant);
		dish.setItemAvailability(true);
		dish.setItemPrice(12.50);
		dishId = menu.save(dish).getItemId();
		String result = mvc.perform(post("/order/customerId/" + customerId))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		orderId = new ObjectMapper().readTree(result).at("/data/id").asLong();
		items = "/api/orders/" + orderId + "/items";
		payment = "/api/orders/" + orderId + "/payment";
	}

	Long add() throws Exception {
		String result = mvc.perform(post(items).contentType("application/json")
				.content("{\"menuItemId\":" + dishId + ",\"quantity\":2}"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.subTotal").value(25.0))
				.andReturn().getResponse().getContentAsString();
		return new ObjectMapper().readTree(result).at("/data/orderItemId").asLong();
	}

	@Test
	void editsAreScopedAndRecalculateTotals() throws Exception {
		Long line = add();
		String path = items + "/" + line;
		mvc.perform(get(path)).andExpect(status().isOk());
		mvc.perform(get(items)).andExpect(jsonPath("$.data.length()").value(1));
		mvc.perform(patch(path).contentType("application/json").content("{\"quantity\":0}"))
				.andExpect(status().isBadRequest());
		mvc.perform(patch(path).contentType("application/json").content("{\"quantity\":3}"))
				.andExpect(status().isOk());
		mvc.perform(get("/order/id/" + orderId)).andExpect(jsonPath("$.data.totalAmount").value(37.5));
		mvc.perform(get("/order/customerId/" + customerId)).andExpect(status().isOk());
		mvc.perform(get("/order/restaurantId/" + restaurantId)).andExpect(status().isOk());
		Long other = orders.create(customerId).getData().getId();
		mvc.perform(delete("/api/orders/" + other + "/items/" + line)).andExpect(status().isNotFound());
		mvc.perform(delete("/menuitem/" + dishId)).andExpect(status().isConflict());
		mvc.perform(delete(path)).andExpect(status().isNoContent());
		mvc.perform(get("/order/id/" + orderId)).andExpect(jsonPath("$.data.totalAmount").value(0.0));
		mvc.perform(delete("/menuitem/" + dishId)).andExpect(status().isNoContent());
	}

	@Test
	void paymentUsesOrderTotalAndLocksItems() throws Exception {
		String body = "{\"paymentMethod\":\"UPI\"}";
		mvc.perform(post(payment).contentType("application/json").content(body)).andExpect(status().isBadRequest());
		Long line = add();
		mvc.perform(post(payment).contentType("application/json").content(body))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.paymentAmount").value(25.0));
		mvc.perform(get(payment)).andExpect(jsonPath("$.data.paymentStatus").value("PENDING"));
		mvc.perform(post(payment).contentType("application/json").content(body)).andExpect(status().isBadRequest());
		mvc.perform(delete(items + "/" + line)).andExpect(status().isBadRequest());
		mvc.perform(patch(payment + "?status=SUCCESS")).andExpect(status().isForbidden());
		assertThrows(IllegalArgumentException.class, () -> orders.updateStatus(orderId, com.arpit.foodordering.enums.Status.COMPLETED));
		payments.transition(orderId, PaymentStatus.SUCCESS);
		assertThrows(IllegalArgumentException.class, () -> orders.cancelOrder(orderId));
		payments.transition(orderId, PaymentStatus.REFUNDED);
		mvc.perform(patch("/order/" + orderId + "/cancel")).andExpect(status().isAccepted());
		mvc.perform(patch("/order/update/status/" + orderId + "?status=PENDING")).andExpect(status().isBadRequest());
	}
}
