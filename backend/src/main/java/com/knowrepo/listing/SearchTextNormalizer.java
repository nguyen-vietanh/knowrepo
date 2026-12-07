package com.knowrepo.listing;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SearchTextNormalizer {

	public static String normalize(String text) {
		String withoutMarks = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return withoutMarks.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
	}

	/**
	 * Turns a search query into a regex that matches the normalized query literally.
	 *
	 * @param query the text the client searched for
	 * @return a quoted regex for {@code searchText}
	 */
	public static String toLiteralPattern(String query) {
		return Pattern.quote(normalize(query.strip()));
	}

}
