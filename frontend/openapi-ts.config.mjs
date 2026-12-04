export default {
  input: 'http://localhost:8080/api/docs/openapi',
  output: 'src/api/generated',
  plugins: [{ name: '@hey-api/client-axios', baseUrl: false }, '@hey-api/typescript', '@hey-api/sdk'],
}
