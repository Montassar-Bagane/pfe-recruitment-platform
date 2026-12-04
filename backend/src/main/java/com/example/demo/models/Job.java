package com.example.demo.models;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Entity
@Getter
@Setter
@ToString
@Table(name = "jobs")
@SQLDelete(sql = "UPDATE jobs SET deleted = true, deleted_at = NOW() WHERE id = ?")
@SQLRestriction("deleted = false")
public class Job 
{
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@NotBlank(message = "Company name is required")
	@Size(min = 2, max = 100, message = "Company name must be between 2 and 100 characters")
	private String company;

	@NotBlank(message = "Job title is required")
	@Size(min = 2, max = 120, message = "Job title must be between 2 and 120 characters")
	private String title;

	@NotBlank(message = "Contract type is required")
	private String type;

	@NotBlank(message = "Salary is required")
	private String salary;

	@NotBlank(message = "Salary unit is required")
	private String unit;

	@NotBlank(message = "Work schedule type is required")
	private String timeType;

	@NotBlank(message = "Job description is required")
	@Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
	@Column(length = 2000)
	private String description;

	@JsonIgnore
	@Column(nullable = false, columnDefinition = "boolean default false")
	private boolean deleted = false;

	@JsonIgnore
	private LocalDateTime deletedAt;
	
	@JsonIgnore
	@ManyToOne
	@JoinColumn
	private Recruiter recruiter;
	
	@JsonIgnore
	@ManyToMany(mappedBy = "listjobs")
	private List<Candidate> listcandidates = new ArrayList<>();
	
	@JsonIgnore
	@OneToMany(mappedBy = "job")
	private List<Speciality> listSpecialties = new ArrayList<>();
}
