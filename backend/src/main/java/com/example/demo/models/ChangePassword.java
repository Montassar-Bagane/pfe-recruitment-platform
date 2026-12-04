package com.example.demo.models;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePassword(
		@NotBlank(message = "Password is required")
		@Size(min = 6, max = 100, message = "Password must be at least 6 characters")
		String password,
		
		@NotBlank(message = "Confirm password is required")
		String confirmPassword
) 
{

}
