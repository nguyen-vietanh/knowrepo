package com.knowrepo.knowledgeset.contenttemplate;

final class ContentTemplateApiDocs {

	static final String UPDATE_DESCRIPTION = """
		Replaces the content template of the set; it is stored exactly as sent. \
		Each placeholder `{{key}}` must equal the key of a field of the set exactly: \
		case-sensitive and without spaces inside the braces. Each unknown placeholder is reported once \
		as `UNKNOWN_PLACEHOLDER`. When the template changes, every record of the set goes back to `PENDING` \
		and is queued to be embedded again; saving the same template changes nothing.""";

	static final String UNKNOWN_PLACEHOLDER_EXAMPLE = """
		{"code": "VALIDATION_FAILED", "message": "Request body has 1 invalid field(s)", \
		"errors": [{"code": "UNKNOWN_PLACEHOLDER", "fields": ["contentTemplate"], \
		"params": {"placeholder": "nmae"}}]}""";

	private ContentTemplateApiDocs() {
	}
}
