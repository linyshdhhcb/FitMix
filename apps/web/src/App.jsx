import { useEffect, useMemo, useRef, useState } from 'react'
import {
  clearSession,
  createWork,
  createAnalysisTask,
  fetchProtectedImage,
  fetchProtectedImageBlob,
  getAnalysisTask,
  getWork,
  listAnalysisLibrary,
  listAnalysisTasks,
  listOutfitHistory,
  listWardrobe,
  listWorks,
  logout,
  readSession,
  requestCode,
  rerunAnalysisTask,
  saveSession,
  saveAnalysisResult,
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
    download: <><path d="M12 4v12" /><path d="m7 11 5 5 5-5" /><path d="M5 20h14" /></>,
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
    <div className="auth-mark"><img src="/fitmix-logo.svg" alt="" /><small>FITMIX / DARKROOM</small></div>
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
  const [analysisSubmitting, setAnalysisSubmitting] = useState(false)
  const [historyLoading, setHistoryLoading] = useState(false)
  const [historyPage, setHistoryPage] = useState(0)
  const [history, setHistory] = useState(null)
  const [historyError, setHistoryError] = useState('')
  const [wardrobe, setWardrobe] = useState([])
  const [wardrobeImages, setWardrobeImages] = useState({})
  const [works, setWorks] = useState([])
  const [workImages, setWorkImages] = useState({})
  const [loadingWardrobe, setLoadingWardrobe] = useState(false)
  const [busy, setBusy] = useState(false)
  const [outfitSubmitting, setOutfitSubmitting] = useState(false)
  const [notice, setNotice] = useState('')
  const [sourcesOpen, setSourcesOpen] = useState(false)
  const inputRef = useRef(null)
  const wardrobeInputRef = useRef(null)
  const inspectorRef = useRef(null)
  const selectedTaskId = task?.id
  const analysisRunning = ['PENDING', 'PROCESSING'].includes(task?.status)
  const analysisLocked = analysisSubmitting || historyLoading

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
    if (!selectedTaskId || !analysisRunning) return
    let disposed = false
    let timer
    async function poll() {
      try {
        const updated = await getAnalysisTask(selectedTaskId)
        if (!disposed) {
          setTask((current) => current?.id === selectedTaskId ? updated : current)
        }
      } catch (error) {
        if (!disposed) setNotice(error.message)
      } finally {
        if (!disposed) timer = window.setTimeout(poll, 2500)
      }
    }
    timer = window.setTimeout(poll, 1500)
    return () => { disposed = true; window.clearTimeout(timer) }
  }, [selectedTaskId, analysisRunning])

  useEffect(() => {
    if (activeView !== 'analysis') return
    let disposed = false
    setHistoryError('')
    listAnalysisTasks(historyPage)
      .then((data) => { if (!disposed) setHistory(data) })
      .catch((error) => { if (!disposed) setHistoryError(error.message) })
    return () => { disposed = true }
  }, [activeView, historyPage, selectedTaskId, analysisRunning])

  useEffect(() => () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl)
  }, [previewUrl])

  function selectFile(nextFile) {
    if (!nextFile) return
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(nextFile.type)) {
      setNotice(t('analysis.fileTypes'))
      return
    }
    const nextPreviewUrl = URL.createObjectURL(nextFile)
    setFile(nextFile)
    setPreviewUrl(nextPreviewUrl)
    setTask(null)
    setNotice(t('analysis.loaded'))
  }

  async function startAnalysis() {
    if ((!file && !task) || analysisLocked || analysisRunning) return
    setAnalysisSubmitting(true)
    try {
      setTask(await (task ? rerunAnalysisTask(task.id) : createAnalysisTask(file)))
      setHistoryPage(0)
      setNotice('')
    } catch (error) {
      setNotice(error.message)
    } finally {
      setAnalysisSubmitting(false)
    }
  }

  async function openAnalysis(id) {
    setHistoryLoading(true)
    try {
      const saved = await getAnalysisTask(id)
      setTask((current) => current?.id === id ? current : saved)
      if (id !== selectedTaskId) {
        setFile(null)
        setPreviewUrl('')
      }
      inspectorRef.current?.scrollIntoView({ block: 'start' })
    } catch (error) {
      setNotice(error.message)
    } finally {
      setHistoryLoading(false)
    }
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
    setOutfitSubmitting(true)
    setNotice(t('studio.generatingNotice'))
    try {
      const form = new FormData()
      form.append('prompt', prompt)
      for (const [role, value] of Object.entries(slots)) {
        if (value?.originalUrl) {
          const response = await fetch(value.originalUrl)
          if (!response.ok) throw new Error(t('studio.unreadable', { role: t(`role.${role}`) }))
          const blob = await response.blob()
          form.append(role, blob, value.filename || `${role}.png`)
        } else if (value?.catalogId) {
          form.append(`${role}Id`, value.catalogId)
        } else if (value instanceof File) {
          form.append(role, value)
        } else if (value instanceof Blob) {
          form.append(role, value, `${role}.png`)
        } else if (value?.file instanceof File) {
          form.append(role, value.file)
        } else if (value?.blob instanceof Blob) {
          form.append(role, value.blob, `${role}.png`)
        }
      }
      const work = await createWork(form)
      setWorks((current) => [work, ...current.filter((item) => item.id !== work.id)])
      setNotice(t('studio.generated'))
    } catch (error) {
      setNotice(error.message)
    } finally {
      setOutfitSubmitting(false)
    }
  }

  return <div className={`app-shell app-view-${activeView}`}>
    <div className="stage"><img className="stage-image" src={(activeView === 'analysis' ? previewUrl : stageImage) || fallbackStage} alt={t('analysis.source')} /></div>
    <header className="topbar"><div className="brand"><img src="/fitmix-logo.svg" alt="" /><span>FitMix</span><small>{t('brand.darkroom')}</small></div><nav className="top-nav" aria-label={t('nav.main')}><button className={activeView === 'analysis' ? 'active' : ''} onClick={() => setActiveView('analysis')}>{t('nav.analysis')}</button><button className={activeView === 'studio' ? 'active' : ''} onClick={() => setActiveView('studio')}>{t('nav.studio')}</button><button className={activeView === 'wardrobe' ? 'active' : ''} onClick={() => setActiveView('wardrobe')}>{t('nav.wardrobe')}</button><button className={activeView === 'works' ? 'active' : ''} onClick={() => setActiveView('works')}>{t('nav.works')}</button></nav><div className="top-status"><span className="model-status-label">{t('status.model')}</span><b className="model-status-value">● {t('status.connected')}</b><LanguageSelect className="top-language" /><button className="profile-exit" onClick={async () => { await logout(); onLogout() }} aria-label={t('action.logout')}>{t('action.logout')}</button></div></header>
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
      <div className="view-layer">{activeView === 'studio' ? <StudioView wardrobe={wardrobe} images={wardrobeImages} busy={outfitSubmitting} onGenerate={handleGenerate} onOpenSources={() => setSourcesOpen(true)} onStageImage={setStageImage} /> : activeView === 'analysis' ? <>
        <main className="analysis-view">
          <input ref={inputRef} type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={(event) => {
            selectFile(event.currentTarget.files?.[0])
            event.currentTarget.value = ''
          }} />
          <section className="left-copy"><h1>{t('analysis.title').split('|')[0]}<br />{t('analysis.title').split('|')[1]}</h1><p>{t('analysis.description')}</p></section>
        </main>
        <Inspector panelRef={inspectorRef} task={task} file={file} previewUrl={previewUrl}
          submitting={analysisSubmitting} locked={analysisLocked} running={analysisRunning}
          saving={busy} onSave={saveToWardrobe} onStart={startAnalysis} onUpload={() => inputRef.current?.click()} />
        <AnalysisHistory history={history} error={historyError} page={historyPage} selectedId={selectedTaskId}
          locked={analysisLocked} onPage={(nextPage) => { setHistory(null); setHistoryPage(nextPage) }} onOpen={openAnalysis} />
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

const analysisStatusKeys = {
  PENDING: 'analysis.queue',
  PROCESSING: 'analysis.running',
  COMPLETED: 'analysis.done',
  PARTIAL_SUCCESS: 'analysis.partial',
  FAILED: 'analysis.failed',
}

const analysisOutputs = [
  ['GARMENT', 'role.garment', 'analysis.keepGarment'],
  ['POSE', 'role.pose', 'analysis.keepPose'],
  ['BACKGROUND', 'role.background', 'analysis.fillScene'],
]

function analysisStatus(t, status) {
  return analysisStatusKeys[status] ? t(analysisStatusKeys[status]) : status
}

function useProtectedPreview(remoteUrl, localUrl) {
  const [remotePreview, setRemotePreview] = useState(null)
  const [retry, setRetry] = useState(0)
  const currentPreview = remotePreview?.request === remoteUrl ? remotePreview : null
  const url = localUrl || currentPreview?.url

  useEffect(() => {
    if (!remoteUrl || localUrl) return
    const controller = new AbortController()
    let objectUrl
    fetchProtectedImage(remoteUrl, controller.signal)
      .then((value) => {
        if (controller.signal.aborted) {
          URL.revokeObjectURL(value)
          return
        }
        objectUrl = value
        setRemotePreview({ request: remoteUrl, url: value })
      })
      .catch(() => {
        if (!controller.signal.aborted) setRemotePreview({ request: remoteUrl, failed: true })
      })
    return () => {
      controller.abort()
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [remoteUrl, localUrl, retry])

  function retryPreview() {
    setRemotePreview(null)
    setRetry((count) => count + 1)
  }
  return { url, failed: currentPreview?.failed, retryPreview }
}

function AnalysisDownload({ url, filename }) {
  const { t } = useLocale()
  const content = <><Icon name="download" size={16} />{t('analysis.download')}</>
  return url
    ? <a className="quiet-button analysis-download" href={url} download={filename}>{content}</a>
    : <button className="quiet-button analysis-download" type="button" disabled>{content}</button>
}

function AnalysisPreview({ label, preview, downloadName }) {
  const { t } = useLocale()
  const dialogRef = useRef(null)
  const { url, failed, retryPreview } = preview
  if (!url) {
    return failed ? <button type="button" className="quiet-button" onClick={retryPreview}>{t('analysis.retryPreview')}</button>
      : <p className="analysis-preview-loading" role="status">{t('analysis.loadingPreview')}</p>
  }

  return <>
    <button className="analysis-preview" type="button" onClick={() => dialogRef.current.showModal()}
      aria-label={t('analysis.openPreview', { label })}>
      <img src={url} alt={label} />
    </button>
    <dialog className="analysis-preview-dialog" ref={dialogRef} aria-label={label}>
      <header>
        <strong>{label}</strong>
        {downloadName && <AnalysisDownload url={url} filename={downloadName} />}
        <button className="icon-button" type="button" onClick={() => dialogRef.current.close()}
          aria-label={t('catalog.close')}><Icon name="close" /></button>
      </header>
      <img src={url} alt={label} />
    </dialog>
  </>
}

function AnalysisSourcePreview({ label, localUrl, remoteUrl }) {
  const preview = useProtectedPreview(remoteUrl, localUrl)
  return <AnalysisPreview label={label} preview={preview} />
}

function AnalysisResultCard({ taskId, type, result, label, hint }) {
  const { t } = useLocale()
  const preview = useProtectedPreview(result?.imageUrl)
  const [saving, setSaving] = useState(false)
  const [savedHere, setSavedHere] = useState(false)
  const [error, setError] = useState('')
  const saved = savedHere || result?.savedToLibrary
  const completed = result?.status === 'COMPLETED'
  const filename = result?.filename || type.toLowerCase()

  async function saveToLibrary() {
    setSaving(true)
    setError('')
    try {
      await saveAnalysisResult(taskId, type)
      setSavedHere(true)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setSaving(false)
    }
  }

  return <section className="analysis-result">
    <div className="analysis-result-header">
      <div><h3>{label}</h3><p>{hint}</p></div>
      {completed ? <div className="analysis-result-actions">
        <AnalysisDownload url={preview.url} filename={filename} />
        <button className="primary-button" type="button" disabled={saving || saved} onClick={saveToLibrary}>
          {t(saved ? 'analysis.savedToLibrary' : saving ? 'analysis.savingToLibrary' : 'analysis.saveToLibrary')}
        </button>
      </div> : <span className="state" title={result?.errorCode}>{analysisStatus(t, result?.status || 'PENDING')}</span>}
    </div>
    {result?.errorCode === 'PROVIDER_TIMEOUT' && <p className="analysis-result-error">{t('analysis.providerTimeout')}</p>}
    {result?.errorCode === 'STYLE_MISMATCH' && <p className="analysis-result-error">{t('analysis.styleMismatch')}</p>}
    {error && <p role="alert" className="analysis-result-error">{error}</p>}
    {result?.imageUrl && <AnalysisPreview label={label} preview={preview} downloadName={filename} />}
  </section>
}

function Inspector({ panelRef, task, file, previewUrl, submitting, locked, running, saving, onSave, onStart, onUpload }) {
  const { t } = useLocale()
  const filename = task?.sourceFilename || file?.name
  const size = task?.sizeBytes ?? file?.size
  const mediaType = task?.mediaType || file?.type
  let title = t('analysis.uploadTitle')
  if (filename) title = t('analysis.imageReady')
  if (task) title = analysisStatus(t, task.status)
  if (submitting) title = t('analysis.processing')

  return <aside className="inspector" ref={panelRef}>
    <div className="inspector-head">
      <div><p className="eyebrow">{t('nav.analysis')}</p><h2 role="status">{title}</h2></div>
    </div>
    {filename ? <>
      <div className="analysis-source">
        <AnalysisSourcePreview key={task?.sourceUrl || previewUrl} label={t('analysis.source')} localUrl={previewUrl} remoteUrl={task?.sourceUrl} />
        <div className="analysis-source-meta">
          <span>{filename}</span>
          <small>{mediaType?.split('/')[1]?.toUpperCase()} · {new Intl.NumberFormat(undefined, { maximumFractionDigits: 1 }).format(Math.max(0.1, size / 1024))} KB</small>
        </div>
      </div>
      <div className="analysis-panel-actions">
        <button type="button" className="primary-button" disabled={locked || running || saving} onClick={onStart}>
          {t(task ? 'analysis.restart' : 'analysis.start')}<Icon name="arrow" />
        </button>
        <button type="button" className="quiet-button" disabled={locked} onClick={onUpload}>{t('analysis.changeImage')}</button>
        {file && <button type="button" className="quiet-button" disabled={locked || saving} onClick={onSave}>
          <Icon name="hanger" />{t('analysis.saveWardrobe')}
        </button>}
      </div>
    </> : <button className="source-empty" type="button" disabled={locked} onClick={onUpload}>
      <Icon name="upload" size={20} /><span>{t('analysis.choosePerson')}</span><small>JPG · PNG · WebP</small>
    </button>}
    {task && <div className="analysis-results">
      {analysisOutputs.map(([type, labelKey, hintKey]) => <AnalysisResultCard key={`${task.id}:${type}`}
        taskId={task.id} type={type} result={task.results?.find((item) => item.type === type)}
        label={t(labelKey)} hint={t(hintKey)} />)}
    </div>}
  </aside>
}

function TaskHistory({ titleId, title, empty, history, error, page, onPage, renderEntry }) {
  const { t } = useLocale()
  return <section className="analysis-history" aria-labelledby={titleId}>
    <h2 id={titleId}>{title}</h2>
    {error && <p role="alert">{error}</p>}
    {!history && !error && <p role="status">{t('history.loading')}</p>}
    {history?.items.length === 0 && <p>{empty}</p>}
    {history?.items.length > 0 && <ul>{history.items.map((entry) =>
      <li key={entry.id}>{renderEntry(entry)}</li>)}</ul>}
    {(page > 0 || history?.hasMore) && <div className="analysis-history-pages">
      <button type="button" className="quiet-button" disabled={page === 0} onClick={() => onPage(page - 1)}>{t('analysis.previous')}</button>
      <button type="button" className="quiet-button" disabled={!history?.hasMore} onClick={() => onPage(page + 1)}>{t('analysis.next')}</button>
    </div>}
  </section>
}

function AnalysisHistory({ history, error, page, selectedId, locked, onPage, onOpen }) {
  const { t, locale } = useLocale()
  const date = new Intl.DateTimeFormat(locale, { dateStyle: 'medium', timeStyle: 'short' })
  return <TaskHistory titleId="analysis-history-title" title={t('analysis.history')} empty={t('analysis.historyEmpty')}
    history={history} error={error} page={page} onPage={onPage} renderEntry={(entry) =>
      <button type="button" className="analysis-history-entry" disabled={locked}
        aria-current={entry.id === selectedId ? 'true' : undefined} onClick={() => onOpen(entry.id)}>
        <strong>{entry.sourceFilename}</strong>
        <time dateTime={entry.createdAt}>{date.format(new Date(entry.createdAt))}</time>
        <span>{analysisStatus(t, entry.status)}</span>
      </button>} />
}

function StudioTaskHistory({ submitting }) {
  const { t, locale } = useLocale()
  const [page, setPage] = useState(0)
  const [history, setHistory] = useState(null)
  const [historyError, setHistoryError] = useState('')
  const [detailsError, setDetailsError] = useState('')
  const [opening, setOpening] = useState(false)
  const [selectedWork, setSelectedWork] = useState(null)
  const date = new Intl.DateTimeFormat(locale, { dateStyle: 'medium', timeStyle: 'short' })

  useEffect(() => {
    if (submitting) setPage(0)
  }, [submitting])

  useEffect(() => {
    const controller = new AbortController()
    let timer
    async function refresh() {
      try {
        const data = await listOutfitHistory(page, controller.signal)
        if (controller.signal.aborted) return
        setHistory(data)
        setHistoryError('')
        if (submitting || data.items.some((entry) => entry.status === 'PROCESSING')) {
          timer = window.setTimeout(refresh, 2500)
        }
      } catch (error) {
        if (controller.signal.aborted) return
        setHistoryError(error.message)
        if (submitting) timer = window.setTimeout(refresh, 2500)
      }
    }
    refresh()
    return () => { controller.abort(); window.clearTimeout(timer) }
  }, [page, submitting])

  async function openWork(id) {
    setOpening(true)
    setDetailsError('')
    try {
      setSelectedWork(await getWork(id))
    } catch (error) {
      setDetailsError(error.message)
    } finally {
      setOpening(false)
    }
  }

  return <>
    <TaskHistory titleId="studio-history-title" title={t('studio.history')} empty={t('studio.historyEmpty')}
      history={history} error={historyError || detailsError} page={page}
      onPage={(nextPage) => { setHistory(null); setPage(nextPage) }} renderEntry={(entry) => {
        const completed = entry.status === 'COMPLETED'
        const statusKeys = { PROCESSING: 'studio.generating', UNCONFIRMED: 'studio.historyUnconfirmed' }
        const statusKey = entry.errorCode === 'PROVIDER_TIMEOUT' ? 'studio.historyTimeout' : statusKeys[entry.status]
        const status = statusKey ? t(statusKey) : analysisStatus(t, entry.status)
        const Entry = completed ? 'button' : 'div'
        return <Entry className="analysis-history-entry"
          {...(completed ? { type: 'button', disabled: opening, onClick: () => openWork(entry.id) } : {})}>
          <strong>{entry.prompt}</strong>
          <time dateTime={entry.createdAt}>{date.format(new Date(entry.createdAt))}</time>
          <span className="studio-history-status">{status}{completed && <Icon name="arrow" size={14} />}</span>
        </Entry>
      }} />
    {selectedWork && <WorkDetailsDialog work={selectedWork} onClose={() => setSelectedWork(null)} />}
  </>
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

  function chooseLibraryItem(role, item, blob) {
    const file = new File([blob], item.filename, { type: blob.type })
    const thumbnailUrl = URL.createObjectURL(blob)
    setSlots((current) => ({ ...current, [role]: { file, title: item.sourceFilename, thumbnailUrl } }))
    onStageImage(thumbnailUrl)
    setActivePicker(null)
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
    <StudioTaskHistory submitting={busy} />
    {activePicker && <MaterialPickerDialog role={activePicker} label={t(studioSlots.find(([role]) => role === activePicker)?.[1] || 'role.background')} catalog={catalogs[activePicker.toUpperCase()]} error={catalogErrors[activePicker.toUpperCase()]} filter={filters[activePicker.toUpperCase()]} selectedId={slots[activePicker]?.catalogId} wardrobe={activePicker === 'garment' ? wardrobe : []} wardrobeImages={images} onFilter={(value) => setFilters((current) => ({ ...current, [activePicker.toUpperCase()]: value }))} onSelect={(item) => chooseCatalog(activePicker, item)} onWardrobeSelect={chooseWardrobe} onLibrarySelect={chooseLibraryItem} onLocal={(event) => chooseFile(activePicker, event)} onClose={() => setActivePicker(null)} />}
  </main>
}

function MaterialPickerDialog({ role, label, catalog, error, filter, selectedId, wardrobe, wardrobeImages,
  onFilter, onSelect, onWardrobeSelect, onLibrarySelect, onLocal, onClose }) {
  const { t } = useLocale()
  return <div className="material-picker-backdrop" role="presentation" onMouseDown={(event) => {
    if (event.target === event.currentTarget) onClose()
  }}>
    <section className="material-picker" role="dialog" aria-modal="true" aria-labelledby="material-picker-title">
      <div className="material-picker-head">
        <h2 id="material-picker-title">{t('catalog.dialogTitle', { role: label })}</h2>
        <button className="icon-button" type="button" onClick={onClose} aria-label={t('catalog.close')}><Icon name="close" /></button>
      </div>
      <div className="material-picker-local">
        <span>{t('studio.local')}</span>
        <label className="quiet-button">{t('studio.addLocal')}<input type="file" accept="image/*" hidden onChange={onLocal} /></label>
      </div>
      {role !== 'face' && <PersonalAnalysisLibrary key={role} role={role} onSelect={onLibrarySelect} />}
      {role === 'garment' && wardrobe.length > 0 && <div className="material-picker-section">
        <p className="picker-section-title">{t('wardrobe.title')}</p>
        <div className="catalog-grid picker-wardrobe-grid">{wardrobe.map((item) => <button className="catalog-item"
          type="button" key={item.id} onClick={() => onWardrobeSelect(item)}>
          <img src={wardrobeImages[item.id]} alt="" /><span>{item.originalFilename}</span>
        </button>)}</div>
      </div>}
      {role !== 'background' && (catalog ? <div className="material-picker-section">
        <p className="picker-section-title">{t('studio.catalogTitle', { count: catalog.items.length })}</p>
        <CatalogPicker role={role.toUpperCase()} catalog={catalog} filter={filter} error={error}
          selectedId={selectedId} onFilter={onFilter} onSelect={onSelect} />
      </div> : <div className="catalog-status">{error ? t('studio.catalogError') : t('studio.loadingCatalog')}</div>)}
    </section>
  </div>
}

function PersonalAnalysisLibrary({ role, onSelect }) {
  const { t } = useLocale()
  const [items, setItems] = useState(null)
  const [limit, setLimit] = useState(12)
  const [error, setError] = useState('')
  const [choosing, setChoosing] = useState(false)
  const selection = useRef(null)

  useEffect(() => {
    let disposed = false
    listAnalysisLibrary(role.toUpperCase())
      .then((data) => { if (!disposed) setItems(data) })
      .catch((failure) => { if (!disposed) setError(failure.message) })
    return () => { disposed = true; selection.current?.abort() }
  }, [role])

  async function choose(item, previewUrl) {
    const controller = new AbortController()
    selection.current = controller
    setChoosing(true)
    setError('')
    try {
      const blob = previewUrl
        ? await (await fetch(previewUrl, { signal: controller.signal })).blob()
        : await fetchProtectedImageBlob(item.imageUrl, controller.signal)
      if (!controller.signal.aborted) onSelect(role, item, blob)
    } catch (failure) {
      if (!controller.signal.aborted) setError(failure.message)
    } finally {
      if (!controller.signal.aborted) setChoosing(false)
    }
  }

  return <section className="material-picker-section">
    <h3 className="picker-section-title">{t('analysis.personalLibrary')}</h3>
    {error && <p className="catalog-status" role="alert">{error}</p>}
    {!items && !error && <p className="catalog-status" role="status">{t('catalog.loading')}</p>}
    {items?.length === 0 && <p className="catalog-status">{t('analysis.libraryEmpty')}</p>}
    {items?.length > 0 && <div className="catalog-grid picker-wardrobe-grid">
      {items.slice(0, limit).map((item) => <PersonalAnalysisMaterial key={item.id} item={item}
        disabled={choosing} onSelect={choose} />)}
    </div>}
    {items?.length > limit && <button className="catalog-load-more" type="button" onClick={() => setLimit(limit + 12)}>
      {t('studio.loadMore', { shown: limit, total: items.length })}
    </button>}
  </section>
}

function PersonalAnalysisMaterial({ item, disabled, onSelect }) {
  const { url } = useProtectedPreview(item.imageUrl)
  return <button className="catalog-item personal-analysis-material" type="button" disabled={disabled}
    onClick={() => onSelect(item, url)} title={item.sourceFilename}>
    {url ? <img src={url} alt="" /> : <Icon name="image" />}
    <span>{item.sourceFilename}</span>
  </button>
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

  return <>
    <main className="works-main">
      <div className="page-heading"><div><h2>{t('works.title')}</h2></div><span className="counter">{works.length} {t('works.counter')}</span></div>
      {works.length === 0 ? <div className="wardrobe-empty"><div className="empty-orbit"><Icon name="spark" size={30} /></div><h3>{t('works.empty')}</h3><p>{t('works.hint')}</p></div> : <div className="works-grid">{works.map((work) => <button className="work-card" type="button" key={work.id} onClick={() => setSelectedWork(work)} aria-label={`${t('works.openDetails')}: ${work.prompt || work.outputFilename || work.id}`}>
        {images[work.id] ? <img src={images[work.id]} alt="" /> : <span className="work-placeholder"><Icon name="spark" /></span>}
        <span className="work-meta"><strong>{new Date(work.createdAt).toLocaleDateString(dateLocale)}</strong><span>{work.prompt}</span></span>
      </button>)}</div>}
    </main>
    {selectedWork && <WorkDetailsDialog work={selectedWork} imageUrl={images[selectedWork.id]}
      onClose={() => setSelectedWork(null)} />}
  </>
}

function WorkDetailsDialog({ work: selectedWork, imageUrl, onClose }) {
  const { locale, t } = useLocale()
  const dateLocale = { 'zh-CN': 'zh-CN', 'zh-TW': 'zh-TW', en: 'en-US', ja: 'ja-JP' }[locale]
  const outputPreview = useProtectedPreview(selectedWork.imageUrl, imageUrl)
  const [referenceImages, setReferenceImages] = useState({})
  const [outputDimensions, setOutputDimensions] = useState('')
  const dialogRef = useRef(null)

  useEffect(() => {
    const dialog = dialogRef.current
    if (dialog && !dialog.open) dialog.showModal()
  }, [])

  useEffect(() => {
    setReferenceImages({})
    setOutputDimensions('')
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

  return <dialog className="work-detail-dialog" ref={dialogRef} aria-labelledby="work-detail-title" onClose={onClose}>
      <header className="work-detail-header"><div><p className="eyebrow">{t('works.detailEyebrow')}</p><h2 id="work-detail-title">{t('works.detailTitle')}</h2></div><button className="icon-button" type="button" onClick={() => dialogRef.current?.close()} aria-label={t('works.closeDetails')}><Icon name="close" /></button></header>
      <div className="work-detail-layout">
        <section className="work-detail-output" aria-label={t('works.output')}>
          <div className="work-detail-image">{outputPreview.url
            ? <img src={outputPreview.url} alt={t('works.output')} onLoad={(event) => setOutputDimensions(`${event.currentTarget.naturalWidth} × ${event.currentTarget.naturalHeight}`)} />
            : outputPreview.failed ? <button className="quiet-button" type="button" onClick={outputPreview.retryPreview}>{t('analysis.retryPreview')}</button>
              : <Icon name="spark" size={34} />}</div>
          <div className="work-detail-facts"><div><span>{t('works.outputFile')}</span><strong>{selectedWork.outputFilename || '—'}</strong></div><div><span>{t('works.imageFormat')}</span><strong>{selectedWork.mediaType?.replace('image/', '').toUpperCase() || '—'}</strong></div><div><span>{t('works.imageSize')}</span><strong>{formatSize(selectedWork.outputSizeBytes)}</strong></div><div><span>{t('works.dimensions')}</span><strong>{outputDimensions || '—'}</strong></div><div><span>{t('works.outputCount')}</span><strong>{selectedWork.generatedImageCount ?? 1}</strong></div></div>
        </section>
        <div className="work-detail-info">
          <section className="work-detail-section"><h3>{t('works.generationInfo')}</h3><dl><div><dt>{t('works.provider')}</dt><dd>{selectedWork.provider || '—'}</dd></div><div><dt>{t('works.model')}</dt><dd>{selectedWork.model || '—'}</dd></div><div><dt>{t('works.createdAt')}</dt><dd>{selectedWork.createdAt ? new Date(selectedWork.createdAt).toLocaleString(dateLocale) : '—'}</dd></div><div><dt>{t('works.referenceCount')}</dt><dd>{t('works.usedReferences', { count: (selectedWork.references || []).length })}</dd></div></dl></section>
          <section className="work-detail-section"><h3>{t('works.prompt')}</h3><p className="work-detail-prompt">{selectedWork.prompt || '—'}</p></section>
          <section className="work-detail-section"><h3>{t('works.references')}</h3>{selectedWork.references?.length ? <div className="work-reference-list">{selectedWork.references.map((reference) => <article className="work-reference" key={reference.role}><div className="work-reference-image">{referenceImages[reference.role] ? <img src={referenceImages[reference.role]} alt={reference.filename} /> : <Icon name="image" />}</div><div><strong>{roleLabel(reference.role)}</strong><span>{reference.filename || '—'}</span><small>{reference.mediaType?.replace('image/', '').toUpperCase() || '—'} · {formatSize(reference.sizeBytes)}</small></div></article>)}</div> : <p className="work-detail-muted">{t('works.noReferences')}</p>}</section>
        </div>
      </div>
    </dialog>
}

function WardrobeView({ items, images, loading, busy, inputRef, onUpload, onAdd }) {
  const { locale, t } = useLocale()
  const dateLocale = { 'zh-CN': 'zh-CN', 'zh-TW': 'zh-TW', en: 'en-US', ja: 'ja-JP' }[locale]
  return <main className="wardrobe-main"><input ref={inputRef} type="file" accept="image/*" hidden onChange={onUpload} /><div className="page-heading"><div><h2>{t('wardrobe.title')}</h2></div><button className="primary-button compact" onClick={onAdd} disabled={busy}><Icon name="plus" />{t('wardrobe.add')}</button></div>{loading ? <div className="empty-state">{t('wardrobe.loading')}</div> : items.length === 0 ? <div className="wardrobe-empty"><div className="empty-orbit"><Icon name="hanger" size={32} /></div><h3>{t('wardrobe.empty')}</h3><p>{t('wardrobe.hint')}</p><button className="quiet-button" onClick={onAdd}><Icon name="upload" />{t('wardrobe.uploadFirst')}</button></div> : <div className="wardrobe-grid">{items.map((item) => <article className="wardrobe-card" key={item.id}><div className="wardrobe-image">{images[item.id] ? <img src={images[item.id]} alt={item.originalFilename} /> : <Icon name="hanger" size={28} />}<span>{item.status}</span></div><div><strong>{item.originalFilename}</strong><small>{new Date(item.createdAt).toLocaleDateString(dateLocale)} · {t('wardrobe.size', { size: (item.sizeBytes / 1024).toFixed(0) })}</small></div></article>)}</div>}</main>
}

export default App
