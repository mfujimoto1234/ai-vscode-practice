package com.example.backend;

import java.util.UUID;

import com.example.backend.common.GlobalExceptionHandler;
import com.example.backend.customer.CustomerController;
import com.example.backend.customer.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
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
        MockMvc failingMvc = MockMvcBuilders.standaloneSetup(new CustomerController(failingRepository))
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
