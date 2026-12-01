import { afterEach, describe, expect, it, vi } from 'vitest'
import { createDraw, readDraw } from './api'

const draw = {
  id: '68abf7e2-b987-474d-af1b-885bf55c3975',
  createdAt: '2026-12-01T08:00:00Z',
  scoreGap: 0,
  teams: [],
}

afterEach(() => vi.unstubAllGlobals())

describe('draw API', () => {
  it('submits the current roster and team settings as JSON', async () => {
    const fetch = vi.fn().mockResolvedValue(Response.json(draw, { status: 201 }))
    vi.stubGlobal('fetch', fetch)
    const input = {
      teamCount: 2, teamSize: 1, players: [
        { name: 'An', rank: 'B' }, { name: 'Chi', rank: 'B' },
      ],
    } as const
    const request = { ...input, players: [...input.players] }

    await expect(createDraw(request)).resolves.toEqual(draw)
    expect(fetch).toHaveBeenCalledWith('/api/draws', {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(request),
    })
  })

  it('reads a saved result by its identifier', async () => {
    const fetch = vi.fn().mockResolvedValue(Response.json(draw))
    vi.stubGlobal('fetch', fetch)

    await expect(readDraw(draw.id)).resolves.toEqual(draw)
    expect(fetch).toHaveBeenCalledWith('/api/draws/' + draw.id, { signal: undefined })
  })

  it('displays the message returned by the API', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      Response.json({ detail: 'Không tìm thấy kết quả chia đội.' }, { status: 404 }),
    ))

    await expect(readDraw(draw.id)).rejects.toThrow('Không tìm thấy kết quả chia đội.')
  })
})
