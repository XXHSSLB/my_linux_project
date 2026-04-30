package com.example.resume.model;

import java.util.List;

public record ResumePreview(
        ResumeForm form,
        List<String> skillItems,
        List<String> educationItems,
        List<List<String>> experienceItems,
        List<List<String>> projectItems,
        String professionalSummary,
        List<String> highlightItems,
        String skillSummary) {
}
