package com.knowrepo.knowledgetemplate;

import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeTemplateService {

	private static final String SORTABLE_PROPERTY = "updatedAt";

	KnowledgeTemplateRepository knowledgeTemplateRepository;

	/**
	 * Lists one page of templates, optionally filtered by name.
	 * <p>
	 * The query is matched ignoring accents and case, so {@code "san pham"} finds
	 * {@code "Sản phẩm"}. A {@code null} or blank query lists every template.
	 *
	 * @param query    text to search for in the template name, or {@code null}
	 * @param pageable page number, page size and sort; the sort must be by
	 *                 {@code updatedAt} only
	 * @return the requested page, ordered by {@code updatedAt} then by {@code id}
	 * @throws ApiException {@code BAD_REQUEST} if the sort is not by {@code updatedAt} only
	 */
	public Page<KnowledgeTemplate> search(String query, Pageable pageable) {
		Sort.Order order = onlyUpdatedAtOrder(pageable.getSort());
		Pageable stablePageable = withIdTieBreaker(pageable, order);
		if (query == null || query.isBlank()) {
			return this.knowledgeTemplateRepository.findAll(stablePageable);
		}
		String pattern = Pattern.quote(SearchTextNormalizer.normalize(query.strip()));
		return this.knowledgeTemplateRepository.findBySearchTextRegex(pattern, stablePageable);
	}

	public KnowledgeTemplate get(String id) {
		return this.knowledgeTemplateRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.TEMPLATE_NOT_FOUND, "Knowledge template " + id + " not found"));
	}

	public KnowledgeTemplate create(KnowledgeTemplateRequest request) {
		return this.knowledgeTemplateRepository.save(applyRequest(new KnowledgeTemplate(), request));
	}

	public KnowledgeTemplate update(String id, KnowledgeTemplateRequest request) {
		return this.knowledgeTemplateRepository.save(applyRequest(get(id), request));
	}

	private KnowledgeTemplate applyRequest(KnowledgeTemplate template, KnowledgeTemplateRequest request) {
		template.setName(request.name());
		template.setDescription(request.description());
		return template;
	}

	/**
	 * Adds {@code id} as a secondary sort, in the same direction as {@code order}.
	 * <p>
	 * Templates can share the same {@code updatedAt}. Without a unique secondary
	 * key MongoDB may return them in a different order on each query, so one
	 * template could appear on two pages or on none.
	 *
	 * @param pageable the requested page number and size
	 * @param order    the primary sort order
	 * @return the same page number and size, sorted by {@code order} then by {@code id}
	 */
	private Pageable withIdTieBreaker(Pageable pageable, Sort.Order order) {
		Sort sort = Sort.by(order, new Sort.Order(order.getDirection(), "id"));
		return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
	}

	/**
	 * Checks that templates are sorted by {@code updatedAt} and nothing else.
	 *
	 * @param sort the sort requested by the client
	 * @return the {@code updatedAt} order, with its direction
	 * @throws ApiException {@code BAD_REQUEST} if the sort has another property or
	 *                      more than one property
	 */
	private Sort.Order onlyUpdatedAtOrder(Sort sort) {
		if (sort.stream().count() != 1 || sort.getOrderFor(SORTABLE_PROPERTY) == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Sorting is only allowed by updatedAt");
		}
		return sort.getOrderFor(SORTABLE_PROPERTY);
	}
}
