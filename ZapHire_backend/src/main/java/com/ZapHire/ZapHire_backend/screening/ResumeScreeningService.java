package com.ZapHire.ZapHire_backend.screening;

import com.ZapHire.ZapHire_backend.dto.ScreeningResult;
import com.ZapHire.ZapHire_backend.entity.JobPosting;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeScreeningService {

    private final ResumeTextExtractor textExtractor;

    // Common words to ignore during keyword matching
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "are", "have",
            "will", "from", "they", "been", "has", "were", "said", "each",
            "which", "their", "time", "about", "would", "make", "than",
            "into", "could", "other", "then", "its", "two", "more", "very",
            "what", "know", "just", "first", "over", "think", "also", "back",
            "after", "use", "how", "our", "work", "well", "way", "even",
            "new", "want", "any", "these", "give", "most", "should", "good"
    );

    /**
     * Main method — screens a resume against a job posting
     */
    public ScreeningResult screen(String resumePath, JobPosting job) {

        log.info("Starting resume screening for job: {}", job.getTitle());

        // 1. Extract text from resume file
        String resumeText = textExtractor.extractText(resumePath);

        if (resumeText.isBlank()) {
            log.warn("Could not extract text from resume: {}", resumePath);
            return buildFailedResult();
        }

        // 2. Score across 3 dimensions
        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();

        double skillsScore      = scoreSkills(resumeText, job.getSkillsRequired(),
                matchedSkills, missingSkills);
        int[] experienceData    = extractExperience(resumeText);
        double experienceScore  = scoreExperience(experienceData[0],
                parseRequiredExperience(job.getExperienceRequired()));
        double keywordScore     = scoreKeywords(resumeText, job.getDescription());

        // 3. Calculate total (weighted)
        double totalScore = skillsScore + experienceScore + keywordScore;
        totalScore = Math.min(100.0, Math.max(0.0, totalScore)); // clamp 0-100

        // 4. Determine grade and recommendation
        String grade          = calculateGrade(totalScore);
        String recommendation = calculateRecommendation(totalScore);

        log.info("Screening complete — Total: {}, Grade: {}, Recommendation: {}",
                totalScore, grade, recommendation);

        return ScreeningResult.builder()
                .totalScore(Math.round(totalScore * 10.0) / 10.0)
                .skillsScore(Math.round(skillsScore * 10.0) / 10.0)
                .experienceScore(Math.round(experienceScore * 10.0) / 10.0)
                .keywordScore(Math.round(keywordScore * 10.0) / 10.0)
                .grade(grade)
                .recommendation(recommendation)
                .matchedSkills(matchedSkills)
                .missingSkills(missingSkills)
                .requiredExperienceYears(parseRequiredExperience(job.getExperienceRequired()))
                .detectedExperienceYears(experienceData[0])
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SKILLS SCORING — max 50 points
    // ─────────────────────────────────────────────────────────────────────────
    private double scoreSkills(String resumeText,
                               String skillsRequired,
                               List<String> matchedSkills,
                               List<String> missingSkills) {

        if (skillsRequired == null || skillsRequired.isBlank()) {
            return 25.0; // neutral score if no skills specified
        }

        // Parse skills from comma-separated string
        List<String> requiredSkills = Arrays.stream(skillsRequired.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toList());

        if (requiredSkills.isEmpty()) return 25.0;

        for (String skill : requiredSkills) {
            // Check if skill appears in resume (handles multi-word skills too)
            if (resumeText.contains(skill)) {
                matchedSkills.add(skill);
            } else {
                missingSkills.add(skill);
            }
        }

        double matchRatio = (double) matchedSkills.size() / requiredSkills.size();
        return Math.round(matchRatio * 50.0 * 10.0) / 10.0;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // EXPERIENCE SCORING — max 30 points
    // ─────────────────────────────────────────────────────────────────────────
    private double scoreExperience(int detectedYears, int requiredYears) {

        if (requiredYears == 0) return 30.0; // no requirement = full score

        if (detectedYears == 0) return 5.0;  // couldn't detect = minimal score

        if (detectedYears >= requiredYears + 3) return 30.0;   // significantly exceeds
        if (detectedYears >= requiredYears + 1) return 28.0;   // exceeds by 1-2 years
        if (detectedYears == requiredYears)      return 25.0;  // exact match
        if (detectedYears == requiredYears - 1)  return 18.0;  // 1 year short
        if (detectedYears == requiredYears - 2)  return 10.0;  // 2 years short

        // More than 2 years short — proportional score
        return Math.max(0, (double) detectedYears / requiredYears * 10.0);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // KEYWORD SCORING — max 20 points
    // ─────────────────────────────────────────────────────────────────────────
    private double scoreKeywords(String resumeText, String jobDescription) {

        if (jobDescription == null || jobDescription.isBlank()) return 10.0;

        // Extract meaningful words from JD (length > 4, not stop words)
        List<String> jdKeywords = Arrays.stream(
                        jobDescription.toLowerCase().split("\\W+"))
                .filter(w -> w.length() > 4)
                .filter(w -> !STOP_WORDS.contains(w))
                .distinct()
                .collect(Collectors.toList());

        if (jdKeywords.isEmpty()) return 10.0;

        long matchCount = jdKeywords.stream()
                .filter(resumeText::contains)
                .count();

        double matchRatio = (double) matchCount / jdKeywords.size();
        return Math.round(matchRatio * 20.0 * 10.0) / 10.0;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Detects years of experience from resume text
     * Handles: "3 years", "3+ years", "3.5 years", "three years"
     * Returns [maxYearsFound, count]
     */
    private int[] extractExperience(String resumeText) {
        // Pattern matches: 3 years, 3+ years, 3.5 years, 10 years
        Pattern pattern = Pattern.compile(
                "(\\d+\\.?\\d*)\\s*\\+?\\s*(?:years?|yrs?)"
        );
        Matcher matcher = pattern.matcher(resumeText);

        int maxYears = 0;
        while (matcher.find()) {
            try {
                double years = Double.parseDouble(matcher.group(1));
                maxYears = (int) Math.max(maxYears, Math.ceil(years));
            } catch (NumberFormatException e) {
                // skip unparseable
            }
        }

        return new int[]{maxYears};
    }

    /**
     * Parses required experience from job posting string
     * Handles: "3 years", "3-5 years", "2+ years", "Fresher", "0-1 years"
     */
    private int parseRequiredExperience(String experienceRequired) {
        if (experienceRequired == null || experienceRequired.isBlank()) return 0;

        String lower = experienceRequired.toLowerCase();

        if (lower.contains("fresher") || lower.contains("0")) return 0;

        // Extract first number found: "3-5 years" → 3
        Pattern pattern = Pattern.compile("(\\d+)");
        Matcher matcher = pattern.matcher(lower);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        return 0;
    }

    private String calculateGrade(double score) {
        if (score >= 90) return "A+";
        if (score >= 80) return "A";
        if (score >= 70) return "B+";
        if (score >= 60) return "B";
        if (score >= 50) return "C";
        if (score >= 40) return "D";
        return "F";
    }

    private String calculateRecommendation(double score) {
        if (score >= 70) return "SHORTLIST";
        if (score >= 50) return "REVIEW";
        return "REJECT";
    }

    private ScreeningResult buildFailedResult() {
        return ScreeningResult.builder()
                .totalScore(0.0)
                .skillsScore(0.0)
                .experienceScore(0.0)
                .keywordScore(0.0)
                .grade("F")
                .recommendation("REJECT")
                .matchedSkills(List.of())
                .missingSkills(List.of())
                .requiredExperienceYears(0)
                .detectedExperienceYears(0)
                .build();
    }
}