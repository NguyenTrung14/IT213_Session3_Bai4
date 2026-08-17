package com.example.demo.it213_session3_bai4.candidate;

import java.util.List;

/**
 * Structured, but not yet trusted, data returned by the LLM.
 */
public record CandidateExtraction(
        String fullName,
        String phone,
        String email,
        List<String> skills,
        Integer yearsExperience) {

    public CandidateExtraction {
        skills = skills == null ? List.of() : List.copyOf(skills);
    }
}
