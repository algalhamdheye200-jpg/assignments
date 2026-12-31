package com.training.student;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.training.student.model.Student;
import com.training.student.repository.StudentRepository;

@SpringBootTest
@AutoConfigureMockMvc
class StudentIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private StudentRepository repository;

    @Autowired
    private ObjectMapper mapper;

    @BeforeEach
    void cleanStorage() {
        repository.deleteAll();
    }

    // ---------- helpers ----------

    private String json(String name, Integer age, String email) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"name\":").append(name == null ? "null" : "\"" + name + "\"").append(',');
        sb.append("\"age\":").append(age == null ? "null" : age).append(',');
        sb.append("\"email\":").append(email == null ? "null" : "\"" + email + "\"");
        return sb.append('}').toString();
    }

    private ResultActions postStudent(String body) throws Exception {
        return mvc.perform(post("/students").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long createValidStudent(String email) throws Exception {
        String response = postStudent(json("Alice Smith", 25, email))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = mapper.readTree(response);
        return node.get("id").asLong();
    }

    /** Snapshot of storage as (id|name|age|email) strings so we can compare before/after. */
    private List<String> snapshot() {
        return repository.findAll().stream()
                .map(s -> s.getId() + "|" + s.getName() + "|" + s.getAge() + "|" + s.getEmail())
                .toList();
    }

    private void assertRejectedAndUnchanged(String body, int expectedStatus) throws Exception {
        createValidStudent("existing@example.com");
        List<String> before = snapshot();
        postStudent(body).andExpect(status().is(expectedStatus));
        assertThat(snapshot()).isEqualTo(before);
    }

    private String nameOfLength(int length) {
        return "a".repeat(length);
    }

    // ---------- RULE-001: name mandatory, 3-30 characters ----------

    @Test
    @DisplayName("RULE-001: Accept name with exactly 3 characters (minimum)")
    void acceptsMinimumNameLength() throws Exception {
        postStudent(json(nameOfLength(3), 25, "min@example.com"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(nameOfLength(3)));
    }

    @Test
    @DisplayName("RULE-001: Accept name with exactly 30 characters (maximum)")
    void acceptsMaximumNameLength() throws Exception {
        postStudent(json(nameOfLength(30), 25, "max@example.com")).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("RULE-001: Reject name with 2 characters (below minimum) and keep storage unchanged")
    void rejectsShortName() throws Exception {
        assertRejectedAndUnchanged(json(nameOfLength(2), 25, "new@example.com"), 400);
    }

    @Test
    @DisplayName("RULE-001: Reject name with 31 characters (above maximum) and keep storage unchanged")
    void rejectsLongName() throws Exception {
        assertRejectedAndUnchanged(json(nameOfLength(31), 25, "new@example.com"), 400);
    }

    @Test
    @DisplayName("RULE-001: Reject missing name and keep storage unchanged")
    void rejectsMissingName() throws Exception {
        assertRejectedAndUnchanged(json(null, 25, "new@example.com"), 400);
    }

    @Test
    @DisplayName("RULE-001: Reject empty name and keep storage unchanged")
    void rejectsEmptyName() throws Exception {
        assertRejectedAndUnchanged(json("", 25, "new@example.com"), 400);
    }

    // ---------- RULE-002: age 18-60 inclusive ----------

    @Test
    @DisplayName("RULE-002: Accept age 18 (minimum)")
    void acceptsMinimumAge() throws Exception {
        postStudent(json("Bob Jones", 18, "age18@example.com"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.age").value(18));
    }

    @Test
    @DisplayName("RULE-002: Accept age 60 (maximum)")
    void acceptsMaximumAge() throws Exception {
        postStudent(json("Bob Jones", 60, "age60@example.com")).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("RULE-002: Reject age 17 (below minimum) and keep storage unchanged")
    void rejectsAgeBelowMinimum() throws Exception {
        assertRejectedAndUnchanged(json("Bob Jones", 17, "new@example.com"), 400);
    }

    @Test
    @DisplayName("RULE-002: Reject age 61 (above maximum) and keep storage unchanged")
    void rejectsAgeAboveMaximum() throws Exception {
        assertRejectedAndUnchanged(json("Bob Jones", 61, "new@example.com"), 400);
    }

    @Test
    @DisplayName("RULE-002: Reject missing age and keep storage unchanged")
    void rejectsMissingAge() throws Exception {
        assertRejectedAndUnchanged(json("Bob Jones", null, "new@example.com"), 400);
    }

    // ---------- RULE-003: email mandatory and valid ----------

    @Test
    @DisplayName("RULE-003: Accept a valid email address")
    void acceptsValidEmail() throws Exception {
        postStudent(json("Carol White", 30, "carol.white@school.edu"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("carol.white@school.edu"));
    }

    @Test
    @DisplayName("RULE-003: Reject missing email and keep storage unchanged")
    void rejectsMissingEmail() throws Exception {
        assertRejectedAndUnchanged(json("Carol White", 30, null), 400);
    }

    @Test
    @DisplayName("RULE-003: Reject empty email and keep storage unchanged")
    void rejectsEmptyEmail() throws Exception {
        assertRejectedAndUnchanged(json("Carol White", 30, ""), 400);
    }

    @Test
    @DisplayName("RULE-003: Reject email without @ and keep storage unchanged")
    void rejectsEmailWithoutAt() throws Exception {
        assertRejectedAndUnchanged(json("Carol White", 30, "carol.example.com"), 400);
    }

    @Test
    @DisplayName("RULE-003: Reject email without a domain and keep storage unchanged")
    void rejectsEmailWithoutDomain() throws Exception {
        assertRejectedAndUnchanged(json("Carol White", 30, "carol@"), 400);
    }

    // ---------- RULE-004: no duplicate emails, case-insensitive ----------

    @Test
    @DisplayName("RULE-004: Reject duplicate email with 409 and keep storage unchanged")
    void rejectsDuplicateEmail() throws Exception {
        assertRejectedAndUnchanged(json("Dan Brown", 40, "existing@example.com"), 409);
    }

    @Test
    @DisplayName("RULE-004: Reject duplicate email that differs only in letter case with 409")
    void rejectsDuplicateEmailIgnoringCase() throws Exception {
        assertRejectedAndUnchanged(json("Dan Brown", 40, "EXISTING@Example.COM"), 409);
    }

    // ---------- RULE-005: id generated and unique ----------

    @Test
    @DisplayName("RULE-005: Generate a unique id for every new student")
    void generatesUniqueIds() throws Exception {
        long first = createValidStudent("one@example.com");
        long second = createValidStudent("two@example.com");
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    @DisplayName("RULE-005: Ignore an id supplied by the client and generate one")
    void ignoresClientSuppliedId() throws Exception {
        long existing = createValidStudent("one@example.com");
        String body = "{\"id\":" + existing + ",\"name\":\"Eve Adams\",\"age\":22,\"email\":\"eve@example.com\"}";
        String response = postStudent(body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertThat(mapper.readTree(response).get("id").asLong()).isNotEqualTo(existing);
        assertThat(repository.findAll()).hasSize(2);
    }

    // ---------- RULE-006: 404 for missing ids ----------

    @Test
    @DisplayName("RULE-006: GET existing student returns 200 with the student")
    void getExistingStudent() throws Exception {
        long id = createValidStudent("get@example.com");
        mvc.perform(get("/students/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("get@example.com"));
    }

    @Test
    @DisplayName("RULE-006: GET all students returns 200 with every student")
    void getAllStudents() throws Exception {
        createValidStudent("a@example.com");
        createValidStudent("b@example.com");
        mvc.perform(get("/students")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("RULE-006: GET non-existing student returns 404")
    void getMissingStudent() throws Exception {
        mvc.perform(get("/students/9999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("RULE-006: DELETE existing student returns 204 and removes it")
    void deleteExistingStudent() throws Exception {
        long id = createValidStudent("delete@example.com");
        mvc.perform(delete("/students/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/students/" + id)).andExpect(status().isNotFound());
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("RULE-006: DELETE non-existing student returns 404")
    void deleteMissingStudent() throws Exception {
        mvc.perform(delete("/students/9999")).andExpect(status().isNotFound());
    }

    // ---------- RULE-007: rejected requests change nothing ----------

    @Test
    @DisplayName("RULE-007: DELETE of a non-existing id leaves existing students unchanged")
    void rejectedDeleteKeepsStorage() throws Exception {
        createValidStudent("keep@example.com");
        List<String> before = snapshot();
        mvc.perform(delete("/students/9999")).andExpect(status().isNotFound());
        assertThat(snapshot()).isEqualTo(before);
    }

    @Test
    @DisplayName("RULE-007: Malformed JSON is rejected with 400 and storage is unchanged")
    void malformedJsonKeepsStorage() throws Exception {
        assertRejectedAndUnchanged("{not valid json", 400);
    }

    @Test
    @DisplayName("RULE-007: A rejected duplicate does not alter the original student's data")
    void duplicateDoesNotAlterOriginal() throws Exception {
        long id = createValidStudent("original@example.com");
        postStudent(json("Someone Else", 50, "ORIGINAL@example.com")).andExpect(status().isConflict());
        Student stored = repository.findById(id).orElseThrow();
        assertThat(stored.getName()).isEqualTo("Alice Smith");
        assertThat(stored.getAge()).isEqualTo(25);
        assertThat(stored.getEmail()).isEqualTo("original@example.com");
    }
}
