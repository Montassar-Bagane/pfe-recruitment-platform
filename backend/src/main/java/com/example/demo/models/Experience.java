package com.example.demo.models;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Entity
@Getter
@Setter
@ToString
@Table(name = "experiences")
@SQLDelete(sql = "UPDATE experiences SET deleted = true, deleted_at = NOW() WHERE id = ?")
@SQLRestriction("deleted = false")
public class Experience 
{
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@NotBlank(message = "Experience title is required")
	private String title;
	
	@NotBlank(message = "Organization is required")
	private String organization;
	
	private String city;
	
	private LocalDate start_date;
	
	private LocalDate end_date;
	
	@Column(length = 1000)
	private String description;

	@JsonIgnore
	@Column(nullable = false, columnDefinition = "boolean default false")
	private boolean deleted = false;

	@JsonIgnore
	private LocalDateTime deletedAt;
	
	@ManyToOne
	@JoinColumn
	private Candidate candidate;
}
