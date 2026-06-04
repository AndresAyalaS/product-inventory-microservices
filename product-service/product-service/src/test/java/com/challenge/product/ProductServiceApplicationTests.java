package com.challenge.product;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ProductServiceApplicationTests {

	@Test
	@DisplayName("Spring context should load")
	void contextLoads() {
	}

	@Test
	@DisplayName("Application class should be properly configured")
	void applicationClassShouldBeWellDefined() {
		assertAll(
				() -> assertTrue(Modifier.isPublic(ProductServiceApplication.class.getModifiers())),
				() -> assertNotNull(ProductServiceApplication.class.getAnnotation(org.springframework.boot.autoconfigure.SpringBootApplication.class))
		);
	}

	@Test
	@DisplayName("Main method should start the application")
	void mainMethodShouldRun() {
		assertDoesNotThrow(() -> ProductServiceApplication.main(new String[]{
				"--spring.main.web-application-type=none"
		}));
	}

}
