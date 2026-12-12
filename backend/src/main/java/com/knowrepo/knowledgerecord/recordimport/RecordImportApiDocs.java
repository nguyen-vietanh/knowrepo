package com.knowrepo.knowledgerecord.recordimport;

final class RecordImportApiDocs {

	static final String IMPORT_RULES = """
		The file is checked in the background: poll the URL in `Location` until the status is `DONE` or `FAILED`. \
		Either every row is saved or none is: `FAILED` always means no record was added. \
		The file is UTF-8 CSV (comma separated, double quotes as in RFC 4180, a leading BOM is ignored). \
		The first row holds the field `key`s, case-sensitive, in any order; optional fields may be left out. \
		Header problems have no `row`: `UNKNOWN_FIELD` (a column that is not a field key), `REQUIRED` (no column for \
		a required field) and `DUPLICATE_COLUMN`; when there is one, rows are not checked. \
		`INVALID_CSV` means the file is empty, not UTF-8 or not readable as CSV, or that a row has a different \
		number of cells than the header (then `params.row` is set). \
		Row problems use the codes of the record API with `fields: [<key>]` and `params.row`, the row number \
		as shown by Excel (the header is row 1; a quoted cell with a line break stays one row). \
		Rows whose cells are all empty are skipped but still counted. An empty cell means no value. \
		A `NUMBER` is written `-?digits` or `-?digits.digits`, a `BOOLEAN` `true` or `false`, a `DATE` \
		`YYYY-MM-DD`. At most 100 problems are reported. A `FAILED` import with no `errors` failed on the \
		server side: upload the file again.""";

	static final String MISSING_FILE = "`BAD_REQUEST`: the request has no `file` part.";
	static final String FILE_TOO_LARGE = "The file is larger than 1MB.";
	static final String IMPORT_NOT_FOUND = "`IMPORT_NOT_FOUND`: no import has this id.";

	static final String MISSING_FILE_EXAMPLE = """
		{"code": "BAD_REQUEST", "message": "Required part 'file' is not present.", "errors": []}""";
	static final String IMPORT_NOT_FOUND_EXAMPLE = """
		{"code": "IMPORT_NOT_FOUND", "message": "Record import 507f1f77bcf86cd799439014 not found", \
		"errors": []}""";

	private RecordImportApiDocs() {
	}
}
