import { useEffect, useMemo, useRef, useState } from 'react'
import {
  clearSession,
  createWork,
  createAnalysisTask,
  fetchProtectedImage,
  getAnalysisTask,
  listWardrobe,
  listWorks,
  logout,
  readSession,
  requestCode,
  saveSession,
  uploadWardrobe,
  verifyCode,
} from './api'
import { materialSources } from './materialSources'
import { LanguageSelect, useLocale } from './i18n'
import fallbackStage from '../design-demos/assets/face-1.webp'

function Icon({ name, size = 18 }) {
  const paths = {
    image: <><rect x="3" y="3" width="18" height="18" rx="2" /><circle cx="8.5" cy="8.5" r="1.5" /><path d="m21 15-5-5L5 21" /></>,
    hanger: <><path d="M5 20h14" /><path d="M7 20c0-3 2.5-4 5-5.5 2.4-1.5 2.2-3.2.7-4.2-1.3-.9-3-.1-3.4 1.4" /><path d="M12 6.5V4" /></>,
    spark: <><path d="m12 3 1.5 5.5L19 10l-5.5 1.5L12 17l-1.5-5.5L5 10l5.5-1.5L12 3Z" /><path d="m19 16 .6 2.4L22 19l-2.4.6L19 22l-.6-2.4L16 19l2.4-.6L19 16Z" /></>,
    settings: <><circle cx="12" cy="12" r="3" /><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-1.8 1.8-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.6v.2h-2.6V20a1.7 1.7 0 0 0-1-1.6 1.7 1.7 0 0 0-1.9.3l-.1.1-1.8-1.8.1-.1A1.7 1.7 0 0 0 8 15a1.7 1.7 0 0 0-1.6-1H6v-2.6h.4A1.7 1.7 0 0 0 8 10a1.7 1.7 0 0 0-.3-1.9l-.1-.1 1.8-1.8.1.1a1.7 1.7 0 0 0 1.9.3 1.7 1.7 0 0 0 1-1.6v-.2H15V5a1.7 1.7 0 0 0 1 1.6 1.7 1.7 0 0 0 1.9-.3l.1-.1 1.8 1.8-.1.1a1.7 1.7 0 0 0-.3 1.9 1.7 1.7 0 0 0 1.6 1h.2V14h-.2a1.7 1.7 0 0 0-1.6 1Z" /></>,
    plus: <><path d="M12 5v14M5 12h14" /></>,
    upload: <><path d="M12 16V4" /><path d="m7 9 5-5 5 5" /><path d="M5 20h14" /></>,
    arrow: <><path d="M5 12h13" /><path d="m13 6 6 6-6 6" /></>,
    check: <path d="m5 12 4 4L19 6" />,
    close: <><path d="m6 6 12 12M18 6 6 18" /></>,
  }
  return <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden>{paths[name]}</svg>
}

function AuthScreen({ onAuthenticated }) {
  const { t } = useLocale()
  const [email, setEmail] = useState('')
  const [code, setCode] = useState('')
  const [sent, setSent] = useState(false)
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [cooldown, setCooldown] = useState(0)

  useEffect(() => {
    if (!cooldown) return undefined
    const timer = window.setInterval(() => setCooldown((value) => Math.max(0, value - 1)), 1000)
    return () => window.clearInterval(timer)
  }, [cooldown])

  async function handleCode(event) {
    event.preventDefault()
    setBusy(true); setMessage('')
    try {
      const result = await requestCode(email.trim())
      setSent(true); setCooldown(result?.cooldownSeconds || result?.ttlSeconds || 60)
      setMessage(t('auth.sent'))
    } catch (error) { setMessage(error.message) } finally { setBusy(false) }
  }

  async function handleVerify(event) {
    event.preventDefault()
    setBusy(true); setMessage('')
    try {
      const session = await verifyCode(email.trim(), code.trim())
      saveSession(session); onAuthenticated(session)
    } catch (error) { setMessage(error.message) } finally { setBusy(false) }
  }

  return <main className="auth-screen">
    <div className="auth-noise" />
    <LanguageSelect className="auth-language" />
    <div className="auth-mark"><span>FM</span><small>FITMIX / DARKROOM</small></div>
    <section className="auth-card">
      <p className="eyebrow">{t('auth.eyebrow')}</p>
      <h1>{t('auth.title').split('|')[0]}<br /><em>{t('auth.title').split('|')[1]}</em></h1>
      <p className="auth-intro">{t('auth.intro')}</p>
      <form onSubmit={sent ? handleVerify : handleCode}>
        <label>{t('auth.email')}<input type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" required autoComplete="email" /></label>
        {sent && <label>{t('auth.code')}<input className="code-input" inputMode="numeric" maxLength="6" value={code} onChange={(event) => setCode(event.target.value.replace(/\D/g, ''))} placeholder="000000" required autoFocus /></label>}
        <button className="primary-button" disabled={busy || cooldown > 0 && !sent} type="submit">{busy ? t('auth.processing') : sent ? t('auth.enter') : cooldown ? t('auth.resendIn', { seconds: cooldown }) : t('auth.send')}<Icon name="arrow" /></button>
      </form>
      {sent && <button className="text-button" disabled={busy || cooldown > 0} onClick={handleCode}>{t('auth.resend')}</button>}
      {message && <p className="form-message" role="status">{message}</p>}
      <p className="auth-footnote">{t('auth.footnote')}</p>
    </section>
  </main>
}

