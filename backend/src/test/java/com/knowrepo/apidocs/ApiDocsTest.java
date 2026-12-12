package com.knowrepo.apidocs;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.json.AbstractJsonContentAssert;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.knowrepo.FakeEmbeddingModelConfiguration;
import com.knowrepo.TestcontainersConfiguration;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-api-key")
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, FakeEmbeddingModelConfiguration.class })
class ApiDocsTest {

	private static final String DOCS_PATH = "/api/docs/";
	private static final String TEMPLATES_PATH = "$.paths['/api/knowledge-templates']";
	private static final String TEMPLATE_PATH = "$.paths['/api/knowledge-templates/{id}']";
	private static final String SETS_PATH = "$.paths['/api/knowledge-templates/{templateId}/knowledge-sets']";
	private static final String SET_PATH = "$.paths['/api/knowledge-sets/{id}']";
	private static final String FIELDS_PATH = "$.paths['/api/knowledge-sets/{setId}/fields']";
	private static final String FIELD_PATH = "$.paths['/api/knowledge-sets/{setId}/fields/{key}']";
	private static final String RECORDS_PATH = "$.paths['/api/knowledge-sets/{setId}/records']";
	private static final String RECORD_PATH = "$.paths['/api/knowledge-records/{id}']";
	private static final String CONTENT_TEMPLATE_PATH = "$.paths['/api/knowledge-sets/{setId}/content-template']";
	private static final String EXAMPLE_CODES = ".responses['%s'].content['application/json'].examples.*.value.code";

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
	void serverUrlIsRelativeSoViteProxyCanCallIt() {
		spec().extractingPath("$.servers[*].url").asArray().containsExactly("/");
	}

	@Test
	void everyEndpointHasNamedOperation() {
		spec().extractingPath("$.paths.*.*.operationId").asArray().containsExactlyInAnyOrder(
			"searchKnowledgeTemplates", "getKnowledgeTemplate", "createKnowledgeTemplate",
			"updateKnowledgeTemplate", "deleteKnowledgeTemplate",
			"searchKnowledgeSets", "createKnowledgeSet", "getKnowledgeSet",
			"updateKnowledgeSet", "deleteKnowledgeSet",
			"listKnowledgeFields", "getKnowledgeField", "createKnowledgeField",
			"updateKnowledgeField", "deleteKnowledgeField",
			"listKnowledgeRecords", "getKnowledgeRecord", "createKnowledgeRecord",
			"updateKnowledgeRecord", "deleteKnowledgeRecord",
			"getContentTemplate", "updateContentTemplate",
			"importKnowledgeRecords", "getRecordImport");
	}

	@Test
	void responseSchemasRequireAlwaysPresentFields() {
		String schemas = "$.components.schemas";

		spec().extractingPath(schemas + ".KnowledgeTemplateResponse.required").asArray()
			.containsExactlyInAnyOrder("id", "name", "createdAt", "updatedAt");
		spec().extractingPath(schemas + ".ApiError.required").asArray().containsExactlyInAnyOrder("code", "errors");
		spec().extractingPath(schemas + ".ErrorDetail.required").asArray()
			.containsExactlyInAnyOrder("code", "fields", "params");
		spec().extractingPath(schemas + ".KnowledgeRecordResponse.required").asArray()
			.containsExactlyInAnyOrder("id", "setId", "values", "embedding", "createdAt", "updatedAt");
		spec().extractingPath(schemas + ".KnowledgeRecordPageResponse.required").asArray()
			.containsExactlyInAnyOrder("items", "nextCursor");
		spec().extractingPath(schemas + ".RecordEmbeddingResponse.required").asArray()
			.containsExactlyInAnyOrder("status", "error");
		spec().extractingPath(schemas + ".RecordImportResponse.required").asArray()
			.containsExactlyInAnyOrder("id", "setId", "fileName", "status", "importedCount", "errors", "createdAt",
				"updatedAt");
	}

	@Test
	void bodyErrorsNameBothErrorCodes() {
		spec().extractingPath(TEMPLATES_PATH + ".post.responses['400'].description").asString()
			.contains("VALIDATION_FAILED", "BAD_REQUEST");
		spec().extractingPath(TEMPLATE_PATH + ".put.responses['400'].description").asString()
			.contains("VALIDATION_FAILED", "BAD_REQUEST");
	}

