package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.common.SkillSummaryResponse;
import com.devconnect.DevConnect.dto.developer.DeveloperSummaryResponse;

import java.time.LocalDateTime;
import java.util.List;

public class ProjectResponse {

    private Long projectId;
    private String projectTitle;
    private String projectDescription;
    private String githubUrl;
    private LocalDateTime projectCreatedAt;
    private DeveloperSummaryResponse owner;
    private List<SkillSummaryResponse> techStack;
    private List<ProjectMemberResponse> members;

    public ProjectResponse() {}

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public LocalDateTime getProjectCreatedAt() {
        return projectCreatedAt;
    }

    public void setProjectCreatedAt(LocalDateTime projectCreatedAt) {
        this.projectCreatedAt = projectCreatedAt;
    }

    public DeveloperSummaryResponse getOwner() {
        return owner;
    }

    public void setOwner(DeveloperSummaryResponse owner) {
        this.owner = owner;
    }

    public List<SkillSummaryResponse> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<SkillSummaryResponse> techStack) {
        this.techStack = techStack;
    }

    public List<ProjectMemberResponse> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberResponse> members) {
        this.members = members;
    }
}
