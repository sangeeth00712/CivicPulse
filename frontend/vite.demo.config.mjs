const backend = { target: 'http://127.0.0.1:8080', changeOrigin: true }
export default {
  preview: {
    host: 'localhost',
    port: 5173,
    strictPort: true,
    proxy: { '/api': { ...backend }, '/actuator': { ...backend } }
  }
}
