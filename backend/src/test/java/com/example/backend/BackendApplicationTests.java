package com.example.backend;

import java.util.UUID;

import com.example.backend.common.GlobalExceptionHandler;
import com.example.backend.customer.CustomerController;
import com.example.backend.customer.CustomerRepository;
import com.example.backend.customer.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BackendApplicationTests {

    private static final String CUSTOMERS_PATH = "/api/customers";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void registersListsAndRejectsDuplicateCustomer() throws Exception {
        String email = "customer-test-" + UUID.randomUUID() + "@example.com";
        String request = """
                {
                  "name": "山田太郎",
                  "email": "%s",
                  "phone": "090-0000-0000"
                }
                """.formatted(email);

        try {
            mvc.perform(post(CUSTOMERS_PATH).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$", aMapWithSize(5)))
                    .andExpect(jsonPath("$.id").isNumber())
                    .andExpect(jsonPath("$.name").value("山田太郎"))
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.phone").value("090-0000-0000"))
                    .andExpect(jsonPath("$.createdAt").isString());

            mvc.perform(get(CUSTOMERS_PATH))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[?(@.email == '%s')].name", email).value(hasItem("山田太郎")));

            mvc.perform(post(CUSTOMERS_PATH).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.message").value("このメールアドレスはすでに登録されています"))
                    .andExpect(jsonPath("$.errors").isEmpty());
        }
        finally {
            jdbcTemplate.update("DELETE FROM customers WHERE email = ?", email);
        }
    }

    @Test
    void updatesCustomerDetails() throws Exception {
        String originalEmail = "customer-test-" + UUID.randomUUID() + "@example.com";
        String updatedEmail = "customer-test-" + UUID.randomUUID() + "@example.com";
        try {
            long id = insertCustomer(originalEmail);
            mvc.perform(put(CUSTOMERS_PATH + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"山田次郎","email":"%s","phone":"090-1111-1111"}
                                    """.formatted(updatedEmail)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", aMapWithSize(5)))
                    .andExpect(jsonPath("$.id").value(id))
                    .andExpect(jsonPath("$.name").value("山田次郎"))
                    .andExpect(jsonPath("$.email").value(updatedEmail))
                    .andExpect(jsonPath("$.phone").value("090-1111-1111"))
                    .andExpect(jsonPath("$.createdAt").value("2026-01-01T12:34:56"));

            assertThat(jdbcTemplate.queryForMap("SELECT name, email, phone FROM customers WHERE id = ?", id))
                    .containsEntry("name", "山田次郎")
                    .containsEntry("email", updatedEmail)
                    .containsEntry("phone", "090-1111-1111");

            mvc.perform(put(CUSTOMERS_PATH + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"山田次郎","email":"%s"}
                                    """.formatted(updatedEmail)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.phone").value(nullValue()));

            assertThat(jdbcTemplate.queryForObject("SELECT phone FROM customers WHERE id = ?", String.class, id))
                    .isNull();
        }
        finally {
            jdbcTemplate.update("DELETE FROM customers WHERE email IN (?, ?)", originalEmail, updatedEmail);
        }
    }

    @Test
    void returnsNotFoundWhenUpdatingMissingCustomer() throws Exception {
        String path = CUSTOMERS_PATH + "/" + Long.MAX_VALUE;
        mvc.perform(put(path).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"山田次郎","email":"jiro@example.com"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void returnsBadRequestForInvalidCustomerUpdate() throws Exception {
        mvc.perform(put(CUSTOMERS_PATH + "/1").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"invalid-email"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "email")));

        mvc.perform(put(CUSTOMERS_PATH + "/invalid-id").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"山田次郎","email":"jiro@example.com"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("id"));
    }

    @Test
    void rollsBackCustomerUpdateWhenEmailAlreadyBelongsToAnotherCustomer() throws Exception {
        String originalEmail = "customer-test-" + UUID.randomUUID() + "@example.com";
        String conflictingEmail = "customer-test-" + UUID.randomUUID() + "@example.com";
        try {
            long id = insertCustomer(originalEmail);
            insertCustomer(conflictingEmail);

            mvc.perform(put(CUSTOMERS_PATH + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"山田次郎","email":"%s","phone":"090-1111-1111"}
                                    """.formatted(conflictingEmail)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("このメールアドレスはすでに登録されています"));

            assertThat(jdbcTemplate.queryForMap("SELECT name, email, phone FROM customers WHERE id = ?", id))
                    .containsEntry("name", "山田太郎")
                    .containsEntry("email", originalEmail)
                    .containsEntry("phone", "090-0000-0000");
        }
        finally {
            jdbcTemplate.update("DELETE FROM customers WHERE email IN (?, ?)", originalEmail, conflictingEmail);
        }
    }

    @Test
    void deletesCustomerAndReturnsNotFoundOnRepeat() throws Exception {
        String email = "customer-test-" + UUID.randomUUID() + "@example.com";
        try {
            long id = insertCustomer(email);
            String path = CUSTOMERS_PATH + "/" + id;

            mvc.perform(delete(path))
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM customers WHERE id = ?", Long.class, id))
                    .isZero();

            mvc.perform(delete(path))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.path").value(path))
                    .andExpect(jsonPath("$.errors").isEmpty());
        }
        finally {
            jdbcTemplate.update("DELETE FROM customers WHERE email = ?", email);
        }
    }

    @Test
    void searchesCustomerNamesByLiteralSubstringIgnoringCase() throws Exception {
        String marker = "customer-test-" + UUID.randomUUID();
        String firstEmail = marker + "-first@example.com";
        String secondEmail = marker + "-second@example.com";
        String otherEmail = marker + "-other@example.com";
        String path = CUSTOMERS_PATH + "/search";
        try {
            insertCustomer("東京 " + marker + " 山田Alpha%_一", firstEmail);
            insertCustomer("大阪 " + marker + " 山田ALPHAab二", secondEmail);
            insertCustomer("福岡 " + marker + " 佐藤Alpha%_三", otherEmail);

            mvc.perform(get(path).param("name", marker + " 山田alpha"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].email").value(contains(firstEmail, secondEmail)));

            mvc.perform(get(path).param("name", marker + " 山田alpha%_"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].email").value(contains(firstEmail)));

            mvc.perform(get(path).param("name", marker + " 該当なし"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }
        finally {
            jdbcTemplate.update("DELETE FROM customers WHERE email IN (?, ?, ?)", firstEmail, secondEmail, otherEmail);
        }
    }

    @Test
    void requiresNonBlankNameForCustomerSearch() throws Exception {
        String path = CUSTOMERS_PATH + "/search";
        mvc.perform(get(path))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mvc.perform(get(path).param("name", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private long insertCustomer(String email) {
        return insertCustomer("山田太郎", email);
    }

    private long insertCustomer(String name, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO customers (name, email, phone, created_at)
                VALUES (?, ?, ?, TIMESTAMP '2026-01-01 12:34:56')
                RETURNING id
                """, Long.class, name, email, "090-0000-0000");
    }

    @Test
    void returnsFieldErrorsForInvalidInput() throws Exception {
        mvc.perform(post(CUSTOMERS_PATH).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"invalid-email","phone":"090-0000-0000"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("入力内容が正しくありません"))
                .andExpect(jsonPath("$.path").value(CUSTOMERS_PATH))
                .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "email")))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message").value(hasItem("名前は必須です")))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].message")
                        .value(hasItem("正しいメールアドレスを入力してください")));
    }

    @Test
    void returnsBadRequestForMalformedJson() throws Exception {
        mvc.perform(post(CUSTOMERS_PATH).contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("JSONの形式が正しくありません"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void preservesSpringHttpErrors() throws Exception {
        mvc.perform(get("/api/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/missing"))
                .andExpect(jsonPath("$.errors").isEmpty());

        mvc.perform(put(CUSTOMERS_PATH))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.errors").isEmpty());

        mvc.perform(post(CUSTOMERS_PATH).contentType(MediaType.TEXT_PLAIN).content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.errors").isEmpty());

        mvc.perform(get(CUSTOMERS_PATH).accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(406))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void omitsInternalDetailsFromUnexpectedErrors() throws Exception {
        CustomerRepository failingRepository = mock(CustomerRepository.class);
        when(failingRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("internal SQL details"));
        CustomerService service = new CustomerService(failingRepository);
        MockMvc failingMvc = MockMvcBuilders.standaloneSetup(new CustomerController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        failingMvc.perform(post(CUSTOMERS_PATH).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"山田太郎","email":"yamada@example.com"}
                                """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("サーバー内部でエラーが発生しました"))
                .andExpect(jsonPath("$.errors").isEmpty())
                .andExpect(content().string(not(containsString("internal SQL details"))));
    }
}