function App() {
  const [session, setSession] = useState(readSession)
  useEffect(() => {
    const reset = () => setSession(null)
    window.addEventListener('fitmix:session-expired', reset)
    return () => window.removeEventListener('fitmix:session-expired', reset)
  }, [])
  if (!session) return <AuthScreen onAuthenticated={setSession} />
  return <Studio session={session} onLogout={() => { clearSession(); setSession(null) }} />
}

function Studio({ session, onLogout }) {
  const { t, locale } = useLocale()
  const [activeView, setActiveView] = useState('analysis')
  const [file, setFile] = useState(null)
  const [previewUrl, setPreviewUrl] = useState('')
  const [stageImage, setStageImage] = useState(fallbackStage)
  const [task, setTask] = useState(null)
  const [resultImages, setResultImages] = useState({})
  const [wardrobe, setWardrobe] = useState([])
  const [wardrobeImages, setWardrobeImages] = useState({})
  const [works, setWorks] = useState([])
  const [workImages, setWorkImages] = useState({})
  const [loadingWardrobe, setLoadingWardrobe] = useState(false)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [sourcesOpen, setSourcesOpen] = useState(false)
  const inputRef = useRef(null)
  const wardrobeInputRef = useRef(null)

  useEffect(() => {
    if (activeView !== 'wardrobe' && activeView !== 'studio') return
    setLoadingWardrobe(true)
    listWardrobe().then(setWardrobe).catch((error) => setNotice(error.message)).finally(() => setLoadingWardrobe(false))
  }, [activeView])

  useEffect(() => {
    if (activeView !== 'works') return
    listWorks().then(setWorks).catch((error) => setNotice(error.message))
  }, [activeView])

  useEffect(() => {
    let disposed = false
    works.forEach(async (work) => {
      if (workImages[work.id]) return
      try {
        const url = await fetchProtectedImage(work.imageUrl)
        if (!disposed) setWorkImages((current) => ({ ...current, [work.id]: url }))
      } catch (error) {
        if (!disposed) setNotice(error.message)
      }
    })
    return () => { disposed = true }
  }, [works])

  useEffect(() => {
    let disposed = false
    wardrobe.forEach(async (item) => {
      if (wardrobeImages[item.id]) return
      try {
        const url = await fetchProtectedImage(item.originalUrl)
        if (!disposed) setWardrobeImages((current) => ({ ...current, [item.id]: url }))
      } catch (error) {
        if (!disposed) setNotice(error.message)
      }
    })
    return () => { disposed = true }
  }, [wardrobe])

  useEffect(() => {
    if (!task || ['COMPLETED', 'PARTIAL_SUCCESS', 'FAILED'].includes(task.status)) return undefined
    const timer = window.setInterval(async () => {
      try { setTask(await getAnalysisTask(task.id)) } catch (error) { setNotice(error.message) }
    }, 2500)
    return () => window.clearInterval(timer)
  }, [task])

  useEffect(() => {
    if (!task?.results) return
    task.results.filter((item) => item.status === 'COMPLETED' && item.imageUrl && !resultImages[item.type]).forEach(async (item) => {
      try { const url = await fetchProtectedImage(item.imageUrl); setResultImages((current) => ({ ...current, [item.type]: url })) } catch (error) { setNotice(error.message) }
    })
  }, [task, resultImages])

  function selectFile(nextFile) {
    if (!nextFile || !nextFile.type.startsWith('image/')) { setNotice(t('analysis.fileTypes')); return }
    if (previewUrl) URL.revokeObjectURL(previewUrl)
    const nextPreviewUrl = URL.createObjectURL(nextFile)
    setFile(nextFile); setPreviewUrl(nextPreviewUrl); setStageImage(nextPreviewUrl); setTask(null); setResultImages({}); setNotice(t('analysis.loaded'))
  }

  async function startAnalysis() {
    if (!file) return inputRef.current?.click()
    setBusy(true); setNotice(t('analysis.submitted'))
    try { setTask(await createAnalysisTask(file)) } catch (error) { setNotice(error.message) } finally { setBusy(false) }
  }

  async function saveToWardrobe() {
    if (!file) return setNotice(t('analysis.loadGarment'))
    setBusy(true); setNotice(t('analysis.saving'))
    try { await uploadWardrobe(file); setNotice(t('analysis.saved')) } catch (error) { setNotice(error.message) } finally { setBusy(false) }
  }

  async function handleWardrobeUpload(event) {
    const nextFile = event.target.files?.[0]
    if (!nextFile) return
    setBusy(true); setNotice(t('analysis.savingItem'))
    try { const item = await uploadWardrobe(nextFile); setWardrobe((items) => [item, ...items]); setNotice(t('analysis.savedItem')) } catch (error) { setNotice(error.message) } finally { setBusy(false); event.target.value = '' }
  }

  async function handleGenerate(slots, prompt) {
    const form = new FormData()
    form.append('prompt', prompt)
    for (const [role, value] of Object.entries(slots)) {
      if (value?.originalUrl) {
        const response = await fetch(value.originalUrl)
        if (!response.ok) throw new Error(t('studio.unreadable', { role: t(`role.${role}`) }))
        const blob = await response.blob()
        form.append(role.toLowerCase(), blob, value.filename || `${role.toLowerCase()}.png`)
      }
      else if (value?.catalogId) form.append(`${role}Id`, value.catalogId)
      else if (value instanceof File) form.append(role.toLowerCase(), value)
      else if (value instanceof Blob) form.append(role.toLowerCase(), value, `${role.toLowerCase()}.png`)
      else if (value?.file instanceof File) form.append(role.toLowerCase(), value.file)
      else if (value?.blob instanceof Blob) form.append(role.toLowerCase(), value.blob, `${role.toLowerCase()}.png`)
    }
    setBusy(true); setNotice(t('studio.generatingNotice'))
    try {
      const work = await createWork(form)
      setWorks((current) => [work, ...current])
      setActiveView('works')
      setNotice(t('studio.generated'))
    } catch (error) { setNotice(error.message) } finally { setBusy(false) }
  }

  const statusLabel = task ? ({ PENDING: t('analysis.queue'), PROCESSING: t('analysis.running'), COMPLETED: t('analysis.done'), PARTIAL_SUCCESS: t('analysis.partial'), FAILED: t('analysis.failed') }[task.status] || task.status) : t('analysis.waiting')
  const completedCount = task?.results?.filter((item) => item.status === 'COMPLETED').length || 0

  return <div className={`app-shell app-view-${activeView}`}>
    <div className="stage"><img className="stage-image" src={previewUrl || stageImage || fallbackStage} alt={t('analysis.source')} /></div>
    <header className="topbar"><div className="brand"><span>FitMix</span><small>{t('brand.darkroom')}</small></div><nav className="top-nav" aria-label={t('nav.main')}><button className={activeView === 'analysis' ? 'active' : ''} onClick={() => setActiveView('analysis')}>{t('nav.analysis')}</button><button className={activeView === 'studio' ? 'active' : ''} onClick={() => setActiveView('studio')}>{t('nav.studio')}</button><button className={activeView === 'wardrobe' ? 'active' : ''} onClick={() => setActiveView('wardrobe')}>{t('nav.wardrobe')}</button><button className={activeView === 'works' ? 'active' : ''} onClick={() => setActiveView('works')}>{t('nav.works')}</button></nav><div className="top-status"><span className="model-status-label">{t('status.model')}</span><b className="model-status-value">● {t('status.connected')}</b><LanguageSelect className="top-language" /><button className="profile-exit" onClick={async () => { await logout(); onLogout() }} aria-label={t('action.logout')}>{t('action.logout')}</button></div></header>
    <div className="workspace">
      <aside className="rail" aria-label={t('nav.main')}>
        <button className="rail-button rail-origin active" onClick={() => setActiveView('analysis')} aria-label={t('nav.original')}>◉</button>
        <div className="rail-line" />
        <button className={activeView === 'analysis' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('analysis')} aria-label={t('nav.analysis')}>01</button>
        <button className={activeView === 'studio' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('studio')} aria-label={t('nav.studio')}>02</button>
        <button className={activeView === 'wardrobe' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('wardrobe')} aria-label={t('nav.wardrobe')}>03</button>
        <button className={activeView === 'works' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('works')} aria-label={t('nav.works')}>04</button>
        <label className="rail-label">{t('nav.breakdown')}</label>
      </aside>
      <div className="view-layer">{activeView === 'studio' ? <StudioView wardrobe={wardrobe} images={wardrobeImages} busy={busy} onGenerate={handleGenerate} onOpenSources={() => setSourcesOpen(true)} onStageImage={setStageImage} /> : activeView === 'analysis' ? <>
        <main className="analysis-view">
          <input ref={inputRef} type="file" accept="image/*" hidden onChange={(event) => selectFile(event.target.files?.[0])} />
          <section className="left-copy"><h1>{t('analysis.title').split('|')[0]}<br />{t('analysis.title').split('|')[1]}</h1><p>{t('analysis.description')}</p><div className="progress"><span className="done" /><span /><span /></div></section>
          <div className="analysis-actions"><button className="quiet-button" onClick={saveToWardrobe} disabled={!file || busy}><Icon name="hanger" />{t('analysis.saveWardrobe')}</button><button className="primary-button" onClick={startAnalysis} disabled={busy}>{busy ? t('analysis.processing') : task && !['FAILED'].includes(task.status) ? t('analysis.restart') : t('analysis.start')}<Icon name="arrow" /></button></div>
        </main>
        <Inspector task={task} file={file} previewUrl={previewUrl} statusLabel={statusLabel} completedCount={completedCount} resultImages={resultImages} onUpload={() => inputRef.current?.click()} onCancel={() => { setTask(null); setResultImages({}); setNotice(t('analysis.cancelled')) }} />
      </> : activeView === 'works' ? <WorksView works={works} images={workImages} /> : <WardrobeView items={wardrobe} images={wardrobeImages} loading={loadingWardrobe} busy={busy} inputRef={wardrobeInputRef} onUpload={handleWardrobeUpload} onAdd={() => wardrobeInputRef.current?.click()} />}</div>
    </div>
    {sourcesOpen && <SourcePanel onClose={() => setSourcesOpen(false)} />}
    {notice && <button className="toast" onClick={() => setNotice('')}><span className="toast-dot" />{notice}<Icon name="close" size={15} /></button>}
  </div>
}

