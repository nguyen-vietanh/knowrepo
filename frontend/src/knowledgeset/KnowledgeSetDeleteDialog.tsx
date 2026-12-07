import { deleteKnowledgeSet, type KnowledgeSetResponse } from '../api/generated'
import ConfirmDeleteDialog from '../common/ConfirmDeleteDialog'

type KnowledgeSetDeleteDialogProps = {
  set: KnowledgeSetResponse
  onClose: () => void
  onDeleted: () => void
}

function KnowledgeSetDeleteDialog({ set, onClose, onDeleted }: KnowledgeSetDeleteDialogProps) {
  return (
    <ConfirmDeleteDialog
      title={`Xoá tập “${set.name}”?`}
      warning="Mọi bản ghi trong tập này cũng sẽ bị xoá. Không thể hoàn tác."
      notFoundCode="SET_NOT_FOUND"
      remove={() => deleteKnowledgeSet({ path: { id: set.id } })}
      onClose={onClose}
      onDeleted={onDeleted}
    />
  )
}

export default KnowledgeSetDeleteDialog
