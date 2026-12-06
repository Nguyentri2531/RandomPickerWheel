export const rankPoints = { A: 4, B: 3, C2: 3, C: 2 } as const
export type Rank = keyof typeof rankPoints
export type Player = {
  name: string
  rank: Rank
  position?: 'SETTER' | 'OTHER'
  fixedTeamNumber?: number
}
type DrawSettings = { teamCount: number; teamSize: number }
export type DrawInput = DrawSettings & ({ players: Player[] } | { useActivePlayers: true })
type ResultPlayer = Omit<Player, 'rank'> & { rank: Rank | 'S' | 'D' }
export type DrawResult = {
  id: string
  createdAt: string
  scoreGap: number
  teams: { number: number; score: number; players: ResultPlayer[] }[]
}

const origin = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')

async function request<T>(path: string, init?: RequestInit): Promise<T> {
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
  return request<DrawResult>('/api/draws', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
}

export function readDraw(id: string, signal?: AbortSignal) {
  return request<DrawResult>('/api/draws/' + encodeURIComponent(id), { signal })
}

export function readActivePlayers() {
  return request<Player[]>('/api/draws/active-players')
}
