package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

/**
 * Partial-update (PATCH) request contract for Project.
 * Omitted or explicitly null fields leave existing stored values unchanged.
 * Non-null fields update only those properties (passing "" on githubUrl clears it;
 * passing a non-null techStack or members list replaces that collection).
 */
public class PatchProjectRequest {

    private String projectTitle;
    private String projectDescription;

    @JsonAlias("gitHubUrl")
    private String githubUrl;

    private Long ownerId;

    @JsonAlias("skills")
    private List<String> techStack;

    private List<ProjectMemberRequest> members;

    public PatchProjectRequest() {}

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
