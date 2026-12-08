import { deleteKnowledgeRecord, type KnowledgeRecordResponse } from '../api/generated'
import ConfirmDeleteDialog from '../common/ConfirmDeleteDialog'

type KnowledgeRecordDeleteDialogProps = {
  record: KnowledgeRecordResponse
  onClose: () => void
  onDeleted: () => void
}

function KnowledgeRecordDeleteDialog({ record, onClose, onDeleted }: KnowledgeRecordDeleteDialogProps) {
  return (
    <ConfirmDeleteDialog
      title="Xoá bản ghi?"
      warning="Dữ liệu và embedding của bản ghi sẽ bị xoá. Không thể hoàn tác."
      notFoundCode="RECORD_NOT_FOUND"
      remove={() => deleteKnowledgeRecord({ path: { id: record.id } })}
      onClose={onClose}
      onDeleted={onDeleted}
    />
  )
}

export default KnowledgeRecordDeleteDialog