function SourcePanel({ onClose }) {
  const { t } = useLocale()
  return <div className="source-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
    <section className="source-panel" role="dialog" aria-modal="true" aria-labelledby="source-title">
      <div className="source-panel-head"><div><p className="eyebrow">REFERENCE LIBRARIES / 04</p><h2 id="source-title">{t('source.title')}</h2></div><button className="icon-button" onClick={onClose} aria-label={t('catalog.close')}><Icon name="close" /></button></div>
      <p className="source-panel-intro">{t('source.intro')}</p>
      <div className="source-cards">{materialSources.map((source, index) => { const kind = source.code.startsWith('POSE') ? 'pose' : source.code.startsWith('COSTUME') ? 'costume' : 'face'; return <article className="source-card" key={source.code}><div className="source-card-index">0{index + 1}</div><div className="source-card-copy"><div className="source-card-title"><span>{t(`role.${kind}`)}</span><strong>{source.code}</strong></div><p>{t(`source.${kind}Description`)}</p><small>{t(`source.${kind}Terms`)}</small><a href={source.url} target="_blank" rel="noreferrer">{t('source.open')} <Icon name="arrow" size={14} /></a></div></article> })}</div>
      <p className="source-panel-foot">{t('source.foot')}</p>
    </section>
  </div>
}

