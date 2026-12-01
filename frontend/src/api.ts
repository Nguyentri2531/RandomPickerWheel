export const rankPoints = { S: 5, A: 4, B: 3, C: 2, D: 1 } as const
export type Rank = keyof typeof rankPoints
export type Player = { name: string; rank: Rank }
export type DrawInput = { teamCount: number; teamSize: number; players: Player[] }
export type DrawResult = {
  id: string
  createdAt: string
  scoreGap: number
  teams: { number: number; score: number; players: Player[] }[]
}

const origin = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')

async function request(path: string, init?: RequestInit): Promise<DrawResult> {
  let response: Response
  try {
    response = await fetch(origin + path, init)
  } catch {
    throw new Error('Chưa kết nối được với máy chủ. Hãy thử lại.')
  }
  if (!response.ok) {
    const error = await response.json().catch(() => null)
    throw new Error(error?.detail ?? 'Không thể xử lý yêu cầu. Hãy thử lại.')
  }
  return response.json()
}

export function createDraw(input: DrawInput) {
  return request('/api/draws', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
}

export function readDraw(id: string, signal?: AbortSignal) {
  return request('/api/draws/' + encodeURIComponent(id), { signal })
}
