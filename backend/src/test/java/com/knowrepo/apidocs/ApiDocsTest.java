package com.knowrepo.apidocs;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class ApiDocsTest {

	private static final String DOCS_PATH = "/api/docs/";

	@Autowired
	private MockMvcTester mvc;

	@Test
	void specIsServedWithApiInfo() {
		MvcTestResult result = mvc.get().uri("/api/docs/openapi").exchange();

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.info.title").isEqualTo("KnowRepo API");
	}

	@Test
	void yamlSpecIsServed() {
		assertThat(mvc.get().uri("/api/docs/openapi.yaml")).hasStatus(200);
	}

	@Test
	void defaultSpecPathIsNotServed() {
		assertThat(mvc.get().uri("/v3/api-docs")).hasStatus(404);
	}

	@Test
	void swaggerUiStaysUnderApiDocs() {
		MvcTestResult redirect = mvc.get().uri("/api/docs").exchange();
		String location = redirect.getResponse().getHeader("Location");

		assertThat(redirect).hasStatus3xxRedirection();
		assertThat(location).startsWith(DOCS_PATH);
		assertThat(mvc.get().uri(location)).hasStatus(200);
	}

	@Test
	void swaggerUiLoadsSpecFromApiDocs() {
		MvcTestResult result = mvc.get().uri("/api/docs/openapi/swagger-config").exchange();

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.url").isEqualTo("/api/docs/openapi");
	}
}