function Inspector({ task, file, previewUrl, statusLabel, completedCount, resultImages, onUpload, onCancel }) {
  const { t } = useLocale()
  const title = task ? `${statusLabel} · ${file?.name || `portrait-${task.id.slice(0, 6)}`}` : t('analysis.uploadTitle')
  const labels = { GARMENT: t('role.garment'), BACKGROUND: t('role.background'), POSE: t('role.pose') }
  return <aside className="inspector">
    <div className="inspector-head">
      <div><p className="eyebrow">{task ? t('analysis.taskInProgress') : t('analysis.panelEyebrow')}</p><h2>{title}</h2></div>
      {task && <button className="icon" onClick={onCancel} aria-label={t('catalog.close')}><Icon name="close" size={16} /></button>}
    </div>
    {previewUrl ? <div className="source-card"><img src={previewUrl} alt={t('analysis.source')} /><div><span>{t('analysis.source')} / {file?.name || 'portrait-001'}</span><span>{file?.type?.split('/')[1]?.toUpperCase() || 'JPG'} · {file?.size ? `${(file.size / 1024 / 1024).toFixed(1)} MB` : '—'}</span></div></div> : <button className="source-empty" onClick={onUpload}><Icon name="upload" size={20} /><span>{t('analysis.choosePerson')}</span><small>JPG · PNG · WebP</small></button>}
    {task && <div className="extract">{['GARMENT', 'BACKGROUND', 'POSE'].map((type, index) => { const result = task.results?.find((item) => item.type === type); const done = result?.status === 'COMPLETED'; const state = done ? t('analysis.done') : result?.status === 'PROCESSING' ? t('analysis.running') : task.status === 'FAILED' ? t('analysis.failed') : t('analysis.queue'); const hint = type === 'GARMENT' ? 'analysis.keepGarment' : type === 'BACKGROUND' ? 'analysis.fillScene' : 'analysis.keepPose'; return <div className="extract-row" key={type}><span className="no">0{index + 1}</span><div><strong>{labels[type]}</strong><small>{t(hint)}</small>{resultImages[type] && <img src={resultImages[type]} alt={`${labels[type]} result`} />}</div><span className={done ? 'state ready' : 'state'}>{state}</span></div> })}</div>}
    {(task || previewUrl) && <div className="bottom">{task && <button className="secondary" onClick={onCancel}>{t('analysis.cancel')}</button>}<button className="primary" onClick={onUpload}>{t('analysis.changeImage')}</button></div>}
    {task && <div className="hint">{`${completedCount} / 3 · ${statusLabel}`}</div>}
  </aside>
}

