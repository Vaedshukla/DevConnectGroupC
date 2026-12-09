package com.devconnect.DevConnect;

import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class DevConnectApplicationTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        projectRepository.deleteAll();
        developerRepository.deleteAll();
        skillRepository.deleteAll();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void developerModuleEndToEndFlow() throws Exception {
        String createPayload = """
                {
                  "name": "Aarav Mehta",
                  "email": "aarav@example.com",
                  "phoneNumber": "+91-9000000001",
                  "bio": "Backend developer",
                  "city": "Bengaluru",
                  "yearsOfExperience": 2.5,
                  "githubUrl": "https://github.com/aarav",
                  "linkedInUrl": "https://linkedin.com/in/aarav",
                  "skills": ["Java", "Spring Boot"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Aarav Mehta"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.ownedProjects").doesNotExist())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long devId = createdJson.get("id").asLong();

        // Duplicate email -> 409 Conflict
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Other Dev",
                                  "email": "aarav@example.com",
                                  "phoneNumber": "+91-9000000009",
                                  "bio": "Duplicate email"
                                }
                                """))
                .andExpect(status().isConflict());

        // Get by ID and unknown ID
        mockMvc.perform(get("/api/v1/developers/{id}", devId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("aarav@example.com"));

        mockMvc.perform(get("/api/v1/developers/999999"))
                .andExpect(status().isNotFound());

        // List all
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Skill search matching & non-matching
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "spring boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Full update (PUT)
        mockMvc.perform(put("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Aarav M.",
                                  "email": "aarav.updated@example.com",
                                  "phoneNumber": "+91-9000000001",
                                  "bio": "Senior backend engineer",
                                  "city": "Pune",
                                  "yearsOfExperience": 4.0,
                                  "skills": ["Java", "PostgreSQL"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(devId))
                .andExpect(jsonPath("$.name").value("Aarav M."))
                .andExpect(jsonPath("$.city").value("Pune"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.skills", hasSize(2)));

        // Partial update (PATCH) keeps untouched fields intact
        mockMvc.perform(patch("/api/v1/developers/{id}", devId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "city": "Mumbai"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aarav M."))
                .andExpect(jsonPath("$.email").value("aarav.updated@example.com"))
                .andExpect(jsonPath("$.bio").value("Senior backend engineer"))
                .andExpect(jsonPath("$.city").value("Mumbai"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4.0))
                .andExpect(jsonPath("$.skills", hasSize(2)));
    }

    @Test
    void projectModuleEndToEndFlow() throws Exception {
        long ownerId = createDeveloper("Owner Dev", "owner@example.com", "+91-9100000001", "[\"Java\"]");
        long memberId = createDeveloper("Member Dev", "member@example.com", "+91-9100000002", "[\"React\"]");

        // Unknown owner -> 404
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "Missing Owner Project",
                                  "projectDescription": "Should fail",
                                  "ownerId": 999999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Create project
        String projectPayload = String.format("""
                {
                  "projectTitle": "DevConnect API",
                  "projectDescription": "Lab 01 API",
                  "githubUrl": "https://github.com/owner/devconnect",
                  "ownerId": %d,
                  "techStack": ["Java", "Spring Boot", "PostgreSQL"],
                  "members": [
                    { "developerId": %d, "role": "MEMBER" }
                  ]
                }
                """, ownerId, memberId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").isNumber())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.techStack", hasSize(3)))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(memberId))
                .andReturn();

        long projectId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("projectId").asLong();

        // Duplicate project title for same owner -> 409 Conflict
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectPayload))
                .andExpect(status().isConflict());

        // Get by ID & unknown ID
        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API"));

        mockMvc.perform(get("/api/v1/projects/999999"))
                .andExpect(status().isNotFound());

        // Skill search matching & non-matching
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Elixir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Projects by developer ID (both owner and member) & unknown developer
        mockMvc.perform(get("/api/v1/projects/developer/{id}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/developer/{id}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/developer/999999"))
                .andExpect(status().isNotFound());

        // Full update (PUT) including updating existing member's role in-place
        String putPayload = String.format("""
                {
                  "projectTitle": "DevConnect API v2",
                  "projectDescription": "Updated description",
                  "ownerId": %d,
                  "techStack": ["Java", "Docker"],
                  "members": [
                    { "developerId": %d, "role": "ADMIN" }
                  ]
                }
                """, ownerId, memberId);

        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API v2"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.techStack", hasSize(2)))
                .andExpect(jsonPath("$.members[0].role").value("ADMIN"));

        // Partial update (PATCH) keeps untouched fields intact
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectDescription": "Patched description"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API v2"))
                .andExpect(jsonPath("$.projectDescription").value("Patched description"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.techStack", hasSize(2)))
                .andExpect(jsonPath("$.members", hasSize(1)));
    }

    private long createDeveloper(String name, String email, String phone, String skillsJson) throws Exception {
        String payload = String.format("""
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Test developer",
                  "skills": %s
                }
                """, name, email, phone, skillsJson);

        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
