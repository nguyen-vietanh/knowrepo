package com.knowrepo.knowledgeset;

final class KnowledgeSetApiDocs {

	static final String SET_NOT_FOUND = "`SET_NOT_FOUND`: no set has this id.";
	static final String TEMPLATE_NOT_FOUND = "`TEMPLATE_NOT_FOUND`: no template has this id.";
	static final String INVALID_BODY = """
		`VALIDATION_FAILED`: one or more fields are invalid, listed in `errors`. \
		`BAD_REQUEST`: the body is missing or is not valid JSON.""";
	static final String INVALID_SORT = "`BAD_REQUEST`: the sort is not by `updatedAt` only.";

	static final String SET_NOT_FOUND_EXAMPLE = """
		{"code": "SET_NOT_FOUND", "message": "Knowledge set 507f1f77bcf86cd799439011 not found", \
		"errors": []}""";
	static final String TEMPLATE_NOT_FOUND_EXAMPLE = """
		{"code": "TEMPLATE_NOT_FOUND", "message": "Knowledge template 507f1f77bcf86cd799439011 not found", \
		"errors": []}""";
	static final String INVALID_SORT_EXAMPLE = """
		{"code": "BAD_REQUEST", "message": "Sorting is only allowed by updatedAt", "errors": []}""";
	static final String VALIDATION_FAILED_EXAMPLE = """
		{"code": "VALIDATION_FAILED", "message": "Request body has 1 invalid field(s)", \
		"errors": [{"code": "TOO_LONG", "fields": ["name"], "params": {"max": 100}}]}""";
	static final String UNREADABLE_BODY_EXAMPLE = """
		{"code": "BAD_REQUEST", "message": "Failed to read request", "errors": []}""";

	private KnowledgeSetApiDocs() {
	}
}