const studioSlots = [
  ['face', 'role.face', 'FITMIX-LOCAL-FACE', 'hint.face'],
  ['garment', 'role.garment', 'FITMIX-LOCAL-COSTUME', 'hint.garment'],
  ['pose', 'role.pose', 'FITMIX-LOCAL-POSE', 'hint.pose'],
  ['background', 'role.background', 'CUSTOM-SCENE', 'hint.background'],
]

function StudioView({ wardrobe, images, busy, onGenerate, onOpenSources, onStageImage }) {
  const { locale, t } = useLocale()
  const [slots, setSlots] = useState({ face: null, garment: null, pose: null, background: null })
  const [prompt, setPrompt] = useState(() => t('studio.promptDefault'))
  const [promptEdited, setPromptEdited] = useState(false)
  const [catalogs, setCatalogs] = useState({})
  const [catalogErrors, setCatalogErrors] = useState({})
  const [filters, setFilters] = useState({ FACE: '', GARMENT: '', POSE: '' })
  const [activePicker, setActivePicker] = useState(null)

  useEffect(() => { if (!promptEdited) setPrompt(t('studio.promptDefault')) }, [locale])

  useEffect(() => {
    let disposed = false
    ;['FACE', 'GARMENT', 'POSE'].forEach(async (slot) => {
      try {
        const kind = slot === 'FACE' ? 'character' : slot === 'GARMENT' ? 'costume' : 'pose'
        const response = await fetch(`${import.meta.env.BASE_URL}materials/catalogs/${kind}.json`)
        if (!response.ok) throw new Error('local-catalog-unavailable')
        const catalog = await response.json()
        if (!disposed) setCatalogs((current) => ({ ...current, [slot]: catalog }))
      } catch (error) {
        if (!disposed) setCatalogErrors((current) => ({ ...current, [slot]: true }))
      }
    })
    return () => { disposed = true }
  }, [])

  async function chooseWardrobe(item) {
    if (!images[item.id]) return
    const response = await fetch(images[item.id])
    const blob = await response.blob()
    setSlots((current) => ({ ...current, garment: { blob, title: item.originalFilename, wardrobeId: item.id, thumbnailUrl: images[item.id] } }))
    onStageImage(images[item.id])
    setActivePicker(null)
  }

  function chooseFile(role, event) {
    const file = event.target.files?.[0]
    if (file) {
      const thumbnailUrl = URL.createObjectURL(file)
      setSlots((current) => ({ ...current, [role]: { file, title: file.name, thumbnailUrl } }))
      onStageImage(thumbnailUrl)
      setActivePicker(null)
    }
    event.target.value = ''
  }

  function chooseCatalog(role, item) {
    const materialKind = role.toLowerCase() === 'garment' ? 'costume' : role.toLowerCase() === 'face' ? 'character' : role.toLowerCase()
    const thumbnailUrl = localMaterialUrl(materialKind, 'covers', item.thumbnailUrl)
    const localOriginal = item.localOriginalUrl?.startsWith('/materials/') ? item.localOriginalUrl : null
    const originalUrl = localOriginal || (materialKind === 'character' ? thumbnailUrl : localMaterialUrl(materialKind, 'originals', item.fullUrl))
    setSlots((current) => ({ ...current, [role.toLowerCase()]: { catalogId: item.id, title: item.titleByLocale?.[locale] || item.title || item.id, thumbnailUrl, originalUrl, filename: originalUrl?.split('/').pop() } }))
    if (thumbnailUrl) onStageImage(thumbnailUrl)
    setActivePicker(null)
  }

  const selectedCount = Object.values(slots).filter(Boolean).length
  return <main className="studio-main">
    <div className="page-heading"><div><h2>{t('studio.title')}</h2><p className="studio-lead">{t('studio.lead')}</p></div><button className="quiet-button" onClick={onOpenSources}><Icon name="arrow" />{t('studio.browse')}</button></div>
    <div className="studio-layout"><section className="studio-board"><div className="slot-grid">{studioSlots.map(([role, labelKey, source, hintKey], index) => { const selected = slots[role]; const catalog = catalogs[role.toUpperCase()]; const label = t(labelKey); return <article className={selected ? 'slot-card selected' : 'slot-card'} key={role}>
      <div className="slot-top"><span className="slot-number">0{index + 1}</span><span className="slot-source">{catalog?.sourceCode || source}</span></div>
      <button className="slot-preview" onClick={() => setActivePicker(role)} aria-label={t('catalog.dialogTitle', { role: label })}><div className="slot-preview-media">{selected?.thumbnailUrl ? <img src={selected.thumbnailUrl} alt="" /> : <Icon name={role === 'garment' ? 'hanger' : role === 'background' ? 'image' : 'spark'} size={25} />}</div><span>{selected ? t('studio.change') : t('studio.choose')}</span></button>
      <div className="slot-title-row"><h3>{label}</h3></div><p>{selected ? (selected.title || t('studio.selectedTitle')) : t(hintKey)}</p>{selected && <span className="slot-selected"><Icon name="check" size={13} />{t('studio.selected')}</span>}
    </article> })}</div><label className="prompt-field"><span>{t('studio.prompt')} <small>{t('studio.optional')}</small></span><textarea value={prompt} onChange={(event) => { setPromptEdited(true); setPrompt(event.target.value) }} rows="3" /></label><div className="studio-footer"><span>{t('studio.selectedCount', { count: selectedCount })}</span><button className="primary-button" disabled={!selectedCount || busy} onClick={() => onGenerate(slots, prompt)}>{busy ? t('studio.generating') : t('studio.generate')}<Icon name="arrow" /></button></div></section><aside className="studio-side"><p className="eyebrow">WORKFLOW</p><div className="workflow-list"><div className="workflow-step active"><b>01</b><span>{t('studio.workflow')}<small>{t('studio.workflowHint')}</small></span></div><div className="workflow-step"><b>02</b><span>{t('studio.model')}<small>gpt-image-2</small></span></div><div className="workflow-step"><b>03</b><span>{t('studio.saveWork')}<small>{t('studio.editExport')}</small></span></div></div><div className="studio-note"><span>⌁</span><p>{t('studio.note')}</p></div></aside></div>
    {activePicker && <MaterialPickerDialog role={activePicker} label={t(studioSlots.find(([role]) => role === activePicker)?.[1] || 'role.background')} catalog={catalogs[activePicker.toUpperCase()]} error={catalogErrors[activePicker.toUpperCase()]} filter={filters[activePicker.toUpperCase()]} selectedId={slots[activePicker]?.catalogId} wardrobe={activePicker === 'garment' ? wardrobe : []} wardrobeImages={images} onFilter={(value) => setFilters((current) => ({ ...current, [activePicker.toUpperCase()]: value }))} onSelect={(item) => chooseCatalog(activePicker, item)} onWardrobeSelect={chooseWardrobe} onLocal={(event) => chooseFile(activePicker, event)} onClose={() => setActivePicker(null)} />}
  </main>
}