	@Test
	void notFoundExamplesShowTemplateNotFound() {
		for (String method : new String[] { "get", "put", "delete" }) {
			spec().extractingPath(TEMPLATE_PATH + "." + method + EXAMPLE_CODES.formatted("404")).asArray()
				.containsExactly("TEMPLATE_NOT_FOUND");
		}
	}

	@Test
	void searchBadRequestExampleShowsBadRequest() {
		spec().extractingPath(TEMPLATES_PATH + ".get" + EXAMPLE_CODES.formatted("400")).asArray()
			.containsExactly("BAD_REQUEST");
	}

	@Test
	void bodyBadRequestExamplesShowBothCodes() {
		spec().extractingPath(TEMPLATES_PATH + ".post" + EXAMPLE_CODES.formatted("400")).asArray()
			.containsExactlyInAnyOrder("VALIDATION_FAILED", "BAD_REQUEST");
		spec().extractingPath(TEMPLATE_PATH + ".put" + EXAMPLE_CODES.formatted("400")).asArray()
			.containsExactlyInAnyOrder("VALIDATION_FAILED", "BAD_REQUEST");
	}

	@Test
	void searchBadRequestIsOnlyAboutSort() {
		spec().extractingPath(TEMPLATES_PATH + ".get.responses['400'].description").asString()
			.doesNotContainIgnoringCase("paging");
	}

	@Test
	void locationHeaderIsTypedAsString() {
		spec().extractingPath(TEMPLATES_PATH + ".post.responses['201'].headers.Location.schema.type")
			.isEqualTo("string");
	}

	@Test
	void getDocumentsOnlyItsRealResponses() {
		spec().extractingPath(TEMPLATE_PATH + ".get.responses").asMap().containsOnlyKeys("200", "404");
	}

	@Test
	void updateDocumentsValidationAndNotFound() {
		spec().extractingPath(TEMPLATE_PATH + ".put.responses").asMap()
			.containsOnlyKeys("200", "400", "404");
	}

	@Test
	void createDocumentsCreatedWithLocation() {
		spec().extractingPath(TEMPLATES_PATH + ".post.responses").asMap().containsOnlyKeys("201", "400");
		spec().hasPath(TEMPLATES_PATH + ".post.responses['201'].headers.Location");
	}

	@Test
	void deleteDocumentsNoContent() {
		spec().extractingPath(TEMPLATE_PATH + ".delete.responses").asMap().containsOnlyKeys("204", "404");
	}

	@Test
	void searchExposesPagingParameters() {
		spec().extractingPath(TEMPLATES_PATH + ".get.parameters[*].name").asArray()
			.containsExactlyInAnyOrder("q", "page", "size", "sort");
	}

	@Test
	void errorSchemaIsApiError() {
		spec().extractingPath(TEMPLATES_PATH + ".get.responses['400'].content['application/json'].schema.$ref")
			.asString().endsWith("/ApiError");
		spec().extractingPath("$.components.schemas.ApiError.properties").asMap()
			.containsOnlyKeys("code", "message", "errors");
	}

	@Test
	void requestSchemaCarriesConstraints() {
		String request = "$.components.schemas.KnowledgeTemplateRequest";

		spec().extractingPath(request + ".required").asArray().contains("name");
		spec().extractingPath(request + ".properties.name.maxLength").isEqualTo(100);
		spec().extractingPath(request + ".properties.description.maxLength").isEqualTo(1000);
	}

	@Test
	void setResponseSchemaRequiresAlwaysPresentFields() {
		spec().extractingPath("$.components.schemas.KnowledgeSetResponse.required").asArray()
			.containsExactlyInAnyOrder("id", "templateId", "name", "createdAt", "updatedAt");
	}

	@Test
	void setNotFoundExamplesShowSetNotFound() {
		for (String method : new String[] { "get", "put", "delete" }) {
			spec().extractingPath(SET_PATH + "." + method + EXAMPLE_CODES.formatted("404")).asArray()
				.containsExactly("SET_NOT_FOUND");
		}
	}

	@Test
	void setListAndCreateDocumentTemplateNotFound() {
		for (String method : new String[] { "get", "post" }) {
			spec().extractingPath(SETS_PATH + "." + method + EXAMPLE_CODES.formatted("404")).asArray()
				.containsExactly("TEMPLATE_NOT_FOUND");
		}
	}

