package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final DtoMapper dtoMapper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            DtoMapper dtoMapper
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.dtoMapper = dtoMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(dtoMapper::toProjectResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponse> getProjectById(Long projectId) {
        return projectRepository.findById(projectId)
                .map(dtoMapper::toProjectResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'skill' is required");
        }
        return projectRepository.findBySkill(skill.trim()).stream()
                .map(dtoMapper::toProjectResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Developer not found with id: " + developerId
            );
        }
        return projectRepository.findByDeveloperId(developerId).stream()
                .map(dtoMapper::toProjectResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        String title = dtoMapper.requireNonBlank(request.getProjectTitle(), "projectTitle");
        String description = dtoMapper.requireNonBlank(request.getProjectDescription(), "projectDescription");
        if (request.getOwnerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'ownerId' is required");
        }

        Developer owner = developerRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Owner developer not found with id: " + request.getOwnerId()
                ));

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId(title, owner.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has a project with title: " + title
            );
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setProjectDescription(description);
        project.setGitHubUrl(dtoMapper.normalizeOptionalText(request.getGithubUrl()));
        project.setProjectOwner(owner);

        List<Skill> techStack = dtoMapper.resolveSkills(request.getTechStack());
        project.setTechStack(techStack);
        project.setSkills(dtoMapper.extractSkillNames(techStack));

        if (request.getMembers() != null) {
            dtoMapper.reconcileProjectMembers(project, request.getMembers());
        }

        Project saved = projectRepository.save(project);
        return dtoMapper.toProjectResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, UpdateProjectRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found with id: " + projectId
                ));

        String title = dtoMapper.requireNonBlank(request.getProjectTitle(), "projectTitle");
        String description = dtoMapper.requireNonBlank(request.getProjectDescription(), "projectDescription");
        if (request.getOwnerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Field 'ownerId' is required");
        }

        Developer owner = developerRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Owner developer not found with id: " + request.getOwnerId()
                ));

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                title, owner.getId(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project with title: " + title
            );
        }

        existing.setProjectTitle(title);
        existing.setProjectDescription(description);
        existing.setGitHubUrl(dtoMapper.normalizeOptionalText(request.getGithubUrl()));
        existing.setProjectOwner(owner);

        List<Skill> techStack = dtoMapper.resolveSkills(request.getTechStack());
        existing.setTechStack(techStack);
        existing.setSkills(dtoMapper.extractSkillNames(techStack));

        dtoMapper.reconcileProjectMembers(existing, request.getMembers());

        Project saved = projectRepository.save(existing);
        return dtoMapper.toProjectResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, PatchProjectRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found with id: " + projectId
                ));

        String nextTitle = existing.getProjectTitle();
        if (request.getProjectTitle() != null) {
            nextTitle = dtoMapper.requireNonBlank(request.getProjectTitle(), "projectTitle");
        }

        Developer nextOwner = existing.getProjectOwner();
        if (request.getOwnerId() != null) {
            nextOwner = developerRepository.findById(request.getOwnerId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Owner developer not found with id: " + request.getOwnerId()
                    ));
        }

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                nextTitle, nextOwner.getId(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project with title: " + nextTitle
            );
        }

        existing.setProjectTitle(nextTitle);
        existing.setProjectOwner(nextOwner);

        if (request.getProjectDescription() != null) {
            existing.setProjectDescription(dtoMapper.requireNonBlank(request.getProjectDescription(), "projectDescription"));
        }
        if (request.getGithubUrl() != null) {
            existing.setGitHubUrl(dtoMapper.normalizeOptionalText(request.getGithubUrl()));
        }
        if (request.getTechStack() != null) {
            List<Skill> techStack = dtoMapper.resolveSkills(request.getTechStack());
            existing.setTechStack(techStack);
            existing.setSkills(dtoMapper.extractSkillNames(techStack));
        }
        if (request.getMembers() != null) {
            dtoMapper.reconcileProjectMembers(existing, request.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return dtoMapper.toProjectResponse(saved);
    }
}