function MaterialPickerDialog({ role, label, catalog, error, filter, selectedId, wardrobe, wardrobeImages, onFilter, onSelect, onWardrobeSelect, onLocal, onClose }) {
  const { t } = useLocale()
  return <div className="material-picker-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}><section className="material-picker" role="dialog" aria-modal="true" aria-labelledby="material-picker-title"><div className="material-picker-head"><div><p className="eyebrow">MATERIAL SELECTOR / {role.toUpperCase()}</p><h2 id="material-picker-title">{t('catalog.dialogTitle', { role: label })}</h2></div><button className="icon-button" onClick={onClose} aria-label={t('catalog.close')}><Icon name="close" /></button></div><div className="material-picker-local"><span>{t('studio.local')}</span><label className="quiet-button">{t('studio.addLocal')}<input type="file" accept="image/*" hidden onChange={onLocal} /></label></div>{role === 'garment' && wardrobe.length > 0 && <div className="material-picker-section"><p className="picker-section-title">{t('wardrobe.title')}</p><div className="catalog-grid picker-wardrobe-grid">{wardrobe.map((item) => <button className="catalog-item" key={item.id} onClick={() => onWardrobeSelect(item)}><img src={wardrobeImages[item.id]} alt={item.originalFilename} /><span>{item.originalFilename}</span></button>)}</div></div>}{catalog ? <div className="material-picker-section"><p className="picker-section-title">{t('studio.catalogTitle', { count: catalog.items.length })}</p><CatalogPicker role={role.toUpperCase()} catalog={catalog} filter={filter} error={error} selectedId={selectedId} onFilter={onFilter} onSelect={onSelect} /></div> : <div className="catalog-status">{error ? t('studio.catalogError') : t('studio.loadingCatalog')}</div>}</section></div>
}

function CatalogPicker({ role, catalog, filter, error, selectedId, onFilter, onSelect }) {
  const { t } = useLocale()
  if (error) return <div className="catalog-status">{t('catalog.error')}</div>
  if (!catalog) return <div className="catalog-status">{t('catalog.loading')}</div>
  return <CatalogGrid role={role} catalog={catalog} filter={filter} selectedId={selectedId} onFilter={onFilter} onSelect={onSelect} />
}

function CatalogGrid({ role, catalog, filter, selectedId, onFilter, onSelect }) {
  const { locale, t } = useLocale()
  const [query, setQuery] = useState('')
  const [limit, setLimit] = useState(60)
  useEffect(() => { setLimit(60) }, [filter, query, role])
  const filtered = catalog.items.filter((item) => (!filter || item.group === filter) && (!query || `${item.id} ${item.title || ''} ${Object.values(item.titleByLocale || {}).join(' ')} ${item.group || ''} ${item.set || ''}`.toLowerCase().includes(query.trim().toLowerCase())))
  const items = filtered.slice(0, limit)
  const groupLabel = (group) => { const key = `group.${group}`; const label = t(key); return label === key ? group : label }
  return <div className="catalog-picker"><div className="catalog-toolbar"><input type="search" value={query} onChange={(event) => setQuery(event.target.value)} placeholder={t('studio.catalogSearch')} aria-label={t('catalog.searchLabel')} /><span>{filtered.length}</span></div><div className="catalog-filters"><button className={!filter ? 'active' : ''} onClick={() => onFilter('')}>{t('studio.all')}</button>{catalog.groups.map((group) => <button className={filter === group ? 'active' : ''} key={group} onClick={() => onFilter(group)}>{groupLabel(group)}</button>)}</div><div className="catalog-grid">{items.map((item) => { const kind = role === 'GARMENT' ? 'costume' : role === 'FACE' ? 'character' : role.toLowerCase(); const localThumb = ['pose', 'costume', 'character'].includes(kind) ? localMaterialUrl(kind, 'covers', item.thumbnailUrl) : null; const title = item.titleByLocale?.[locale] || item.title || item.id; return <button className={selectedId === item.id ? 'catalog-item selected' : 'catalog-item'} key={item.id} onClick={() => onSelect(item)} title={title}><img loading="lazy" src={localThumb || undefined} alt={title} /><span>{title}</span></button> })}</div>{items.length < filtered.length && <button className="catalog-load-more" onClick={() => setLimit((current) => current + 60)}>{t('studio.loadMore', { shown: items.length, total: filtered.length })}</button>}</div>
}

function localMaterialUrl(kind, folder, sourceUrl) {
  if (!sourceUrl) return null
  const filename = new URL(sourceUrl, window.location.origin).pathname.split('/').pop()
  return `/materials/${kind}/${folder}/${filename}`
}

function WorksView({ works, images }) {
  const { locale, t } = useLocale()
  const dateLocale = { 'zh-CN': 'zh-CN', 'zh-TW': 'zh-TW', en: 'en-US', ja: 'ja-JP' }[locale]
  const [selectedWork, setSelectedWork] = useState(null)
  const [referenceImages, setReferenceImages] = useState({})
  const [outputDimensions, setOutputDimensions] = useState('')
  const dialogRef = useRef(null)

  useEffect(() => {
    if (selectedWork && dialogRef.current && !dialogRef.current.open) dialogRef.current.showModal()
  }, [selectedWork])

  useEffect(() => {
    setReferenceImages({})
    setOutputDimensions('')
    if (!selectedWork) return undefined
    let disposed = false
    let objectUrls = []
    Promise.all((selectedWork.references || []).map(async (reference) => {
      try {
        const url = await fetchProtectedImage(reference.imageUrl)
        objectUrls.push(url)
        return [reference.role, url]
      } catch {
        return [reference.role, null]
      }
    })).then((entries) => {
      if (disposed) objectUrls.forEach((url) => URL.revokeObjectURL(url))
      else setReferenceImages(Object.fromEntries(entries))
    })
    return () => {
      disposed = true
      objectUrls.forEach((url) => URL.revokeObjectURL(url))
    }
  }, [selectedWork])

  function formatSize(sizeBytes) {
    if (!sizeBytes || sizeBytes <= 0) return '—'
    return sizeBytes >= 1024 * 1024 ? `${(sizeBytes / 1024 / 1024).toFixed(2)} MB` : `${(sizeBytes / 1024).toFixed(1)} KB`
  }

  function roleLabel(role) {
    const key = `role.${String(role || '').toLowerCase()}`
    const label = t(key)
    return label === key ? role : label
  }

  return <>
    <main className="works-main">
      <div className="page-heading"><div><h2>{t('works.title')}</h2></div><span className="counter">{works.length} {t('works.counter')}</span></div>
      {works.length === 0 ? <div className="wardrobe-empty"><div className="empty-orbit"><Icon name="spark" size={30} /></div><h3>{t('works.empty')}</h3><p>{t('works.hint')}</p></div> : <div className="works-grid">{works.map((work) => <button className="work-card" type="button" key={work.id} onClick={() => setSelectedWork(work)} aria-label={`${t('works.openDetails')}: ${work.prompt || work.outputFilename || work.id}`}>
        {images[work.id] ? <img src={images[work.id]} alt="" /> : <span className="work-placeholder"><Icon name="spark" /></span>}
        <span className="work-meta"><strong>{new Date(work.createdAt).toLocaleDateString(dateLocale)}</strong><span>{work.prompt}</span></span>
      </button>)}</div>}
    </main>
    {selectedWork && <dialog className="work-detail-dialog" ref={dialogRef} aria-labelledby="work-detail-title" onClose={() => setSelectedWork(null)}>
      <header className="work-detail-header"><div><p className="eyebrow">{t('works.detailEyebrow')}</p><h2 id="work-detail-title">{t('works.detailTitle')}</h2></div><button className="icon-button" type="button" onClick={() => dialogRef.current?.close()} aria-label={t('works.closeDetails')}><Icon name="close" /></button></header>
      <div className="work-detail-layout">
        <section className="work-detail-output" aria-label={t('works.output')}>
          <div className="work-detail-image">{images[selectedWork.id] ? <img src={images[selectedWork.id]} alt={t('works.output')} onLoad={(event) => setOutputDimensions(`${event.currentTarget.naturalWidth} × ${event.currentTarget.naturalHeight}`)} /> : <Icon name="spark" size={34} />}</div>
          <div className="work-detail-facts"><div><span>{t('works.outputFile')}</span><strong>{selectedWork.outputFilename || '—'}</strong></div><div><span>{t('works.imageFormat')}</span><strong>{selectedWork.mediaType?.replace('image/', '').toUpperCase() || '—'}</strong></div><div><span>{t('works.imageSize')}</span><strong>{formatSize(selectedWork.outputSizeBytes)}</strong></div><div><span>{t('works.dimensions')}</span><strong>{outputDimensions || '—'}</strong></div><div><span>{t('works.outputCount')}</span><strong>{selectedWork.generatedImageCount ?? 1}</strong></div></div>
        </section>
        <div className="work-detail-info">
          <section className="work-detail-section"><h3>{t('works.generationInfo')}</h3><dl><div><dt>{t('works.provider')}</dt><dd>{selectedWork.provider || '—'}</dd></div><div><dt>{t('works.model')}</dt><dd>{selectedWork.model || '—'}</dd></div><div><dt>{t('works.createdAt')}</dt><dd>{selectedWork.createdAt ? new Date(selectedWork.createdAt).toLocaleString(dateLocale) : '—'}</dd></div><div><dt>{t('works.referenceCount')}</dt><dd>{t('works.usedReferences', { count: (selectedWork.references || []).length })}</dd></div></dl></section>
          <section className="work-detail-section"><h3>{t('works.prompt')}</h3><p className="work-detail-prompt">{selectedWork.prompt || '—'}</p></section>
          <section className="work-detail-section"><h3>{t('works.references')}</h3>{selectedWork.references?.length ? <div className="work-reference-list">{selectedWork.references.map((reference) => <article className="work-reference" key={reference.role}><div className="work-reference-image">{referenceImages[reference.role] ? <img src={referenceImages[reference.role]} alt={reference.filename} /> : <Icon name="image" />}</div><div><strong>{roleLabel(reference.role)}</strong><span>{reference.filename || '—'}</span><small>{reference.mediaType?.replace('image/', '').toUpperCase() || '—'} · {formatSize(reference.sizeBytes)}</small></div></article>)}</div> : <p className="work-detail-muted">{t('works.noReferences')}</p>}</section>
        </div>
      </div>
    </dialog>}
  </>
}

function WardrobeView({ items, images, loading, busy, inputRef, onUpload, onAdd }) {
  const { locale, t } = useLocale()
  const dateLocale = { 'zh-CN': 'zh-CN', 'zh-TW': 'zh-TW', en: 'en-US', ja: 'ja-JP' }[locale]
  return <main className="wardrobe-main"><input ref={inputRef} type="file" accept="image/*" hidden onChange={onUpload} /><div className="page-heading"><div><h2>{t('wardrobe.title')}</h2></div><button className="primary-button compact" onClick={onAdd} disabled={busy}><Icon name="plus" />{t('wardrobe.add')}</button></div>{loading ? <div className="empty-state">{t('wardrobe.loading')}</div> : items.length === 0 ? <div className="wardrobe-empty"><div className="empty-orbit"><Icon name="hanger" size={32} /></div><h3>{t('wardrobe.empty')}</h3><p>{t('wardrobe.hint')}</p><button className="quiet-button" onClick={onAdd}><Icon name="upload" />{t('wardrobe.uploadFirst')}</button></div> : <div className="wardrobe-grid">{items.map((item) => <article className="wardrobe-card" key={item.id}><div className="wardrobe-image">{images[item.id] ? <img src={images[item.id]} alt={item.originalFilename} /> : <Icon name="hanger" size={28} />}<span>{item.status}</span></div><div><strong>{item.originalFilename}</strong><small>{new Date(item.createdAt).toLocaleDateString(dateLocale)} · {t('wardrobe.size', { size: (item.sizeBytes / 1024).toFixed(0) })}</small></div></article>)}</div>}</main>
}

export default App
