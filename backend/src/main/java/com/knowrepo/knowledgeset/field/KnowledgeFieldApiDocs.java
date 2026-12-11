package com.knowrepo.knowledgeset.field;

final class KnowledgeFieldApiDocs {

	static final String SET_OR_FIELD_NOT_FOUND = """
		`SET_NOT_FOUND`: no set has this id. `FIELD_NOT_FOUND`: the set has no field with this key.""";
	static final String CREATE_CONFLICT = """
		`FIELD_KEY_TAKEN`: the set already has a field with this key. \
		`SET_HAS_RECORDS`: the field is required and the set already has records.""";
	static final String UPDATE_CONFLICT = """
		`SET_HAS_RECORDS`: the change would make existing records invalid.""";
	static final String DELETE_CONFLICT = """
		`FIELD_IN_TEMPLATE`: the content template of the set uses the field. \
		`SET_HAS_RECORDS`: the set already has records.""";

	static final String FIELD_NOT_FOUND_EXAMPLE = """
		{"code": "FIELD_NOT_FOUND", "message": "Field price not found in knowledge set 507f1f77bcf86cd799439011", \
		"errors": []}""";
	static final String FIELD_KEY_TAKEN_EXAMPLE = """
		{"code": "FIELD_KEY_TAKEN", "message": "Field price already exists in knowledge set 507f1f77bcf86cd799439011", \
		"errors": []}""";
	static final String ADD_REQUIRED_EXAMPLE = """
		{"code": "SET_HAS_RECORDS", \
		"message": "Cannot add required field price: knowledge set 507f1f77bcf86cd799439011 has records", \
		"errors": []}""";
	static final String CHANGE_TYPE_EXAMPLE = """
		{"code": "SET_HAS_RECORDS", \
		"message": "Cannot change the type of field price: knowledge set 507f1f77bcf86cd799439011 has records", \
		"errors": []}""";
	static final String DELETE_FIELD_EXAMPLE = """
		{"code": "SET_HAS_RECORDS", \
		"message": "Cannot delete field price: knowledge set 507f1f77bcf86cd799439011 has records", \
		"errors": []}""";
	static final String FIELD_IN_TEMPLATE_EXAMPLE = """
		{"code": "FIELD_IN_TEMPLATE", \
		"message": "Cannot delete field price: the content template of knowledge set 507f1f77bcf86cd799439011 uses it", \
		"errors": []}""";
	static final String INVALID_KEY_EXAMPLE = """
		{"code": "VALIDATION_FAILED", "message": "Request body has 1 invalid field(s)", \
		"errors": [{"code": "INVALID_FORMAT", "fields": ["key"], "params": {}}]}""";
	static final String LABEL_REQUIRED_EXAMPLE = """
		{"code": "VALIDATION_FAILED", "message": "Request body has 1 invalid field(s)", \
		"errors": [{"code": "REQUIRED", "fields": ["label"], "params": {}}]}""";

	private KnowledgeFieldApiDocs() {
	}
}
