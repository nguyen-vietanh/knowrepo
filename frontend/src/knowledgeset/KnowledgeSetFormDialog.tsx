import { createKnowledgeSet, updateKnowledgeSet, type KnowledgeSetResponse } from '../api/generated'
import NameDescriptionFormDialog, { type NameDescription } from '../common/NameDescriptionFormDialog'

type KnowledgeSetFormDialogProps = {
  templateId?: string
  set?: KnowledgeSetResponse
  onClose: () => void
  onSaved: (saved: KnowledgeSetResponse) => void
  onNotFound: () => void
  onTemplateNotFound?: () => void
}

function saveSet(set: KnowledgeSetResponse | undefined, templateId: string, body: NameDescription) {
  return set
    ? updateKnowledgeSet({ path: { id: set.id }, body })
    : createKnowledgeSet({ path: { templateId }, body })
}

function KnowledgeSetFormDialog({
  templateId = '',
  set,
  onClose,
  onSaved,
  onNotFound,
  onTemplateNotFound = onNotFound,
}: KnowledgeSetFormDialogProps) {
  return (
    <NameDescriptionFormDialog
      title={set ? 'Sửa tập tri thức' : 'Tạo tập tri thức'}
      submitLabel={set ? 'Lưu' : 'Tạo'}
      initial={set}
      notFoundCode={set ? 'SET_NOT_FOUND' : 'TEMPLATE_NOT_FOUND'}
      save={(body) => saveSet(set, templateId, body)}
      onClose={onClose}
      onSaved={onSaved}
      onNotFound={set ? onNotFound : onTemplateNotFound}
    />
  )
}

export default KnowledgeSetFormDialog
