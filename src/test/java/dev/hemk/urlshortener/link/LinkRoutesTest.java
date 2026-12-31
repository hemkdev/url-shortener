package dev.hemk.urlshortener.link;

import java.net.URI;
import java.time.Instant;

import com.jayway.jsonpath.JsonPath;
import dev.hemk.urlshortener.PostgresTestConfiguration;
import dev.hemk.urlshortener.RedisTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The whole application answers simulated requests: routes, service, error handling and database.
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestConfiguration.class, RedisTestConfiguration.class})
class LinkRoutesTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private LinkRepository repository;

    @Autowired
    private RedisConnectionFactory redis;

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
        try (RedisConnection connection = redis.getConnection()) {
            connection.serverCommands().flushDb();
        }
    }

    @Test
    void secondVisitIsAnsweredByTheCache() throws Exception {
        repository.save(new Link("aaaaaaa", "https://example.com", Instant.now().plusSeconds(60)));
        mvc.perform(get("/aaaaaaa")).andExpect(status().isFound());

        // With the row gone, only the cache can know this link.
        repository.deleteAll();

        mvc.perform(get("/aaaaaaa"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("https://example.com"));
    }

    @Test
    void createdShortUrlRedirectsToTheOriginalUrl() throws Exception {
        MockHttpServletResponse created = mvc.perform(post("/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").isString())
                .andExpect(jsonPath("$.shortUrl").isString())
                .andReturn().getResponse();
        String shortUrl = JsonPath.read(created.getContentAsString(), "$.shortUrl");
        String code = JsonPath.read(created.getContentAsString(), "$.code");

        assertEquals("http://localhost/" + code, shortUrl);
        assertEquals(shortUrl, created.getHeader("Location"));

        mvc.perform(get(URI.create(shortUrl).getPath()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("https://example.com"));
    }

    @Test
    void redirectCountsTheClick() throws Exception {
        repository.save(new Link("aaaaaaa", "https://example.com", Instant.now().plusSeconds(60)));

        mvc.perform(get("/aaaaaaa"))
                .andExpect(status().isFound());

        assertEquals(1, repository.findByCode("aaaaaaa").orElseThrow().getClicks());
    }

    @Test
    void visitAnsweredByTheCacheStillCountsTheClick() throws Exception {
        repository.save(new Link("aaaaaaa", "https://example.com", Instant.now().plusSeconds(60)));

        mvc.perform(get("/aaaaaaa")).andExpect(status().isFound());
        mvc.perform(get("/aaaaaaa")).andExpect(status().isFound());

        assertEquals(2, repository.findByCode("aaaaaaa").orElseThrow().getClicks());
    }

    @Test
    void invalidUrlIsABadRequest() throws Exception {
        mvc.perform(post("/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"banana\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void malformedJsonIsABadRequest() throws Exception {
        mvc.perform(post("/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void unknownCodeIsNotFound() throws Exception {
        // Without the route Spring also answers 404, so only the message tells the two apart.
        mvc.perform(get("/abc1234"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("No link found for code abc1234"));
    }

    @Test
    void expiredLinkIsNotFound() throws Exception {
        repository.save(new Link("aaaaaaa", "https://example.com", Instant.now().minusSeconds(1)));

        mvc.perform(get("/aaaaaaa"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No link found for code aaaaaaa"));
    }
}
