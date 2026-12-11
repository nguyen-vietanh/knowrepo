package com.knowrepo.knowledgeset.contenttemplate;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Finds the {@code {{key}}} placeholders of a content template.
 */
public final class ContentTemplatePlaceholders {

	private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([^{}]*)\\}\\}");

	private ContentTemplatePlaceholders() {
	}

	/**
	 * @param contentTemplate the template text
	 * @return the text inside each placeholder, as written, without duplicates,
	 *         in order of first appearance
	 */
	public static List<String> findAll(String contentTemplate) {
		return PLACEHOLDER.matcher(contentTemplate).results()
			.map(result -> result.group(1))
			.distinct()
			.toList();
	}
}
