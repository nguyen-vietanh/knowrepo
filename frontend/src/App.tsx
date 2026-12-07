import { Navigate, Route, Routes } from 'react-router-dom'
import KnowledgeTemplateListPage from './knowledgetemplate/KnowledgeTemplateListPage'
import AppLayout from './layout/AppLayout'
import NotFoundPage from './layout/NotFoundPage'

function App() {
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route index element={<Navigate to="/templates" replace />} />
        <Route path="templates" element={<KnowledgeTemplateListPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}

export default App
