package com.knowrepo.knowledgerecord.embedding;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.knowrepo.knowledgeset.field.KnowledgeField;
import com.knowrepo.knowledgeset.field.KnowledgeFieldType;

/**
 * Fills the {@code {{key}}} placeholders of a content template with a record's values.
 */
public final class RecordContentRenderer {

	private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([^{}]*)\\}\\}");

	private RecordContentRenderer() {
	}

	/**
	 * @return the template with each placeholder replaced by its field's value as text,
	 *         or by an empty string when the record has no value for it
	 */
	public static String render(String contentTemplate, List<KnowledgeField> fields, Map<String, Object> values) {
		return PLACEHOLDER.matcher(contentTemplate)
			.replaceAll(match -> Matcher.quoteReplacement(text(match.group(1), fields, values)));
	}

	private static String text(String key, List<KnowledgeField> fields, Map<String, Object> values) {
		Object value = values.get(key);
		if (value == null) {
			return "";
		}
		return fields.stream()
			.filter(field -> field.key().equals(key))
			.findFirst()
			.map(field -> format(field.type(), value))
			.orElse("");
	}

	private static String format(KnowledgeFieldType type, Object value) {
		if (value instanceof Double number) {
			return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
		}
		return String.valueOf(type.toResponseValue(value));
	}
}
