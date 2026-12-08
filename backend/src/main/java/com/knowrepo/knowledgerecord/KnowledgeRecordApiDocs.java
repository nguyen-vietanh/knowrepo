package com.knowrepo.knowledgerecord;

final class KnowledgeRecordApiDocs {

	static final String RECORD_NOT_FOUND = "`RECORD_NOT_FOUND`: no record has this id.";
	static final String INVALID_PAGE = "`BAD_REQUEST`: `after` is not a valid id or `size` is outside 1–100.";

	static final String VALUES_RULES = """
		`values` is checked against the fields of the set; every invalid value is reported in `errors` \
		with the path `values.<key>`: `REQUIRED` (a required field is missing, `null` or a blank text), \
		`INVALID_TYPE` (wrong JSON kind, `params.type` is the field type), `INVALID_FORMAT` (a `DATE` \
		that is not a real day written `YYYY-MM-DD`, or a `NUMBER` too large to store), \
		`TOO_LONG` (a `TEXT` over 10000 characters) and \
		`UNKNOWN_FIELD` (a key that is not a field of the set). Optional fields sent as `null` are not stored.""";

	static final String RECORD_NOT_FOUND_EXAMPLE = """
		{"code": "RECORD_NOT_FOUND", "message": "Knowledge record 507f1f77bcf86cd799439013 not found", \
		"errors": []}""";
	static final String INVALID_PAGE_EXAMPLE = """
		{"code": "BAD_REQUEST", "message": "Cursor after is not a valid id", "errors": []}""";
	static final String INVALID_VALUES_EXAMPLE = """
		{"code": "VALIDATION_FAILED", "message": "Request body has 1 invalid field(s)", \
		"errors": [{"code": "INVALID_TYPE", "fields": ["values.price"], "params": {"type": "NUMBER"}}]}""";

	private KnowledgeRecordApiDocs() {
	}
}
