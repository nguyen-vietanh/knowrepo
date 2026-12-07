package com.knowrepo.knowledgeset;

import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.knowrepo.error.ApiException;
import com.knowrepo.error.ErrorCode;
import com.knowrepo.knowledgerecord.KnowledgeRecordRepository;
import com.knowrepo.knowledgetemplate.KnowledgeTemplateRepository;
import com.knowrepo.listing.SearchTextNormalizer;
import com.knowrepo.listing.UpdatedAtSort;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class KnowledgeSetService {

	KnowledgeSetRepository knowledgeSetRepository;
	KnowledgeTemplateRepository knowledgeTemplateRepository;
	KnowledgeRecordRepository knowledgeRecordRepository;
	VectorStore vectorStore;

	/**
	 * Lists one page of the sets of a template, optionally filtered by name.
	 * <p>
	 * The query is matched ignoring accents and case. A {@code null} or blank
	 * query lists every set of the template.
	 *
	 * @param templateId the template whose sets are listed
	 * @param query      text to search for in the set name, or {@code null}
	 * @param pageable   page number, page size and sort; the sort must be by
	 *                   {@code updatedAt} only
	 * @return the requested page, ordered by {@code updatedAt} then by {@code id}
	 * @throws ApiException {@code BAD_REQUEST} if the sort is not by {@code updatedAt} only,
	 *                      {@code TEMPLATE_NOT_FOUND} if the template does not exist
	 */
	public Page<KnowledgeSet> search(String templateId, String query, Pageable pageable) {
		Pageable stablePageable = UpdatedAtSort.toStablePageable(pageable);
		requireTemplate(templateId);
		if (query == null || query.isBlank()) {
			return this.knowledgeSetRepository.findByTemplateId(templateId, stablePageable);
		}
		return this.knowledgeSetRepository.findByTemplateIdAndSearchTextRegex(
			templateId,
			SearchTextNormalizer.toLiteralPattern(query),
			stablePageable);
	}

	public KnowledgeSet get(String id) {
		return this.knowledgeSetRepository.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.SET_NOT_FOUND, "Knowledge set " + id + " not found"));
	}

	/**
	 * Creates a set with an empty schema and no content template inside a template.
	 *
	 * @param templateId the template the set belongs to
	 * @param request    name and description of the set
	 * @return the saved set
	 * @throws ApiException {@code TEMPLATE_NOT_FOUND} if the template does not exist
	 */
	public KnowledgeSet create(String templateId, KnowledgeSetRequest request) {
		requireTemplate(templateId);
		KnowledgeSet set = new KnowledgeSet();
		set.setTemplateId(templateId);
		return this.knowledgeSetRepository.save(applyRequest(set, request));
	}

	/**
	 * Changes the name and description of a set and keeps its schema, content
	 * template and template.
	 *
	 * @param id      the set id
	 * @param request the new name and description
	 * @return the saved set
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 */
	public KnowledgeSet update(String id, KnowledgeSetRequest request) {
		return this.knowledgeSetRepository.save(applyRequest(get(id), request));
	}

	/**
	 * Deletes a set together with its records and Qdrant points.
	 * <p>
	 * The set is deleted last, so if the server stops halfway the set is still
	 * there and the client can simply retry. Every step can be repeated safely.
	 *
	 * @param id the set id
	 * @throws ApiException {@code SET_NOT_FOUND} if the set does not exist
	 */
	public void delete(String id) {
		get(id);
		this.vectorStore.delete(new FilterExpressionBuilder().eq("setId", id).build());
		this.knowledgeRecordRepository.deleteBySetId(id);
		this.knowledgeSetRepository.deleteById(id);
	}

	private void requireTemplate(String templateId) {
		if (!this.knowledgeTemplateRepository.existsById(templateId)) {
			throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.TEMPLATE_NOT_FOUND, "Knowledge template " + templateId + " not found");
		}
	}

	private KnowledgeSet applyRequest(KnowledgeSet set, KnowledgeSetRequest request) {
		set.setName(request.name());
		set.setDescription(request.description());
		return set;
	}
}
