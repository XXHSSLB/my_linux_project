package com.example.resume.service;

import com.example.resume.model.ResumeForm;
import com.example.resume.model.ResumePreview;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ResumeEnhancementService {

    public ResumePreview buildPreview(ResumeForm form) {
        List<String> skillItems = toLines(form.getSkills());
        List<String> educationItems = toLines(form.getEducation());
        List<List<String>> experienceItems = toParagraphs(form.getExperience());
        List<List<String>> projectItems = toParagraphs(form.getProjects());

        return new ResumePreview(
                form,
                skillItems,
                educationItems,
                experienceItems,
                projectItems,
                buildProfessionalSummary(form, skillItems),
                buildHighlightItems(form, skillItems, experienceItems, projectItems),
                buildSkillSummary(skillItems));
    }

    public ResumeForm polish(ResumeForm form) {
        ResumeForm polished = copy(form);
        polished.setSummary(polishSummary(form));
        polished.setSkills(polishSkills(form.getSkills()));
        polished.setEducation(polishEducation(form.getEducation()));
        polished.setExperience(polishSection(form.getExperience(), false));
        polished.setProjects(polishSection(form.getProjects(), true));
        return polished;
    }

    private ResumeForm copy(ResumeForm form) {
        ResumeForm copied = new ResumeForm();
        copied.setFullName(form.getFullName());
        copied.setTargetRole(form.getTargetRole());
        copied.setEmail(form.getEmail());
        copied.setPhone(form.getPhone());
        copied.setLocation(form.getLocation());
        copied.setSummary(form.getSummary());
        copied.setSkills(form.getSkills());
        copied.setEducation(form.getEducation());
        copied.setExperience(form.getExperience());
        copied.setProjects(form.getProjects());
        return copied;
    }

    private String polishSummary(ResumeForm form) {
        ResumePreview preview = buildPreview(form);
        String summary = preview.professionalSummary();
        if (!summary.contains("结果") && !summary.contains("交付")) {
            summary = ensureSentence(summary + "，具备较强的执行力、协作意识与结果导向。");
        }
        return summary;
    }

    private String polishSkills(String value) {
        return toLines(value).stream()
                .map(String::trim)
                .distinct()
                .collect(Collectors.joining("\n"));
    }

    private String polishEducation(String value) {
        return toLines(value).stream()
                .map(this::ensureSentence)
                .collect(Collectors.joining("\n"));
    }

    private String polishSection(String value, boolean projectSection) {
        List<List<String>> blocks = toParagraphs(value);
        if (blocks.isEmpty()) {
            return value;
        }

        return blocks.stream()
                .map(block -> polishBlock(block, projectSection))
                .collect(Collectors.joining("\n\n"));
    }

    private String polishBlock(List<String> block, boolean projectSection) {
        List<String> polishedLines = new ArrayList<>();
        polishedLines.add(block.get(0).trim());

        List<String> detailLines = block.size() > 1 ? block.subList(1, block.size()) : Collections.emptyList();
        if (detailLines.isEmpty()) {
            polishedLines.add(projectSection
                    ? "负责项目方案设计、功能实现与推进落地，确保项目具备清晰价值表达。"
                    : "承担相关工作推进与执行落地，保障业务需求稳定交付。");
        } else {
            for (String line : detailLines) {
                polishedLines.add(polishDetailLine(line, projectSection));
            }
        }

        return String.join("\n", polishedLines);
    }

    private String polishDetailLine(String line, boolean projectSection) {
        String normalized = stripBullet(line).trim();
        if (normalized.isEmpty()) {
            return "";
        }

        if (normalized.startsWith("负责") && !normalized.contains("保障")) {
            normalized = normalized + "，保障相关模块稳定交付";
        } else if (normalized.startsWith("参与") && !normalized.contains("协同")) {
            normalized = normalized + "，协同推进方案落地与版本交付";
        } else if (normalized.startsWith("优化") && !containsResultWord(normalized)) {
            normalized = normalized + "，持续提升性能表现与使用体验";
        } else if (normalized.startsWith("实现") && !containsResultWord(normalized)) {
            normalized = normalized + "，满足业务需求并提升交付效率";
        } else if (normalized.startsWith("支持") && !containsResultWord(normalized)) {
            normalized = normalized + "，保证业务流程顺畅运行";
        } else if (normalized.startsWith("独立完成") && !containsResultWord(normalized)) {
            normalized = normalized + "，形成可复用的成果输出";
        } else if (!startsWithActionVerb(normalized)) {
            normalized = (projectSection ? "围绕项目目标，" : "围绕岗位职责，") + normalized;
        }

        return ensureSentence(normalized);
    }

    private boolean startsWithActionVerb(String value) {
        String[] verbs = {"负责", "参与", "主导", "推动", "完成", "搭建", "设计", "实现", "优化", "维护", "支持", "协同", "独立完成", "落地", "输出"};
        return Arrays.stream(verbs).anyMatch(value::startsWith);
    }

    private boolean containsResultWord(String value) {
        String[] words = {"提升", "优化", "稳定", "增长", "缩短", "降低", "提高", "保障", "落地", "交付"};
        return Arrays.stream(words).anyMatch(value::contains);
    }

    private String stripBullet(String value) {
        return value.replaceFirst("^[\\-•·●\\s]+", "");
    }

    private String ensureSentence(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            return trimmed;
        }
        trimmed = trimmed.replaceAll("[。；，、\\s]+$", "");
        return trimmed + "。";
    }

    private String buildProfessionalSummary(ResumeForm form, List<String> skillItems) {
        if (form.getSummary() != null && !form.getSummary().isBlank()) {
            return ensureSentence(form.getSummary());
        }

        String role = fallback(form.getTargetRole(), "专业岗位");
        String location = fallback(form.getLocation(), "目标城市");
        String topSkills = skillItems.stream().limit(4).collect(Collectors.joining("、"));

        if (topSkills.isEmpty()) {
            return String.format("具备扎实的%s能力，关注业务理解、执行效率与交付质量，期望在%s持续输出稳定成果。", role, location);
        }

        return String.format("具备%s方向的实践能力，熟悉%s，关注业务落地、沟通协作与结果交付，期望在%s持续创造价值。", role, topSkills, location);
    }

    private List<String> buildHighlightItems(ResumeForm form,
                                             List<String> skillItems,
                                             List<List<String>> experienceItems,
                                             List<List<String>> projectItems) {
        List<String> highlights = new ArrayList<>();

        if (form.getTargetRole() != null && !form.getTargetRole().isBlank()) {
            highlights.add("求职方向明确，聚焦" + form.getTargetRole().trim() + "岗位。");
        }
        if (!skillItems.isEmpty()) {
            highlights.add("具备" + skillItems.stream().limit(5).collect(Collectors.joining("、")) + "等核心能力。");
        }
        if (!experienceItems.isEmpty()) {
            highlights.add("拥有实际项目或岗位经历，覆盖需求理解、开发实现与上线交付。");
        }
        if (!projectItems.isEmpty()) {
            highlights.add("项目表达完整，能够体现技术选型、职责范围与业务价值。");
        }

        return highlights;
    }

    private String buildSkillSummary(List<String> skillItems) {
        if (skillItems.isEmpty()) {
            return "补充核心技能后，这里会自动生成能力摘要。";
        }

        long backendCount = skillItems.stream()
                .map(item -> item.toLowerCase(Locale.ROOT))
                .filter(item -> item.contains("java")
                        || item.contains("spring")
                        || item.contains("mysql")
                        || item.contains("redis")
                        || item.contains("api"))
                .count();

        if (backendCount >= 3) {
            return "后端技术栈较完整，适合突出工程实现、接口设计、数据处理与系统稳定性。";
        }

        return "技能覆盖较集中，建议在简历中优先突出最匹配目标岗位的 3 到 5 项核心能力。";
    }

    private List<String> toLines(String value) {
        if (value == null || value.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(value.split("\\r?\\n"))
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .collect(Collectors.toList());
    }

    private List<List<String>> toParagraphs(String value) {
        if (value == null || value.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(value.split("\\r?\\n\\s*\\r?\\n"))
                .map(block -> Arrays.stream(block.split("\\r?\\n"))
                        .map(String::trim)
                        .filter(line -> !line.isEmpty())
                        .collect(Collectors.toList()))
                .filter(block -> !block.isEmpty())
                .collect(Collectors.toList());
    }

    private String fallback(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}
