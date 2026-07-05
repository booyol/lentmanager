import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 프로덕션에서는 Ktor가 이 빌드 결과(dist/)를 같은 오리진에서 서빙하므로 /api 상대경로면 충분하다.
// 로컬 개발(npm run dev)에서는 Vite dev 서버가 별도 포트이므로 /api를 로컬 서버로 프록시한다.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
