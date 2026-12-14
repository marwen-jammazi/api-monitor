export interface TokenResponse {
  token: string
  expiresInSeconds: number
}

export interface Monitor {
  id: number
  name: string
  url: string
  intervalSeconds: number
  active: boolean
  createdAt: string
  alertEmail: string | null
  alertWebhookUrl: string | null
}   