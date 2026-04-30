package com.example.resume.controller;

import com.example.resume.model.ResumeForm;
import com.example.resume.model.ResumePreview;
import com.example.resume.service.ResumeEnhancementService;
import com.example.resume.service.ResumeExportService;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class ResumeController {

    private final ResumeEnhancementService enhancementService;
    private final ResumeExportService exportService;

    public ResumeController(ResumeEnhancementService enhancementService, ResumeExportService exportService) {
        this.enhancementService = enhancementService;
        this.exportService = exportService;
    }

    @GetMapping("/")
    public String index(Model model) {
        ResumeForm form = new ResumeForm();
        form.setFullName("张三");
        form.setTargetRole("Java 开发工程师");
        form.setEmail("zhangsan@example.com");
        form.setPhone("13800000000");
        form.setLocation("上海");
        form.setSummary("3 年 Java 后端开发经验，熟悉 Spring Boot、MySQL、Redis 与接口设计，能够独立推进业务系统开发、性能优化和交付落地。");
        form.setSkills("Java\nSpring Boot\nMySQL\nRedis\nGit\nDocker\nRESTful API");
        form.setEducation("2020 - 2024  某某大学  软件工程  本科");
        form.setExperience("2024 - 至今  某科技公司  Java 开发工程师\n负责内部业务系统开发与迭代，完成需求分析、接口设计、编码实现和联调上线。\n优化关键查询与缓存策略，提升接口响应效率和系统稳定性。\n与产品、测试协作推进版本交付，保证需求按期上线。");
        form.setProjects("简历生成网站\n独立完成 Spring Boot 后端、Thymeleaf 模板渲染和页面样式开发。\n支持按个人资料快速生成结构化简历，提升简历整理效率。\n优化页面信息层级与视觉呈现，使简历更适合在线展示与求职投递。");

        populatePage(model, form);
        return "index";
    }

    @PostMapping("/generate")
    public String generate(@Valid @ModelAttribute("resumeForm") ResumeForm form,
                           BindingResult bindingResult,
                           Model model) {
        populatePage(model, form);
        return "index";
    }

    @PostMapping("/polish")
    public String polish(@ModelAttribute("resumeForm") ResumeForm form, Model model) {
        ResumeForm polished = enhancementService.polish(form);
        populatePage(model, polished);
        model.addAttribute("polishMessage", "已根据输入内容自动润色经历和摘要，你可以继续手动调整后再导出。");
        return "index";
    }

    @PostMapping("/export/pdf")
    @ResponseBody
    public ResponseEntity<ByteArrayResource> exportPdf(@ModelAttribute ResumeForm form) {
        ResumePreview preview = enhancementService.buildPreview(form);
        byte[] content = exportService.exportPdf(preview);
        return download(content, safeFileName(form.getFullName(), "pdf"), MediaType.APPLICATION_PDF);
    }

    @PostMapping("/export/word")
    @ResponseBody
    public ResponseEntity<ByteArrayResource> exportWord(@ModelAttribute ResumeForm form) {
        ResumePreview preview = enhancementService.buildPreview(form);
        byte[] content = exportService.exportWord(preview);
        return download(content, safeFileName(form.getFullName(), "docx"),
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
    }

    private ResponseEntity<ByteArrayResource> download(byte[] content, String fileName, MediaType mediaType) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentLength(content.length)
                .contentType(mediaType)
                .body(new ByteArrayResource(content));
    }

    private void populatePage(Model model, ResumeForm form) {
        ResumePreview preview = enhancementService.buildPreview(form);
        model.addAttribute("resumeForm", form);
        model.addAttribute("showPreview", true);
        model.addAttribute("skillItems", preview.skillItems());
        model.addAttribute("educationItems", preview.educationItems());
        model.addAttribute("experienceItems", preview.experienceItems());
        model.addAttribute("projectItems", preview.projectItems());
        model.addAttribute("professionalSummary", preview.professionalSummary());
        model.addAttribute("highlightItems", preview.highlightItems());
        model.addAttribute("skillSummary", preview.skillSummary());
    }

    private String safeFileName(String fullName, String extension) {
        String normalized = (fullName == null || fullName.isBlank()) ? "resume" : fullName.trim().replaceAll("\\s+", "_");
        normalized = normalized.replaceAll("[^A-Za-z0-9_-]", "");
        if (normalized.isBlank()) {
            normalized = "resume";
        }
        return normalized + "_resume." + extension;
    }
}
