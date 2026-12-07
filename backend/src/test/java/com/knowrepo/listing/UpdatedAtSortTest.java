package com.knowrepo.listing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.domain.Sort.Order;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;

class UpdatedAtSortTest {

	@Test
	void appendsIdInSameDirection() {
		Pageable stable = UpdatedAtSort.toStablePageable(PageRequest.of(2, 5, Sort.by(Direction.ASC, "updatedAt")));

		assertThat(stable.getPageNumber()).isEqualTo(2);
		assertThat(stable.getPageSize()).isEqualTo(5);
		assertThat(stable.getSort()).isEqualTo(Sort.by(Order.asc("updatedAt"), Order.asc("id")));
	}

	@Test
	void keepsDescendingDirection() {
		Pageable stable = UpdatedAtSort.toStablePageable(PageRequest.of(0, 20, Sort.by(Direction.DESC, "updatedAt")));

		assertThat(stable.getSort()).isEqualTo(Sort.by(Order.desc("updatedAt"), Order.desc("id")));
	}

	@Test
	void otherPropertyIsBadRequest() {
		assertThatThrownBy(() -> UpdatedAtSort.toStablePageable(PageRequest.of(0, 20, Sort.by("name"))))
			.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo(ErrorCode.BAD_REQUEST));
	}

	@Test
	void extraPropertyIsBadRequest() {
		assertThatThrownBy(() -> UpdatedAtSort.toStablePageable(PageRequest.of(0, 20, Sort.by("updatedAt", "name"))))
			.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCode()).isEqualTo(ErrorCode.BAD_REQUEST));
	}

}