	@Test
	void setResponsesAreDocumented() {
		spec().extractingPath(SETS_PATH + ".get.responses").asMap().containsOnlyKeys("200", "400", "404");
		spec().extractingPath(SETS_PATH + ".post.responses").asMap().containsOnlyKeys("201", "400", "404");
		spec().hasPath(SETS_PATH + ".post.responses['201'].headers.Location");
		spec().extractingPath(SET_PATH + ".get.responses").asMap().containsOnlyKeys("200", "404");
		spec().extractingPath(SET_PATH + ".put.responses").asMap().containsOnlyKeys("200", "400", "404");
		spec().extractingPath(SET_PATH + ".delete.responses").asMap().containsOnlyKeys("204", "404");
	}

	@Test
	void setSearchExposesPagingParameters() {
		spec().extractingPath(SETS_PATH + ".get.parameters[*].name").asArray()
			.containsExactlyInAnyOrder("templateId", "q", "page", "size", "sort");
	}

	@Test
	void setRequestSchemaCarriesConstraints() {
		String request = "$.components.schemas.KnowledgeSetRequest";

		spec().extractingPath(request + ".required").asArray().contains("name");
		spec().extractingPath(request + ".properties.name.maxLength").isEqualTo(100);
		spec().extractingPath(request + ".properties.description.maxLength").isEqualTo(1000);
	}

	@Test
	void fieldResponsesAreDocumented() {
		spec().extractingPath(FIELDS_PATH + ".get.responses").asMap().containsOnlyKeys("200", "404");
		spec().extractingPath(FIELDS_PATH + ".post.responses").asMap().containsOnlyKeys("201", "400", "404", "409");
		spec().hasPath(FIELDS_PATH + ".post.responses['201'].headers.Location");
		spec().extractingPath(FIELD_PATH + ".get.responses").asMap().containsOnlyKeys("200", "404");
		spec().extractingPath(FIELD_PATH + ".put.responses").asMap().containsOnlyKeys("200", "400", "404", "409");
		spec().extractingPath(FIELD_PATH + ".delete.responses").asMap().containsOnlyKeys("204", "404", "409");
	}

	@Test
	void fieldNotFoundExamplesShowBothCodes() {
		for (String method : new String[] { "get", "put", "delete" }) {
			spec().extractingPath(FIELD_PATH + "." + method + EXAMPLE_CODES.formatted("404")).asArray()
				.containsExactlyInAnyOrder("SET_NOT_FOUND", "FIELD_NOT_FOUND");
		}
		for (String method : new String[] { "get", "post" }) {
			spec().extractingPath(FIELDS_PATH + "." + method + EXAMPLE_CODES.formatted("404")).asArray()
				.containsExactly("SET_NOT_FOUND");
		}
	}

	@Test
	void fieldConflictExamples() {
		spec().extractingPath(FIELDS_PATH + ".post" + EXAMPLE_CODES.formatted("409")).asArray()
			.containsExactlyInAnyOrder("FIELD_KEY_TAKEN", "SET_HAS_RECORDS");
		spec().extractingPath(FIELD_PATH + ".put" + EXAMPLE_CODES.formatted("409")).asArray()
			.containsExactly("SET_HAS_RECORDS");
		spec().extractingPath(FIELD_PATH + ".delete" + EXAMPLE_CODES.formatted("409")).asArray()
			.containsExactlyInAnyOrder("SET_HAS_RECORDS", "FIELD_IN_TEMPLATE");
	}

	@Test
	void contentTemplateResponsesAreDocumented() {
		spec().extractingPath(CONTENT_TEMPLATE_PATH + ".get.responses").asMap().containsOnlyKeys("200", "404");
		spec().extractingPath(CONTENT_TEMPLATE_PATH + ".put.responses").asMap().containsOnlyKeys("200", "400", "404");
	}

	@Test
	void contentTemplateErrorExamplesShowTheirCodes() {
		for (String method : new String[] { "get", "put" }) {
			spec().extractingPath(CONTENT_TEMPLATE_PATH + "." + method + EXAMPLE_CODES.formatted("404")).asArray()
				.containsExactly("SET_NOT_FOUND");
		}
		spec().extractingPath(CONTENT_TEMPLATE_PATH + ".put" + EXAMPLE_CODES.formatted("400")).asArray()
			.containsExactlyInAnyOrder("VALIDATION_FAILED", "BAD_REQUEST");
		spec().extractingPath(CONTENT_TEMPLATE_PATH
			+ ".put.responses['400'].content['application/json'].examples.VALIDATION_FAILED.value.errors[*].code")
			.asArray().contains("UNKNOWN_PLACEHOLDER");
	}

