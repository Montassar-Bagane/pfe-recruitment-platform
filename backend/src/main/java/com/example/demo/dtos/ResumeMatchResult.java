package com.example.demo.dtos;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ResumeMatchResult {
    private int score;
    private String matchLevel;
    private List<String> matchedSkills;
    private List<String> missingSkills;
    private String summary;
    private String engine;
    private String extractedEmail;
    private String extractedPhone;
}
