import { useEffect, useRef, useState } from 'react'
import type { CSSProperties, FormEvent } from 'react'
import { createDraw, rankPoints, readActivePlayers, readDraw } from './api'
import type { DrawResult, Player, Rank } from './api'

const colors = ['#e3f386', '#9cd9cb', '#f7ce8d', '#cec3f0']
const ranks = Object.keys(rankPoints) as Rank[]

function savedId() {
  return new URLSearchParams(window.location.search).get('ket-qua')
}

function resultUrl(id: string) {
  const url = new URL(window.location.href)
  url.searchParams.set('ket-qua', id)
  return url.toString()
}

export default function App() {
  const [teamCount, setTeamCount] = useState(4)
  const [teamSize, setTeamSize] = useState(4)
  const [players, setPlayers] = useState<(Player & { key: number })[]>([])
  const [activePlayers, setActivePlayers] = useState<Player[] | null>(null)
  const [rosterLoading, setRosterLoading] = useState(false)
  const [name, setName] = useState('')
  const [rank, setRank] = useState<Rank>('B')
  const [result, setResult] = useState<DrawResult | null>(null)
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(() => !!savedId())
  const [error, setError] = useState('')
  const [shareMessage, setShareMessage] = useState('')
  const [turn, setTurn] = useState(0)
  const nextKey = useRef(0)

  useEffect(() => {
    const id = savedId()
    if (!id) return
    const controller = new AbortController()
    readDraw(id, controller.signal)
      .then((draw) => {
        if (!controller.signal.aborted) setResult(draw)
      })
      .catch((reason: Error) => {
        if (!controller.signal.aborted) setError(reason.message)
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false)
      })
    return () => controller.abort()
  }, [])

  const capacity = teamCount * teamSize
  const playerCount = activePlayers?.length ?? players.length
  const validCapacity = Number.isInteger(teamCount) && Number.isInteger(teamSize)
    && teamCount >= 2 && teamCount <= 16 && teamSize >= 1 && teamSize <= 16 && capacity <= 32
  const ready = validCapacity && playerCount === capacity
  const remaining = capacity - playerCount
  const slices = Number.isInteger(teamCount) && teamCount >= 2 && teamCount <= 16 ? teamCount : 4
  const gradient = Array.from({ length: slices }, (_, index) =>
    colors[index % colors.length] + ' ' + (index * 360 / slices) + 'deg ' + ((index + 1) * 360 / slices) + 'deg',
  ).join(', ')

  function addPlayer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!name.trim() || players.length >= 32) return
    const playerName = name.trim()
    if (players.some((player) => player.name.toLowerCase() === playerName.toLowerCase())) {
      setError('Tên người chơi bị trùng: ' + playerName)
      return
    }
    setPlayers([...players, { key: nextKey.current++, name: playerName, rank }])
    setName('')
    setError('')
  }

  async function changeRoster() {
    setError('')
    if (activePlayers) {
      setActivePlayers(null)
      return
    }
    setRosterLoading(true)
    try {
      const roster = await readActivePlayers()
      setActivePlayers(roster)
      if (roster.length >= 8 && roster.length <= 32 && roster.length % 4 === 0) {
        setTeamCount(roster.length / 4)
        setTeamSize(4)
      }
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Không thể tải danh sách người chơi.')
    } finally {
      setRosterLoading(false)
    }
  }

  async function drawTeams() {
    if (!ready || pending || loading || rosterLoading) return
    setPending(true)
    setError('')
    setShareMessage('')
    setTurn((value) => value + 1)
    try {
      const settings = { teamCount, teamSize }
      const draw = await createDraw(activePlayers
        ? { ...settings, useActivePlayers: true }
        : { ...settings, players: players.map(({ name, rank }) => ({ name, rank })) })
      setResult(draw)
      window.history.replaceState(null, '', resultUrl(draw.id))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Không thể chia đội.')
    } finally {
      setPending(false)
    }
  }

  async function shareResult() {
    if (!result) return
    try {
      await navigator.clipboard.writeText(resultUrl(result.id))
      setShareMessage('Đã sao chép liên kết.')
    } catch {
      setShareMessage('Bạn có thể sao chép liên kết trên thanh địa chỉ.')
    }
  }

  return (
    <>
      <header className="site-header">
        <div className="shell header-content">
          <a className="brand" href="/" aria-label="RandomPickerWheel, trang chủ">
            <span className="brand-mark" aria-hidden="true" /> RandomPickerWheel
          </a>
          <span className="header-label">Chia đội thể thao</span>
        </div>
      </header>
      <main className="shell main">
        <div className="intro">
          <h1>Vòng quay chia đội</h1>
          <p>Xếp người chơi vào các đội đủ quân số và cân bằng thực lực theo hạng.</p>
        </div>
        <div className="workspace">
          <section className="panel roster" aria-labelledby="roster-heading">
            <div className="section-top">
              <h2 id="roster-heading">Danh sách người chơi</h2>
              <button className="text-button" type="button" disabled={pending || rosterLoading} onClick={changeRoster}>
                {rosterLoading ? 'Đang tải danh sách…' : activePlayers ? 'Nhập danh sách riêng' : 'Dùng danh sách đã lưu'}
              </button>
            </div>
            {!activePlayers && <form className="player-form" onSubmit={addPlayer}>
              <label>Tên người chơi
                <input value={name} onChange={(event) => setName(event.target.value)} maxLength={80} required placeholder="Nhập tên" />
              </label>
              <label>Hạng
                <select value={rank} onChange={(event) => setRank(event.target.value as Rank)}>
                  {ranks.map((option) =>
                    <option key={option} value={option}>{option === 'C2' ? 'C2 · Chuyền hai' : option}</option>,
                  )}
                </select>
              </label>
              <button className="button secondary" disabled={players.length >= 32 || !name.trim()}>Thêm</button>
            </form>}
            {activePlayers?.length ? (
              <ul className="player-list">
                {activePlayers.map((player, index) => (
                  <li key={index}>
                    <span className={'rank rank-' + player.rank}>{player.rank}</span>
                    <span className="player-name">{player.name}</span>
                    {player.fixedTeamNumber != null && <span>Đội {player.fixedTeamNumber}</span>}
                  </li>
                ))}
              </ul>
            ) : !activePlayers && players.length ? (
              <ul className="player-list">
                {players.map((player) => (
                  <li key={player.key}>
                    <span className={'rank rank-' + player.rank}>{player.rank}</span>
                    <span className="player-name">{player.name}</span>
                    <select aria-label={'Hạng của ' + player.name} value={player.rank} onChange={(event) => {
                      const nextRank = event.target.value as Rank
                      setPlayers((current) => current.map((entry) => entry.key === player.key ? { ...entry, rank: nextRank } : entry))
                    }}>
                      {ranks.map((option) => <option key={option}>{option}</option>)}
                    </select>
                    <button type="button" className="remove" aria-label={'Xóa ' + player.name}
                      onClick={() => setPlayers(players.filter((entry) => entry.key !== player.key))}>×</button>
                  </li>
                ))}
              </ul>
            ) : (
              <div className="empty">
                <span className="empty-mark" aria-hidden="true">+</span>
                <strong>Chưa có người chơi</strong>
                <p>{activePlayers ? 'Danh sách đã lưu chưa có người tham gia.' : 'Nhập tên và hạng hoặc dùng danh sách đã lưu.'}</p>
              </div>
            )}
            <div className="roster-footer">
              <p className="count"><strong>{playerCount}</strong> người đăng ký</p>
              {validCapacity && (
                <progress value={Math.min(playerCount, capacity)} max={capacity}
                  aria-label="Số người đã đăng ký" />
              )}
            </div>
          </section>
          <section className="panel wheel-panel" aria-labelledby="wheel-heading">
            <h2 id="wheel-heading">Cấu hình chia đội</h2>
            <div className="settings">
              <label>Số đội
                <input type="number" min="2" max="16" value={teamCount || ''} onChange={(event) => setTeamCount(Number(event.target.value))} />
              </label>
              <label>Người mỗi đội
                <input type="number" min="1" max="16" value={teamSize || ''} onChange={(event) => setTeamSize(Number(event.target.value))} />
              </label>
            </div>
            <div className="wheel-stage" aria-hidden="true">
              <div className="wheel-frame">
                <div className="pointer" />
                <div className="wheel" style={{ '--slices': gradient, '--angle': (turn * 1095) + 'deg' } as CSSProperties}>
                  {Array.from({ length: slices }, (_, index) => (
                    <span key={index} className="slice-number"
                      style={{ '--position': ((index + 0.5) * 360 / slices) + 'deg' } as CSSProperties}>
                      {index + 1}
                    </span>
                  ))}
                  <span className="wheel-hub" />
                </div>
              </div>
            </div>
            <p className={ready ? 'capacity capacity-ready' : 'capacity'} aria-live="polite">
              {!validCapacity ? 'Cần 2–16 đội, 1–16 người mỗi đội và tối đa 32 người.'
                : ready ? `Đủ ${capacity} người để chia đội.`
                : activePlayers ? `Chọn cấu hình có tổng cộng ${playerCount} người.`
                : remaining > 0 ? `Cần thêm ${remaining} người để đủ ${capacity}.`
                : `Bỏ bớt ${-remaining} người để còn ${capacity}.`}
            </p>
            <button className="button primary" type="button" disabled={!ready || pending || loading || rosterLoading} onClick={drawTeams}>
              {pending ? 'Đang chia đội…' : 'Quay chia đội'}
            </button>
            <div className="rank-key">
              <span>Điểm theo hạng</span>
              {ranks.map((item) => (
                <span className={'rank rank-' + item} key={item}>{item} · {rankPoints[item]}</span>
              ))}
            </div>
            <p className="capacity">Mỗi đội cần ít nhất một người hạng A và tối đa 12 điểm. C2 là hạng chuyền hai.</p>
          </section>
        </div>
        {loading && <p className="notice loading" role="status">Đang mở kết quả đã lưu…</p>}
        {error && <p className="notice" role="alert">{error}</p>}
        {result && (
          <section className="results" aria-labelledby="results-heading">
            <div className="section-top">
              <div>
                <h2 id="results-heading">Kết quả đã lưu</h2>
                <p>Đội cao nhất và thấp nhất chênh nhau {result.scoreGap} điểm.</p>
              </div>
              <button type="button" className="button secondary" onClick={shareResult}>Sao chép liên kết</button>
            </div>
            <p className="share-status" role="status">{shareMessage}</p>
            <div className="team-grid">
              {result.teams.map((team) => (
                <article className="panel team" key={team.number}>
                  <div className="section-top">
                    <h3>Đội {team.number}</h3><strong className="team-score">{team.score} điểm</strong>
                  </div>
                  <ul>
                    {team.players.map((player, index) =>
                      <li key={index}><span className={'rank rank-' + player.rank}>{player.rank}</span>{player.name}</li>,
                    )}
                  </ul>
                </article>
              ))}
            </div>
          </section>
        )}
      </main>
    </>
  )
}
