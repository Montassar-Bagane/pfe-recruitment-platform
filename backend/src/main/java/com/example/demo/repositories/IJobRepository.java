package com.example.demo.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.example.demo.models.Job;

import jakarta.transaction.Transactional;

@Repository
public interface IJobRepository extends JpaRepository<Job, Long>
{
	List<Job> findByRecruiterId(Long RecruiterId);

	@Transactional
	@Modifying
	@Query(value = "UPDATE jobs SET deleted = false, deleted_at = NULL WHERE company IN ('TechCorp Global', 'CloudScale Inc', 'ModernWeb Studio')", nativeQuery = true)
	int restoreDemoJobs();
}
