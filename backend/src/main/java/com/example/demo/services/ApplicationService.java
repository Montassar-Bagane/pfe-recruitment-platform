package com.example.demo.services;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.models.Candidate;
import com.example.demo.models.Job;
import com.example.demo.models.Status;
import com.example.demo.dtos.ApplicationToCandidateDto;
import com.example.demo.dtos.ApplicationToRecruiterDto;
import com.example.demo.models.Application;
import com.example.demo.models.User;
import com.example.demo.repositories.IApplicationRepository;
import com.example.demo.repositories.IJobRepository;
import com.example.demo.repositories.IUserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ApplicationService
{
	@Autowired
	private IApplicationRepository applicationRep;
	
	@Autowired
	private IUserRepository userRep;
	
	@Autowired
	private IJobRepository jobRep;

	@Value("${application.upload.cv-dir:uploads/cv}")
	private String cvUploadDir;

	public Application addApplication(String description, MultipartFile cv, MultipartFile coverLetter, Long idcandidate, Long idjob) throws IOException 
	{
		if (cv == null || cv.isEmpty()) {
			throw new IllegalArgumentException("A PDF resume (CV) file is required.");
		}
		String cvFilename = cv.getOriginalFilename();
		if (cvFilename == null || !cvFilename.toLowerCase().endsWith(".pdf")) {
			throw new IllegalArgumentException("Only PDF files are accepted for resumes.");
		}

		boolean hasCoverLetterFile = coverLetter != null && !coverLetter.isEmpty();
		if (!hasCoverLetterFile && (description == null || description.trim().length() < 10)) {
			throw new IllegalArgumentException("Please upload a PDF cover letter.");
		}
		if (hasCoverLetterFile) {
			String clFilename = coverLetter.getOriginalFilename();
			if (clFilename == null || !clFilename.toLowerCase().endsWith(".pdf")) {
				throw new IllegalArgumentException("Only PDF files are accepted for cover letters.");
			}
		}

		Optional<User> user = userRep.findById(idcandidate);
		Candidate candidate = (Candidate) user.orElseThrow(() -> new IllegalArgumentException("Candidate not found with id: " + idcandidate));
		Job job = jobRep.findById(idjob).orElseThrow(() -> new IllegalArgumentException("Job not found with id: " + idjob));
		
		Application application2 = new Application();
		application2.setCandidate(candidate);
		application2.setJob(job);
		application2.setDescription(description != null ? description.trim() : "PDF Cover Letter attached");
		
		Application savedApplication = applicationRep.save(application2);
		
		Path path = Paths.get(cvUploadDir).toAbsolutePath().normalize();
		if (!Files.exists(path)) {
			Files.createDirectories(path);
		}
		
		String cleanFirst = candidate.getFirstname() != null ? candidate.getFirstname().replaceAll("[^a-zA-Z0-9]", "") : "candidate";
		String cleanLast = candidate.getLastname() != null ? candidate.getLastname().replaceAll("[^a-zA-Z0-9]", "") : "";
		String fileName = savedApplication.getId() + "_" + cleanFirst + "-" + cleanLast + ".pdf";
		Path filePath = path.resolve(fileName);
		byte[] cvBytes = cv.getBytes();
		Files.write(filePath, cvBytes);
		savedApplication.setCv(filePath.toUri().toString());

		String cvText = AiMatchingService.extractPdfText(cvBytes);
		savedApplication.setExtractedName(AiMatchingService.extractName(cvText));
		savedApplication.setExtractedEmail(AiMatchingService.extractEmail(cvText));
		savedApplication.setExtractedPhone(AiMatchingService.extractPhone(cvText));

		if (hasCoverLetterFile) {
			String clFileName = savedApplication.getId() + "_" + cleanFirst + "-" + cleanLast + "_cover_letter.pdf";
			Path clPath = path.resolve(clFileName);
			Files.copy(coverLetter.getInputStream(), clPath, StandardCopyOption.REPLACE_EXISTING);
			savedApplication.setCoverLetter(clPath.toUri().toString());
		}

		return applicationRep.save(savedApplication);
	}
	
	public byte[] getCV(Long id) throws IOException {
		Application application = applicationRep.findById(id).orElseThrow(() -> new IllegalArgumentException("Application not found with id: " + id));
		return readPdfBytes(application.getCv());
	}

	public byte[] getCoverLetter(Long id) throws IOException {
		Application application = applicationRep.findById(id).orElseThrow(() -> new IllegalArgumentException("Application not found with id: " + id));
		return readPdfBytes(application.getCoverLetter());
	}

	private byte[] readPdfBytes(String filePath) throws IOException {
		if (filePath == null || filePath.isBlank()) {
			return new byte[0];
		}
		Path path = filePath.startsWith("file:") ? Path.of(URI.create(filePath)) : Paths.get(filePath);
		if (!Files.exists(path)) {
			return new byte[0];
		}
		return Files.readAllBytes(path);
	}
	
	public List<Application> getAllApplications() 
	{
		return applicationRep.findAll();
	}
	
	public int getNumberOfApplications() 
	{
		List<Application> applications = applicationRep.findAll();
		return applications.size();
	}
	
	public List<ApplicationToCandidateDto> getApplicationsByCandidateId(Long CandidateId) 
	{
		 List<Application> applications = applicationRep.findByCandidateId(CandidateId);
		 return applications.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
	
	private ApplicationToCandidateDto convertToDTO(Application application) 
	{
		ApplicationToCandidateDto dto = new ApplicationToCandidateDto();
        dto.setId(application.getId());
        dto.setStatus(application.getStatus());
        if (application.getJob() != null) {
            dto.setTitle(application.getJob().getTitle());
            dto.setCompany(application.getJob().getCompany());
            dto.setType(application.getJob().getType());
        }
        return dto;
    }
		
	public List<ApplicationToRecruiterDto> getApplicationsByJobId(Long JobId) 
	{
		List<Application> applications = applicationRep.findByJobId(JobId);
		return applications.stream().map(this::convertToDTO2).collect(Collectors.toList());
    }
	
	private ApplicationToRecruiterDto convertToDTO2(Application application) 
	{
		if (application.getExtractedName() == null && application.getExtractedEmail() == null && application.getExtractedPhone() == null) {
			try {
				byte[] cvBytes = readPdfBytes(application.getCv());
				if (cvBytes.length > 0) {
					String cvText = AiMatchingService.extractPdfText(cvBytes);
					application.setExtractedName(AiMatchingService.extractName(cvText));
					application.setExtractedEmail(AiMatchingService.extractEmail(cvText));
					application.setExtractedPhone(AiMatchingService.extractPhone(cvText));
					applicationRep.save(application);
				}
			} catch (IOException ignored) {
			}
		}

		ApplicationToRecruiterDto dto = new ApplicationToRecruiterDto();
        dto.setId(application.getId());
        if (application.getExtractedName() != null && !application.getExtractedName().isBlank()) {
            dto.setFirstname(application.getExtractedName());
            dto.setLastname("");
        } else if (application.getCandidate() != null) {
            dto.setFirstname(application.getCandidate().getFirstname());
            dto.setLastname(application.getCandidate().getLastname());
        }
        if (application.getExtractedEmail() != null && !application.getExtractedEmail().isBlank()) {
            dto.setEmail(application.getExtractedEmail());
        } else if (application.getCandidate() != null) {
            dto.setEmail(application.getCandidate().getEmail());
        }
        if (application.getExtractedPhone() != null && !application.getExtractedPhone().isBlank()) {
            dto.setPhone(application.getExtractedPhone());
        } else if (application.getCandidate() != null) {
            dto.setPhone(application.getCandidate().getPhone());
        }
        dto.setDescription(application.getDescription());
        dto.setStatus(application.getStatus());
        dto.setCv(application.getCv());
        dto.setCoverLetter(application.getCoverLetter());
        return dto;
    }
	
	public int getNumberApplicationsByJobId(Long jobId) {
		List<Application> applications = applicationRep.findByJobId(jobId);
		return applications.size();
	}
	
	public Application updateApplicationToAccepted(Long idapplication) 
	{	
		Application application2 = applicationRep.findById(idapplication).orElseThrow();
		application2.setStatus(Status.ACCEPTED);	
		return applicationRep.save(application2);
	}
	
	public Application updateApplicationToRefused(Long idapplication) 
	{	
		Application application2 = applicationRep.findById(idapplication).orElseThrow();
		application2.setStatus(Status.REFUSED);
		return applicationRep.save(application2);
	}
	
	public void deleteApplication(Long idcandidate, Long idapplication) 
	{
		Application application = applicationRep.findById(idapplication).orElse(null);
		if (application != null && application.getCandidate() != null && application.getCandidate().getId().equals(idcandidate))
		{
			applicationRep.deleteById(idapplication);
		}
	}
}
