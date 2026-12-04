package com.example.demo.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")  
@RequiredArgsConstructor
public class AuthenticationController 
{
	private final AuthenticationService authenticationServ;
	
	@PostMapping("/registerAdmin")
	public ResponseEntity<AuthenticationResponse> registerAdmin(@Valid @RequestBody RegisterRequest request) 
	{
	    return ResponseEntity.ok(authenticationServ.registerAdmin(request));
	}
	
	@PostMapping("/registerRecruiter")
	public ResponseEntity<AuthenticationResponse> registerRecruiter(@Valid @RequestBody RegisterRequest request) 
	{
	    return ResponseEntity.ok(authenticationServ.registerRecruiter(request));
	}
	
	@PostMapping("/registerCandidate")
	public ResponseEntity<AuthenticationResponse> registerCandidate(@Valid @RequestBody RegisterRequest request) 
	{
	    return ResponseEntity.ok(authenticationServ.registerCandidate(request));
	}
		
	@PostMapping("/authenticate")
	public ResponseEntity<AuthenticationResponse> authenticate(@Valid @RequestBody AuthenticationRequest request) 
	{
	    return ResponseEntity.ok(authenticationServ.authenticate(request));
	}
}
