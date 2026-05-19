package com.ZapHire.ZapHire_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScreeningResult {

    private double totalScore;          // 0-100
    private double skillsScore;         // 0-50
    private double experienceScore;     // 0-30
    private double keywordScore;        // 0-20

    private String grade;               // A+, A, B+, B, C, D
    private String recommendation;      // SHORTLIST, REVIEW, REJECT

    private List<String> matchedSkills;
    private List<String> missingSkills;

    private int requiredExperienceYears;
    private int detectedExperienceYears;
}