export const rankPoints = { A: 4, B: 3, C2: 3, C: 2 } as const
export type Rank = keyof typeof rankPoints
export type Player = {
  name: string
  rank: Rank
  position?: 'SETTER' | 'OTHER'
  fixedTeamNumber?: number
}
type DrawSettings = { teamCount: number; teamSize: number }
export type DrawInput = DrawSettings & { players: Player[] }
export type DrawResult = {
  id: string
  createdAt: string
  scoreGap: number
  teams: { number: number; score: number; players: Player[] }[]
}

export type RevealPlayer = Pick<Player, 'name' | 'rank'>
export type RevealProgress = { teamNumber: number | null; availableRanks: Rank[] }
export type RevealSession = {
  id: string
  teamCount: number
  teamSize: number
  players: RevealPlayer[]
  progress: RevealProgress
}
export type RevealSelection = { selectionId: string; teamNumber: number; player: RevealPlayer }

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

function post<T>(path: string, body: object) {
  return request<T>(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
}

export function createDraw(input: DrawInput) {
  return post<DrawResult>('/api/draws', input)
}

export function readDraw(id: string, signal?: AbortSignal) {
  return request<DrawResult>('/api/draws/' + encodeURIComponent(id), { signal })
}

export function startReveal(pin: string) {
  return post<RevealSession>('/api/reveals', { pin })
}

export function nextReveal(id: string, rank: Rank) {
  return post<RevealSelection>('/api/reveals/' + encodeURIComponent(id) + '/next', { rank })
}

export function confirmReveal(id: string, name: string, selectionId?: string) {
  return post<RevealProgress>('/api/reveals/' + encodeURIComponent(id) + '/confirm', { name, selectionId })
}

export function cancelReveal(id: string, selectionId: string) {
  return post<RevealProgress>('/api/reveals/' + encodeURIComponent(id) + '/cancel', { selectionId })
}
