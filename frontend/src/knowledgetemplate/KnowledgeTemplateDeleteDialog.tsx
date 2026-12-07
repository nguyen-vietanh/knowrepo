import { deleteKnowledgeTemplate, type KnowledgeTemplateResponse } from '../api/generated'
import ConfirmDeleteDialog from '../common/ConfirmDeleteDialog'

type KnowledgeTemplateDeleteDialogProps = {
  template: KnowledgeTemplateResponse
  onClose: () => void
  onDeleted: () => void
}

function KnowledgeTemplateDeleteDialog({ template, onClose, onDeleted }: KnowledgeTemplateDeleteDialogProps) {
  return (
    <ConfirmDeleteDialog
      title={`Xoá mẫu “${template.name}”?`}
      warning="Mọi tập tri thức và bản ghi trong mẫu này cũng sẽ bị xoá. Không thể hoàn tác."
      notFoundCode="TEMPLATE_NOT_FOUND"
      remove={() => deleteKnowledgeTemplate({ path: { id: template.id } })}
      onClose={onClose}
      onDeleted={onDeleted}
    />
  )
}

export default KnowledgeTemplateDeleteDialog
