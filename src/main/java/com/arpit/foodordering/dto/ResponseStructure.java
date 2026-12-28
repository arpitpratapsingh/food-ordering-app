package com.arpit.foodordering.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ResponseStructure<T> {
	public static <T> ResponseStructure<T> of(String message, T data) {
		ResponseStructure<T> response = new ResponseStructure<>();
		response.setMessage(message);
		response.setData(data);
		return response;
	}

	private String message;
	private T data;
}
