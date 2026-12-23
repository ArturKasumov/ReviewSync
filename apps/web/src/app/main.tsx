import { createRoot } from 'react-dom/client'
import './styles/base.css'
import '@/shared/i18n'
import { ReviewBoardPage } from '@/pages/review-board'

createRoot(document.getElementById('root')!).render(<ReviewBoardPage />)
