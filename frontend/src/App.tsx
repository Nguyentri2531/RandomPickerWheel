import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import type { FormEvent, KeyboardEvent } from 'react'
import { cancelReveal, confirmReveal, nextReveal, rankPoints, startReveal } from './api'
import type { Rank, RevealPlayer, RevealSelection, RevealSession } from './api'
import Wheel, { sliceCenterAngle, spinTurnMs, wheelLanding } from './Wheel'

const ranks = Object.keys(rankPoints) as Rank[]

type Tab = 'entries' | 'results'
type PickedPlayer = { player: RevealPlayer; teamNumber?: number; selectionId?: string }

export default function App() {
  const [players, setPlayers] = useState<RevealPlayer[]>([])
  const [manualResults, setManualResults] = useState<PickedPlayer[]>([])
  const [name, setName] = useState('')
  const [rank, setRank] = useState<Rank>('B')
  const [session, setSession] = useState<RevealSession | null>(null)
  const [selectedRank, setSelectedRank] = useState<Rank>('A')
  const [revealed, setRevealed] = useState<Pick<RevealSelection, 'player' | 'teamNumber'>[]>([])
  const [selection, setSelection] = useState<PickedPlayer | null>(null)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')
  const [angle, setAngle] = useState(0)
  const [busy, setBusy] = useState(false)
  const [showPin, setShowPin] = useState(false)
  const [pin, setPin] = useState('')
  const [pinError, setPinError] = useState('')
  const [unlocking, setUnlocking] = useState(false)
  const [tab, setTab] = useState<Tab>('entries')
  const [collapsed, setCollapsed] = useState(false)
  const wheel = useRef<SVGSVGElement>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const entriesTab = useRef<HTMLButtonElement>(null)
  const resultsTab = useRef<HTMLButtonElement>(null)
  const inFlight = useRef(false)

  const results = session ? revealed : manualResults
  const activeTeam = session?.progress.teamNumber
  const remainingPlayers = useMemo(() => session
    ? session.players.filter((player) => !revealed.some((entry) => entry.player.name === player.name))
    : players, [players, revealed, session])
  const wheelPlayers = useMemo(() => session
    ? remainingPlayers.filter((player) => player.rank === selectedRank)
    : remainingPlayers, [remainingPlayers, selectedRank, session])
  const lastPlayer = !session && manualResults.length > 0 && players.length === 1 ? players[0] : null

  useEffect(() => {
    if ((selection || notice) && !dialog.current?.open) dialog.current?.showModal()
    if (!selection && !notice && dialog.current?.open) dialog.current.close()
  }, [selection, notice])

  function addPlayer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const playerName = name.trim()
    if (!playerName || players.length >= 32 || busy || selection) return
    if (players.some((player) => player.name.toLowerCase() === playerName.toLowerCase())) {
      setError('Tên người chơi bị trùng: ' + playerName)
      return
    }
    setPlayers([...players, { name: playerName, rank }])
    setName('')
    setError('')
    setAngle(0)
  }

  async function unlock(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (unlocking || inFlight.current || selection) return
    setPinError('')
    setUnlocking(true)
    try {
      const started = await startReveal(pin.trim())
      setSession(started)
      setSelectedRank(started.progress.availableRanks[0] ?? 'A')
      setRevealed([])
      setPin('')
      setShowPin(false)
      setAngle(0)
      setTab('entries')
      setCollapsed(false)
      setError('')
    } catch (reason) {
      setPinError(reason instanceof Error ? reason.message : 'Không thể mở danh sách đã lưu.')
    } finally {
      setUnlocking(false)
    }
  }

  const spinWheel = useCallback(async () => {
    if (inFlight.current || selection || notice || unlocking) return
    if (!session && wheelPlayers.length < 2) {
      setNotice('Cần ít nhất hai người chơi để bắt đầu quay.')
      return
    }
    if (session && !session.progress.availableRanks.includes(selectedRank)) {
      setNotice('Hãy chọn một hạng còn suất trong đội hiện tại.')
      return
    }

    inFlight.current = true
    setBusy(true)
    setError('')
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)')
    const rotate = (degrees: number) => ({ transform: 'rotate(' + degrees + 'deg)' })
    const spin = motion.matches ? undefined : wheel.current?.animate?.(
      [rotate(angle), rotate(angle + 360)], { duration: spinTurnMs, iterations: Infinity },
    )
    let landing: Animation | undefined
    const stopForReducedMotion = () => {
      if (motion.matches) {
        spin?.cancel()
        landing?.cancel()
      }
    }
    motion.addEventListener('change', stopForReducedMotion)
    try {
      const picked = session
        ? await nextReveal(session.id, selectedRank)
        : { player: wheelPlayers[Math.floor(Math.random() * wheelPlayers.length)] }
      const index = wheelPlayers.findIndex((player) => player.name === picked.player.name)
      if (index === -1) throw new Error('Danh sách đã thay đổi. Hãy tải lại trang.')
      const target = -sliceCenterAngle(index, wheelPlayers.length)
      if (spin && !motion.matches && spin.playState !== 'idle') {
        const elapsed = typeof spin.currentTime === 'number' ? spin.currentTime : 0
        const current = angle + elapsed * 360 / spinTurnMs
        const stop = wheelLanding(current, target)
        landing = wheel.current?.animate?.([rotate(current), rotate(stop.angle)], {
          duration: stop.duration,
          easing: 'cubic-bezier(.333333,.666667,.666667,1)',
          fill: 'forwards',
        })
        spin.cancel()
        await landing?.finished.catch(() => undefined)
      }
      setAngle(target)
      setSelection(picked)
    } catch (reason) {
      setNotice(reason instanceof Error ? reason.message : 'Không thể quay. Hãy thử lại.')
    } finally {
      motion.removeEventListener('change', stopForReducedMotion)
      spin?.cancel()
      landing?.cancel()
      setBusy(false)
      inFlight.current = false
    }
  }, [angle, notice, selectedRank, selection, session, unlocking, wheelPlayers])

  useEffect(() => {
    function keyDown(event: globalThis.KeyboardEvent) {
      if (event.target instanceof HTMLElement && event.target.closest('form, dialog')) return
      if (!event.repeat && (event.ctrlKey || event.metaKey) && event.key === 'Enter') {
        event.preventDefault()
        void spinWheel()
      }
    }
    window.addEventListener('keydown', keyDown)
    return () => window.removeEventListener('keydown', keyDown)
  }, [spinWheel])

  async function settleSelection(confirm: boolean) {
    if (inFlight.current || !selection) return
    inFlight.current = true
    setBusy(true)
    setError('')
    try {
      const pickedTeam = selection.teamNumber
      if (!confirm) {
        if (session) {
          if (!selection.selectionId) throw new Error('Backend chưa hỗ trợ hủy lượt quay.')
          await cancelReveal(session.id, selection.selectionId)
        }
      } else if (session && pickedTeam != null) {
        const progress = await confirmReveal(session.id, selection.player.name, selection.selectionId)
        setSession({ ...session, progress })
        setRevealed((current) => [...current, { player: selection.player, teamNumber: pickedTeam }])
        if (!progress.availableRanks.includes(selectedRank)) setSelectedRank(progress.availableRanks[0] ?? 'A')
        if (progress.teamNumber !== pickedTeam) {
          setNotice(progress.teamNumber == null
            ? 'Đã công bố đủ ' + session.teamCount + ' đội.'
            : 'Đội ' + pickedTeam + ' đã đủ ' + session.teamSize + ' người. Tiếp theo là Đội ' + progress.teamNumber + '.')
        }
      } else {
        setPlayers((current) => current.filter((player) => player.name !== selection.player.name))
        setManualResults((current) => [...current, selection])
      }
      setAngle(0)
      setSelection(null)
      if (confirm) {
        setTab('results')
        setCollapsed(false)
      }
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Không thể xử lý lượt quay. Hãy thử lại.')
    } finally {
      setBusy(false)
      inFlight.current = false
    }
  }

  function changeTab(event: KeyboardEvent<HTMLDivElement>) {
    if (!['ArrowLeft', 'ArrowRight', 'Home', 'End'].includes(event.key)) return
    event.preventDefault()
    const next = event.key === 'Home' || (event.key !== 'End' && tab === 'results') ? 'entries' : 'results'
    setTab(next)
    if (next === 'entries') entriesTab.current?.focus()
    else resultsTab.current?.focus()
  }

  return (
    <div className="app-shell">
      <header className="site-header">
        <div className="header-content">
          <a className="brand" href="/" aria-label="RandomPickerWheel, trang chủ">
            <span className="brand-mark" aria-hidden="true" />
            <span>RandomPickerWheel</span>
          </a>
          <h1 className="site-title">{session ? 'Công bố đội hình' : 'Vòng quay chọn người'}</h1>
        </div>
      </header>

      <main className={'stage' + (collapsed ? ' stage-collapsed' : '') + (session ? ' stage-reveal' : '')}>
        <section className="wheel-stage" aria-label={session ? 'Vòng quay công bố đội hình' : 'Vòng quay chọn người'}>
          <Wheel labels={wheelPlayers.map((player) => player.name)} wheel={wheel} angle={angle} busy={busy}
            locked={busy || unlocking || !!selection || !!lastPlayer || activeTeam === null}
            revealMode={!!session} onSpin={spinWheel} />
          <p className="wheel-status" aria-live="polite">
            {busy ? 'Đang xử lý lượt quay…'
              : lastPlayer ? 'Người cuối cùng: ' + lastPlayer.name + ' · Hạng ' + lastPlayer.rank
              : wheelPlayers.length + ' người trên vòng quay'}
          </p>
        </section>

        <aside className={collapsed ? 'side-panel side-panel-collapsed' : 'side-panel'} aria-label="Danh sách và kết quả">
          <button type="button" className="collapse-toggle" aria-expanded={!collapsed}
            aria-label={collapsed ? 'Mở bảng danh sách' : 'Thu gọn bảng danh sách'}
            onClick={() => setCollapsed(!collapsed)}>{collapsed ? '‹' : '›'}</button>
          {!collapsed && (
            <div className="side-card">
              <div className="tablist" role="tablist" aria-label="Danh sách và kết quả" onKeyDown={changeTab}>
                <button ref={entriesTab} id="entries-tab" type="button" role="tab" aria-controls="entries-panel"
                  aria-selected={tab === 'entries'} tabIndex={tab === 'entries' ? 0 : -1} onClick={() => setTab('entries')}>
                  Danh sách <span className="tab-badge">{wheelPlayers.length}</span>
                </button>
                <button ref={resultsTab} id="results-tab" type="button" role="tab" aria-controls="results-panel"
                  aria-selected={tab === 'results'} tabIndex={tab === 'results' ? 0 : -1} onClick={() => setTab('results')}>
                  Kết quả <span className="tab-badge">{results.length}</span>
                </button>
              </div>
              <div className="tabpanel" id="entries-panel" role="tabpanel" aria-labelledby="entries-tab" hidden={tab !== 'entries'}>
                {!session && (
                  <form className="player-form" onSubmit={addPlayer}>
                    <label className="visually-hidden" htmlFor="player-name">Tên người chơi</label>
                    <input id="player-name" value={name} onChange={(event) => setName(event.target.value)}
                      maxLength={80} disabled={busy || !!selection} placeholder="Nhập tên người chơi" required />
                    <label className="visually-hidden" htmlFor="player-rank">Hạng</label>
                    <select id="player-rank" value={rank} disabled={busy || !!selection}
                      onChange={(event) => setRank(event.target.value as Rank)}>
                      {ranks.map((item) => <option value={item} key={item}>{item === 'C2' ? 'C2 · Chuyền hai' : item}</option>)}
                    </select>
                    <button type="submit" className="add-button" disabled={busy || !!selection || !name.trim() || players.length >= 32}>
                      Thêm người
                    </button>
                  </form>
                )}
                {wheelPlayers.length > 0 ? (
                  <ul className="player-list">
                    {wheelPlayers.map((player) => (
                      <li key={player.name}>
                        <span className="player-name">{player.name}</span>
                        {!session && <button type="button" className="remove" aria-label={'Xóa ' + player.name}
                          disabled={busy || !!selection} onClick={() => {
                            setPlayers((current) => current.filter((entry) => entry.name !== player.name))
                            setAngle(0)
                          }}>×</button>}
                      </li>
                    ))}
                  </ul>
                ) : <p className="empty-state">{session ? 'Hạng này không còn người để công bố.' : 'Thêm tên để bắt đầu.'}</p>}
                {error && !selection && <p className="notice" role="alert">{error}</p>}
                <button type="button" className="spin-action-button" onClick={spinWheel}
                  disabled={busy || unlocking || !!lastPlayer || activeTeam === null}>
                  Quay
                </button>
              </div>
              <div className="tabpanel" id="results-panel" role="tabpanel" aria-labelledby="results-tab" hidden={tab !== 'results'}>
                <ol className="player-list">
                  {results.map(({ player }, index) => <li key={index}>{player.name}</li>)}
                </ol>
              </div>
            </div>
          )}
        </aside>
      </main>

      {session && (
        <section className="reveal-controls" aria-label="Điều khiển công bố">
          <div className="reveal-ranks" role="group" aria-label="Chọn hạng người chơi">
            {ranks.map((item) => (
              <button key={item} type="button" className={'rank rank-' + item}
                aria-pressed={selectedRank === item} disabled={busy || !!selection}
                onClick={() => { setSelectedRank(item); setAngle(0) }}>
                {item}
              </button>
            ))}
          </div>
          <p className="wheel-status" aria-live="polite">
            {activeTeam === null ? 'Đã công bố đủ ' + session.teamCount + ' đội.'
              : 'Đội ' + activeTeam + ' · '
                + revealed.filter((entry) => entry.teamNumber === activeTeam).length + '/' + session.teamSize
                + ' người · Hạng còn suất: ' + session.progress.availableRanks.join(', ')}
          </p>
        </section>
      )}

      <footer className="access-footer">
        {!session && <button type="button" className="eye-button" aria-expanded={showPin}
          aria-controls="reveal-access" aria-label={showPin ? 'Ẩn ô nhập mã' : 'Hiện ô nhập mã'}
          onClick={() => { setShowPin(!showPin); setPin(''); setPinError('') }}>
          <svg viewBox="0 0 24 24" width="21" height="21" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="1.6">
            <path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6Z" /><circle cx="12" cy="12" r="2.8" />
          </svg>
        </button>}
        {!session && <form id="reveal-access" className="access-form" hidden={!showPin} onSubmit={unlock}>
          <label htmlFor="reveal-pin">Mã công bố</label>
          <input id="reveal-pin" type="password" inputMode="numeric" maxLength={4} autoComplete="off"
            pattern="[0-9]{4}" value={pin} disabled={unlocking} onChange={(event) => setPin(event.target.value)} required />
          <button type="submit" className="pill-button" disabled={unlocking || busy || !!selection}>Mở</button>
          {pinError && <p className="notice" role="alert">{pinError}</p>}
        </form>}
      </footer>

      <dialog ref={dialog} className="wheel-dialog" aria-labelledby="wheel-dialog-title"
        onCancel={(event) => {
          if (selection) {
            event.preventDefault()
            void settleSelection(false)
          } else {
            setNotice('')
          }
        }}>
        <h2 id="wheel-dialog-title">{selection ? selection.player.name : 'Vòng quay'}</h2>
        {!selection && <p>{notice}</p>}
        {selection && error && <p className="notice" role="alert">{error}</p>}
        {selection
          ? <div className="wheel-dialog-actions">
              <button type="button" className="pill-button" disabled={busy} onClick={() => settleSelection(true)}>Xác nhận</button>
              <button type="button" className="pill-button" disabled={busy} onClick={() => settleSelection(false)}>Hủy</button>
            </div>
          : <button type="button" className="pill-button" onClick={() => setNotice('')}>Đóng</button>}
      </dialog>
    </div>
  )
}
