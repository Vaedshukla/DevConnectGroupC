package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.common.SkillSummaryResponse;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.DeveloperSummaryResponse;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequest;
import com.devconnect.DevConnect.dto.project.ProjectMemberResponse;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Shared mapping and entity-resolution helper used by the service layer.
 */
@Component
public class DtoMapper {

    private final SkillRepository skillRepository;
    private final DeveloperRepository developerRepository;

    public DtoMapper(SkillRepository skillRepository, DeveloperRepository developerRepository) {
        this.skillRepository = skillRepository;
        this.developerRepository = developerRepository;
    }

    public List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, String> uniqueNames = new LinkedHashMap<>();
        for (String raw : skillNames) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String trimmed = raw.trim();
            uniqueNames.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        List<Skill> resolved = new ArrayList<>();
        for (String name : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name)));
            resolved.add(skill);
        }
        return resolved;
    }

    public List<String> extractSkillNames(List<Skill> skills) {
        if (skills == null) {
            return new ArrayList<>();
        }
        List<String> names = new ArrayList<>();
        for (Skill skill : skills) {
            if (skill != null && skill.getName() != null) {
                names.add(skill.getName());
            }
        }
        return names;
    }

    public void reconcileProjectMembers(Project project, List<ProjectMemberRequest> memberRequests) {
        if (memberRequests == null) {
            project.getMembers().clear();
            return;
        }
        Map<Long, ProjectMemberRole> desiredRoles = new LinkedHashMap<>();
        Set<Long> seenDeveloperIds = new HashSet<>();
        for (ProjectMemberRequest req : memberRequests) {
            if (req == null || req.getDeveloperId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each project member must specify a developerId");
            }
            if (!seenDeveloperIds.add(req.getDeveloperId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Duplicate developerId in project members: " + req.getDeveloperId()
                );
            }
            ProjectMemberRole role = req.getRole() != null ? req.getRole() : ProjectMemberRole.MEMBER;
            desiredRoles.put(req.getDeveloperId(), role);
        }

        // Remove members no longer present and update roles for existing members in-place
        project.getMembers().removeIf(existing -> !desiredRoles.containsKey(existing.getDeveloper().getId()));
        Map<Long, ProjectMember> existingByDevId = new LinkedHashMap<>();
        for (ProjectMember existing : project.getMembers()) {
            existingByDevId.put(existing.getDeveloper().getId(), existing);
        }

        for (Map.Entry<Long, ProjectMemberRole> entry : desiredRoles.entrySet()) {
            Long devId = entry.getKey();
            ProjectMemberRole role = entry.getValue();
            ProjectMember existing = existingByDevId.get(devId);
            if (existing != null) {
                existing.setRole(role);
            } else {
                Developer developer = developerRepository.findById(devId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Member developer not found with id: " + devId
                        ));
                project.getMembers().add(new ProjectMember(developer, project, role));
            }
        }
    }

    public DeveloperResponse toDeveloperResponse(Developer developer) {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(developer.getId());
        response.setName(developer.getName());
        response.setEmail(developer.getEmail());
        response.setPhoneNumber(developer.getPhoneNumber());
        response.setBio(developer.getBio());
        response.setCity(developer.getCity());
        response.setYearsOfExperience(developer.getYearsOfExperience());
        response.setGithubUrl(developer.getGithubInURL());
        response.setLinkedInUrl(developer.getLinkedInURL());
        response.setSkills(toSkillSummaries(developer.getSkills()));

        List<Long> ownedIds = new ArrayList<>();
        if (developer.getOwnedProjects() != null) {
            for (Project owned : developer.getOwnedProjects()) {
                ownedIds.add(owned.getProjectId());
            }
        }
        response.setOwnedProjectIds(ownedIds);

        List<Long> joinedIds = new ArrayList<>();
        if (developer.getJoinedProjects() != null) {
            for (ProjectMember member : developer.getJoinedProjects()) {
                if (member.getProject() != null) {
                    joinedIds.add(member.getProject().getProjectId());
                }
            }
        }
        response.setJoinedProjectIds(joinedIds);

        response.setCreatedAt(developer.getCreatedAt());
        response.setUpdatedAt(developer.getUpdatedAt());
        return response;
    }

    public ProjectResponse toProjectResponse(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setProjectTitle(project.getProjectTitle());
        response.setProjectDescription(project.getProjectDescription());
        response.setGithubUrl(project.getGitHubUrl());
        response.setProjectCreatedAt(project.getProjectCreatedAt());

        Developer owner = project.getProjectOwner();
        if (owner != null) {
            response.setOwner(new DeveloperSummaryResponse(owner.getId(), owner.getName(), owner.getEmail()));
        }

        response.setTechStack(toSkillSummaries(project.getTechStack()));

        List<ProjectMemberResponse> memberResponses = new ArrayList<>();
        if (project.getMembers() != null) {
            for (ProjectMember member : project.getMembers()) {
                Developer dev = member.getDeveloper();
                memberResponses.add(new ProjectMemberResponse(
                        member.getId(),
                        dev != null ? dev.getId() : null,
                        dev != null ? dev.getName() : null,
                        member.getRole(),
                        member.getJoinedAt()
                ));
            }
        }
        response.setMembers(memberResponses);
        return response;
    }

    private List<SkillSummaryResponse> toSkillSummaries(List<Skill> skills) {
        List<SkillSummaryResponse> list = new ArrayList<>();
        if (skills != null) {
            for (Skill skill : skills) {
                list.add(new SkillSummaryResponse(skill.getId(), skill.getName(), skill.getCategory()));
            }
        }
        return list;
    }

    public String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field '" + fieldName + "' is required");
        }
        return value.trim();
    }

    public String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
