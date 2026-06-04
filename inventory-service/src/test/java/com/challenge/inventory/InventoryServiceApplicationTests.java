package com.challenge.inventory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.openfeign.EnableFeignClients;

import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class InventoryServiceApplicationTests {

	@Test
	@DisplayName("Spring context should load")
	void contextLoads() {
	}

	@Test
	@DisplayName("Application class should be properly configured with Feign enabled")
	void applicationClassShouldBeWellDefined() {
		assertAll(
				() -> assertTrue(Modifier.isPublic(InventoryServiceApplication.class.getModifiers())),
				() -> assertNotNull(InventoryServiceApplication.class.getAnnotation(org.springframework.boot.autoconfigure.SpringBootApplication.class)),
				() -> assertNotNull(InventoryServiceApplication.class.getAnnotation(EnableFeignClients.class))
		);
	}

	@Test
	@DisplayName("Main method should start the application")
	void mainMethodShouldRun() {
		assertDoesNotThrow(() -> InventoryServiceApplication.main(new String[]{
				"--spring.main.web-application-type=none"
		}));
	}

}
