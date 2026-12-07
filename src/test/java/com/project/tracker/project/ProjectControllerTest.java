package com.project.tracker.project;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProjectController.class)
public class ProjectControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectRepository projectRepository;

    @MockitoBean
    private ProjectMapper projectMapper;

    private Project project;
    private ProjectResponseRecord record;

    @BeforeEach
    void setUp() {
        project = new Project();
        project.setName("ttest");
        project.setDescription("testpopis");
        Instant now = Instant.now();
        ReflectionTestUtils.setField(project, "id", 100L);
        ReflectionTestUtils.setField(project, "createdAt", now);

        record = new ProjectResponseRecord(project.getId(), project.getName(), project.getDescription(), project.getCreatedAt());
    }

    @Test
    void getAllProjects_returnsProjectsFromMapper() throws Exception {
        List<Project> list = new ArrayList<>();
        list.add(project);
        List<ProjectResponseRecord> listResponse = new ArrayList<>();
        listResponse.add(record);
        when(projectRepository.findAll()).thenReturn(list);
        when(projectMapper.toList(list)).thenReturn(listResponse);

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$[0].id").value(100))
                .andExpect(jsonPath("$[0].createdAt").value(project.getCreatedAt().toString()));
    }

    @Test
    public void createProject_validRequest_returns201() throws Exception {
        ProjectRequestRecord requestRecord = new ProjectRequestRecord("ttest", "testpopis");
        when(projectMapper.toProject(requestRecord)).thenReturn(project);
        when(projectRepository.save(any())).thenReturn(project);
        when(projectMapper.toRecord(any())).thenReturn(record);

        RequestBuilder request = MockMvcRequestBuilders
                .post("/api/projects")
                .accept(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"ttest\",\"description\":\"testpopis\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/projects/100"))
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("ttest"))
                .andExpect(jsonPath("$.createdAt").value(project.getCreatedAt().toString()));
    }

    @Test
    public void getProjectById_existingId_returns200() throws Exception {
        when(projectRepository.findById(100L)).thenReturn(Optional.of(project));
        when(projectMapper.toRecord(project)).thenReturn(record);
        mockMvc.perform(get("/api/projects/{id}", 100))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value("ttest"))
                .andExpect(jsonPath("$.createdAt").value(project.getCreatedAt().toString()));
    }

    @Test
    public void getProjectById_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/projects/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType("application/problem+json"))
                .andExpect(jsonPath("$.detail").value("project id 999 not found"));
    }

    @Test
    public void getProjectById_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/projects/{id}", "aaa"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType("application/problem+json"));
    }

    @Test
    public void createProject_emptyName_returns400() throws Exception {
        RequestBuilder request = MockMvcRequestBuilders
                .post("/api/projects")
                .accept(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"description\":\"testpopis\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(jsonPath("$.errors[0].message").value("must not be blank"))
                .andExpect(jsonPath("$.errors", hasSize(1)));
    }

    @Test
    public void projectName_invalidLength_returns400() throws Exception {
        String name = "a".repeat(101);
        ProjectRequestRecord requestRecord = new ProjectRequestRecord(name, "");

        Project project = new Project();
        project.setName(name);

        when(projectMapper.toProject(requestRecord)).thenReturn(project);
        RequestBuilder request = MockMvcRequestBuilders
                .post("/api/projects")
                .accept(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"description\":\"\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"))
                .andExpect(content().contentType("application/problem+json"));
    }

    @Test
    public void projectName_validLength_returns201() throws Exception {
        String name = "a".repeat(100);
        ProjectRequestRecord requestRecord = new ProjectRequestRecord(name, "");

        Project project = new Project();
        project.setName(name);
        ReflectionTestUtils.setField(project, "id", 100L);
        record = new ProjectResponseRecord(project.getId(), project.getName(), project.getDescription(), project.getCreatedAt());

        when(projectMapper.toProject(requestRecord)).thenReturn(project);
        when(projectRepository.save(any())).thenReturn(project);

        when(projectMapper.toRecord(any())).thenReturn(record);

        RequestBuilder request = MockMvcRequestBuilders
                .post("/api/projects")
                .accept(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"description\":\"\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andExpect(content().contentType("application/json"))
                .andExpect(header().string("Location", "http://localhost/api/projects/100"))
                .andExpect(jsonPath("$.id").value(project.getId()))
                .andExpect(jsonPath("$.name").value(name));
    }

    @Test
    public void projectName_noDescription_returns201() throws Exception {
        String name = "valid";
        project = new Project();
        project.setName(name);
        project.setDescription("");
        ReflectionTestUtils.setField(project, "id", 100L);
        ProjectRequestRecord requestRecord = new ProjectRequestRecord(name, "");
        ProjectResponseRecord responseRecord = new ProjectResponseRecord(100L, name, "", null);
        when(projectMapper.toProject(requestRecord)).thenReturn(project);
        when(projectRepository.save(any())).thenReturn(project);
        when(projectMapper.toRecord(any())).thenReturn(responseRecord);

        RequestBuilder request = MockMvcRequestBuilders
                .post("/api/projects")
                .accept(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"description\":\"\"}")
                .contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andExpect(content().contentType("application/json"))
                .andExpect(header().string("Location", "http://localhost/api/projects/100"))
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.description").value(""));


    }

}