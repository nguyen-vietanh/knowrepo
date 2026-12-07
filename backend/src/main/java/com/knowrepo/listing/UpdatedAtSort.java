package com.knowrepo.listing;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UpdatedAtSort {

	private static final String SORTABLE_PROPERTY = "updatedAt";

	/**
	 * Checks the requested sort and adds {@code id} as a tie-breaker.
	 *
	 * @param requested the page number, page size and sort requested by the client
	 * @return the same page number and size, sorted by {@code updatedAt} then by {@code id}
	 * @throws ApiException {@code BAD_REQUEST} if the sort is not by {@code updatedAt} only
	 */
	public static Pageable toStablePageable(Pageable requested) {
		return withIdTieBreaker(requested, onlyUpdatedAtOrder(requested.getSort()));
	}

	/**
	 * Adds {@code id} as a secondary sort, in the same direction as {@code order}.
	 * <p>
	 * Documents can share the same {@code updatedAt}. Without a unique secondary
	 * key MongoDB may return them in a different order on each query, so one
	 * document could appear on two pages or on none.
	 *
	 * @param pageable the requested page number and size
	 * @param order    the primary sort order
	 * @return the same page number and size, sorted by {@code order} then by {@code id}
	 */
	private static Pageable withIdTieBreaker(Pageable pageable, Sort.Order order) {
		Sort sort = Sort.by(order, new Sort.Order(order.getDirection(), "id"));
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
	}

	/**
	 * Checks that documents are sorted by {@code updatedAt} and nothing else.
	 *
	 * @param sort the sort requested by the client
	 * @return the {@code updatedAt} order, with its direction
	 * @throws ApiException {@code BAD_REQUEST} if the sort has another property or
	 *                      more than one property
	 */
	private static Sort.Order onlyUpdatedAtOrder(Sort sort) {
		if (sort.stream().count() != 1 || sort.getOrderFor(SORTABLE_PROPERTY) == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Sorting is only allowed by updatedAt");
		}
		return sort.getOrderFor(SORTABLE_PROPERTY);
	}

}
