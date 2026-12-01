import assert from 'node:assert/strict'

const origin = new URL(process.argv[2] ?? '')
assert(['http:', 'https:'].includes(origin.protocol), 'Cần URL HTTP hoặc HTTPS')

const endpoint = (path) => new URL(path, origin)
const health = await fetch(endpoint('/actuator/health'), { signal: AbortSignal.timeout(120_000) })
assert(health.ok, `Kiểm tra tình trạng không đạt: ${health.status}`)
assert.equal((await health.json()).status, 'UP')

const ranks = ['D', 'C', 'B', 'A', 'S']
const players = Array.from({ length: 16 }, (_, index) => ({
  name: `Người thử ${index + 1}`,
  rank: ranks[index % ranks.length],
}))
const created = await fetch(endpoint('/api/draws'), {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ teamCount: 4, teamSize: 4, players }),
})
assert.equal(created.status, 201, await created.clone().text())
const result = await created.json()
assert.equal(result.teams.length, 4)
for (const team of result.teams) {
  assert.equal(team.players.length, 4)
  assert.equal(team.score, team.players.reduce((score, player) => score + ranks.indexOf(player.rank) + 1, 0))
}
assert.deepEqual(result.teams.flatMap((team) => team.players.map((player) => player.name)).sort(),
  players.map((player) => player.name).sort())
assert.equal(result.scoreGap, 1)
const reopened = await fetch(endpoint(`/api/draws/${result.id}`))
assert.equal(reopened.status, 200)
assert.deepEqual(await reopened.json(), result)
console.log('Đã xác minh API, cách chia 16 người và khả năng mở lại kết quả.')
