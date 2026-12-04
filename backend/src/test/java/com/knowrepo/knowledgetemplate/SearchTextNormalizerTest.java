package com.knowrepo.knowledgetemplate;

import static org.assertj.core.api.Assertions.assertThat;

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

}
