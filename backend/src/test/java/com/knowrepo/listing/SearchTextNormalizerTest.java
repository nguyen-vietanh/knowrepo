package com.knowrepo.listing;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class SearchTextNormalizerTest {

	@Test
	void removesVietnameseAccentsAndLowercases() {
		assertThat(SearchTextNormalizer.normalize("Sản PHẨM Công ty")).isEqualTo("san pham cong ty");
	}

	@Test
	void replacesDWithStroke() {
		assertThat(SearchTextNormalizer.normalize("Đồ uống đặc biệt")).isEqualTo("do uong dac biet");
	}

	@Test
	void literalPatternEscapesRegexAndNormalizes() {
		assertThat(SearchTextNormalizer.toLiteralPattern("  Sản (x)  ")).isEqualTo(Pattern.quote("san (x)"));
	}

}
