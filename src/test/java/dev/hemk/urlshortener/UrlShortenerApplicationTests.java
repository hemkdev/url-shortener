package dev.hemk.urlshortener;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import({PostgresTestConfiguration.class, RedisTestConfiguration.class})
class UrlShortenerApplicationTests {

	@Test
	void contextLoads() {
	}

}
