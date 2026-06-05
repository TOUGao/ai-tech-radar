import express from 'express'
import cors from 'cors'
import { initRoutes } from './routes.js'
import { startScheduler } from './scheduler.js'

const app = express()
const PORT = process.env.PORT || 8080

app.use(cors())
app.use(express.json())

initRoutes(app)

app.listen(PORT, () => {
  console.log(`AI Tech Radar backend running on http://localhost:${PORT}`)
  console.log(`API base: http://localhost:${PORT}/api/v1`)
  startScheduler()
})
