package com.example.demo.controllers;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.dtos.ResumeMatchResult;
import com.example.demo.services.AiMatchingService;

@RestController
@RequestMapping("/api/ai")
public class AiMatchingController {

    @Autowired
    private AiMatchingService aiMatchingService;

    @GetMapping("/matchApplication/{applicationId}")
    public ResumeMatchResult matchApplication(@PathVariable Long applicationId) throws IOException {
        return aiMatchingService.matchApplication(applicationId);
    }

    @PostMapping(value = "/matchJob/{jobId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResumeMatchResult matchUploadedCvToJob(
            @PathVariable Long jobId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String coverLetter) throws IOException {
        return aiMatchingService.matchUploadedCvToJob(jobId, file, coverLetter);
    }
}
