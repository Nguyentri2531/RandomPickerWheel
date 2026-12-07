import { afterEach, describe, expect, it, vi } from 'vitest'
import { cancelReveal, confirmReveal, createDraw, nextReveal, readDraw, startReveal } from './api'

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
        { name: 'An', rank: 'A' }, { name: 'Chi', rank: 'A' },
      ],
    } as const
    const request = { ...input, players: [...input.players] }

    await expect(createDraw(request)).resolves.toEqual(draw)
    expect(fetch).toHaveBeenCalledWith('/api/draws', {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(request),
    })
  })

  it('starts a protected reveal and confirms a player from the requested rank', async () => {
    const player = { name: 'An', rank: 'A' }
    const progress = { teamNumber: 1, availableRanks: ['A', 'B'] }
    const start = { id: draw.id, teamCount: 6, teamSize: 4, players: [player], progress }
    const selection = { selectionId: '9557b88c-0551-410a-a849-f6ff7c35c520', teamNumber: 1, player }
    const nextProgress = { teamNumber: 1, availableRanks: ['B'] }
    const fetch = vi.fn()
      .mockResolvedValueOnce(Response.json(start))
      .mockResolvedValueOnce(Response.json(selection))
      .mockResolvedValueOnce(Response.json(nextProgress))
    vi.stubGlobal('fetch', fetch)

    await expect(startReveal('1234')).resolves.toEqual(start)
    expect(fetch).toHaveBeenNthCalledWith(1, '/api/reveals', expect.objectContaining({
      method: 'POST', body: JSON.stringify({ pin: '1234' }),
    }))
    await expect(nextReveal(start.id, 'A')).resolves.toEqual(selection)
    expect(fetch).toHaveBeenNthCalledWith(2, '/api/reveals/' + start.id + '/next', expect.objectContaining({
      method: 'POST', body: JSON.stringify({ rank: 'A' }),
    }))
    await expect(confirmReveal(start.id, player.name, selection.selectionId)).resolves.toEqual(nextProgress)
    expect(fetch).toHaveBeenNthCalledWith(3, '/api/reveals/' + start.id + '/confirm', expect.objectContaining({
      method: 'POST', body: JSON.stringify({ name: 'An', selectionId: selection.selectionId }),
    }))
  })

  it('cancels a pending reveal by selection id', async () => {
    const progress = { teamNumber: 1, availableRanks: ['A', 'B'] }
    const fetch = vi.fn().mockResolvedValue(Response.json(progress))
    vi.stubGlobal('fetch', fetch)

    await expect(cancelReveal(draw.id, 'pending-selection')).resolves.toEqual(progress)
    expect(fetch).toHaveBeenCalledWith('/api/reveals/' + draw.id + '/cancel', expect.objectContaining({
      method: 'POST', body: JSON.stringify({ selectionId: 'pending-selection' }),
    }))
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
