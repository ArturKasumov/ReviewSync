import { createRoot } from 'react-dom/client'
import './styles/base.css'
import '@/shared/i18n'
import { ReviewBoardPage } from '@/pages/review-board'
import { applyTheme, getSavedTheme } from '@/shared/theme/theme'

applyTheme(getSavedTheme())

createRoot(document.getElementById('root')!).render(<ReviewBoardPage />)
