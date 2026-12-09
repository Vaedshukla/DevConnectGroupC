package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

/**
 * Full-replacement (PUT) request contract for updating an existing Project.
 * Required fields (projectTitle, projectDescription, ownerId) must be provided.
 * Optional fields (githubUrl, techStack, members) replace existing values,
 * clearing them when omitted or null.
 */
public class UpdateProjectRequest {

    private String projectTitle;
    private String projectDescription;

    @JsonAlias("gitHubUrl")
    private String githubUrl;

    private Long ownerId;

    @JsonAlias("skills")
    private List<String> techStack;

    private List<ProjectMemberRequest> members;

    public UpdateProjectRequest() {}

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

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public List<ProjectMemberRequest> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequest> members) {
        this.members = members;
    }
}
