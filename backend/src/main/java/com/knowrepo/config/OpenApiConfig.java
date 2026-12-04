package com.knowrepo.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;

@Configuration
public class OpenApiConfig implements WebMvcConfigurer {

	private static final String DOCS_ENTRY_PATH = "/api/docs";
	private static final String SWAGGER_UI_PAGE = "/api/docs/swagger-ui/index.html";

	@Bean
	OpenAPI knowrepoOpenApi() {
		return new OpenAPI()
			.servers(List.of(new Server().url("/")))
			.info(new Info()
				.title("KnowRepo API")
				.version("0.0.1")
				.description("REST API of the KnowRepo knowledge repository."));
	}

	@Override
	public void addViewControllers(ViewControllerRegistry registry) {
		registry.addRedirectViewController(DOCS_ENTRY_PATH, SWAGGER_UI_PAGE);
	}
}