	@Test
	void contentTemplateSchemas() {
		String schemas = "$.components.schemas";

		spec().extractingPath(schemas + ".ContentTemplateResponse.required").asArray()
			.containsExactly("contentTemplate");
		spec().extractingPath(schemas + ".ContentTemplateRequest.required").asArray().contains("contentTemplate");
		spec().extractingPath(schemas + ".ContentTemplateRequest.properties.contentTemplate.maxLength")
			.isEqualTo(10000);
	}

	@Test
	void contentTemplateUpdateDescriptionExplainsRules() {
		spec().extractingPath(CONTENT_TEMPLATE_PATH + ".put.description").asString().contains("{{", "PENDING");
	}

	@Test
	void fieldResponseSchemaRequiresAllFields() {
		spec().extractingPath("$.components.schemas.KnowledgeFieldResponse.required").asArray()
			.containsExactlyInAnyOrder("key", "label", "type", "required");
	}

	@Test
	void fieldRequestSchemaCarriesConstraints() {
		String request = "$.components.schemas.KnowledgeFieldCreateRequest";

		spec().extractingPath(request + ".required").asArray().contains("key", "label", "type");
		spec().extractingPath(request + ".properties.key.maxLength").isEqualTo(50);
		spec().extractingPath(request + ".properties.key.pattern").isEqualTo("^[A-Za-z_][A-Za-z0-9_]*$");
		spec().extractingPath(request + ".properties.label.maxLength").isEqualTo(100);
	}

	@Test
	void recordErrorExamplesShowTheirCodes() {
		spec().extractingPath(RECORDS_PATH + ".get" + EXAMPLE_CODES.formatted("400")).asArray()
			.containsExactly("BAD_REQUEST");
		spec().extractingPath(RECORDS_PATH + ".get" + EXAMPLE_CODES.formatted("404")).asArray()
			.containsExactly("SET_NOT_FOUND");
		spec().extractingPath(RECORDS_PATH + ".post" + EXAMPLE_CODES.formatted("400")).asArray()
			.containsExactlyInAnyOrder("VALIDATION_FAILED", "BAD_REQUEST");
		spec().extractingPath(RECORDS_PATH + ".post" + EXAMPLE_CODES.formatted("404")).asArray()
			.containsExactly("SET_NOT_FOUND");
		for (String method : new String[] { "get", "put", "delete" }) {
			spec().extractingPath(RECORD_PATH + "." + method + EXAMPLE_CODES.formatted("404")).asArray()
				.containsExactly("RECORD_NOT_FOUND");
		}
		spec().extractingPath(RECORD_PATH + ".put" + EXAMPLE_CODES.formatted("400")).asArray()
			.containsExactlyInAnyOrder("VALIDATION_FAILED", "BAD_REQUEST");
	}

	@Test
	void recordResponsesAreDocumented() {
		spec().extractingPath(RECORDS_PATH + ".get.responses").asMap().containsOnlyKeys("200", "400", "404");
		spec().extractingPath(RECORDS_PATH + ".post.responses").asMap().containsOnlyKeys("201", "400", "404");
		spec().hasPath(RECORDS_PATH + ".post.responses['201'].headers.Location");
		spec().extractingPath(RECORD_PATH + ".get.responses").asMap().containsOnlyKeys("200", "404");
		spec().extractingPath(RECORD_PATH + ".put.responses").asMap().containsOnlyKeys("200", "400", "404");
		spec().extractingPath(RECORD_PATH + ".delete.responses").asMap().containsOnlyKeys("204", "404");
	}

	@Test
	void recordDescriptionsExplainRules() {
		spec().extractingPath(RECORDS_PATH + ".get.description").asString().contains("nextCursor");
		spec().extractingPath(RECORDS_PATH + ".post.description").asString().contains("UNKNOWN_FIELD", "YYYY-MM-DD");
	}

	@Test
	void importDocumentsPayloadTooLarge() {
		spec().hasPath("$.paths['/api/knowledge-sets/{setId}/records/import'].post.responses['413']");
	}

	@Test
	void swaggerUiLoadsSpecFromApiDocs() {
		MvcTestResult result = mvc.get().uri("/api/docs/openapi/swagger-config").exchange();

		assertThat(result).hasStatus(200).bodyJson().extractingPath("$.url").isEqualTo("/api/docs/openapi");
	}

	private AbstractJsonContentAssert<?> spec() {
		return assertThat(mvc.get().uri("/api/docs/openapi")).hasStatus(200).bodyJson();
	}
}
