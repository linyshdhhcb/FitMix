import { useEffect, useMemo, useRef, useState } from 'react'
import {
  clearSession,
  createWork,
  createAnalysisTask,
  fetchProtectedImage,
  getAnalysisTask,
  getMaterialCatalog,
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
import fallbackStage from '../design-demos/assets/face-1.webp'

const resultLabels = { GARMENT: '服装', BACKGROUND: '背景', POSE: '姿势' }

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
      setMessage('验证码已发送，请检查邮箱')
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
    <div className="auth-mark"><span>FM</span><small>FITMIX / DARKROOM</small></div>
    <section className="auth-card">
      <p className="eyebrow">PERSONAL IMAGE STUDIO · 01</p>
      <h1>把衣服，<br /><em>放进你的画面。</em></h1>
      <p className="auth-intro">用邮箱验证码登录，开始整理衣橱，解析每一张灵感图。</p>
      <form onSubmit={sent ? handleVerify : handleCode}>
        <label>邮箱地址<input type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" required autoComplete="email" /></label>
        {sent && <label>验证码<input className="code-input" inputMode="numeric" maxLength="6" value={code} onChange={(event) => setCode(event.target.value.replace(/\D/g, ''))} placeholder="000000" required autoFocus /></label>}
        <button className="primary-button" disabled={busy || cooldown > 0 && !sent} type="submit">{busy ? '正在处理…' : sent ? '进入 FitMix' : cooldown ? `${cooldown}s 后重发` : '发送验证码'}<Icon name="arrow" /></button>
      </form>
      {sent && <button className="text-button" disabled={busy || cooldown > 0} onClick={handleCode}>重新发送验证码</button>}
      {message && <p className="form-message" role="status">{message}</p>}
      <p className="auth-footnote">继续即表示你同意 FitMix 的隐私说明。图片只用于你的创作空间。</p>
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
    if (!nextFile || !nextFile.type.startsWith('image/')) { setNotice('请选择 JPG、PNG 或 WebP 图片'); return }
    if (previewUrl) URL.revokeObjectURL(previewUrl)
    const nextPreviewUrl = URL.createObjectURL(nextFile)
    setFile(nextFile); setPreviewUrl(nextPreviewUrl); setStageImage(nextPreviewUrl); setTask(null); setResultImages({}); setNotice('图片已载入，准备解析')
  }

  async function startAnalysis() {
    if (!file) return inputRef.current?.click()
    setBusy(true); setNotice('解析任务已提交，正在等待模型返回…')
    try { setTask(await createAnalysisTask(file)) } catch (error) { setNotice(error.message) } finally { setBusy(false) }
  }

  async function saveToWardrobe() {
    if (!file) return setNotice('先载入一张服装图片')
    setBusy(true); setNotice('正在保存到衣橱…')
    try { await uploadWardrobe(file); setNotice('已保存到衣橱素材库') } catch (error) { setNotice(error.message) } finally { setBusy(false) }
  }

  async function handleWardrobeUpload(event) {
    const nextFile = event.target.files?.[0]
    if (!nextFile) return
    setBusy(true); setNotice('正在保存衣橱素材…')
    try { const item = await uploadWardrobe(nextFile); setWardrobe((items) => [item, ...items]); setNotice('衣橱素材已保存') } catch (error) { setNotice(error.message) } finally { setBusy(false); event.target.value = '' }
  }

  async function handleGenerate(slots, prompt) {
    const form = new FormData()
    form.append('prompt', prompt)
    for (const [role, value] of Object.entries(slots)) {
      if (value?.originalUrl) {
        const response = await fetch(value.originalUrl)
        if (!response.ok) throw new Error(`无法读取本地${role}素材`)
        const blob = await response.blob()
        form.append(role.toLowerCase(), blob, value.filename || `${role.toLowerCase()}.png`)
      }
      else if (value?.catalogId) form.append(`${role}Id`, value.catalogId)
      else if (value instanceof File) form.append(role.toLowerCase(), value)
      else if (value instanceof Blob) form.append(role.toLowerCase(), value, `${role.toLowerCase()}.png`)
      else if (value?.file instanceof File) form.append(role.toLowerCase(), value.file)
      else if (value?.blob instanceof Blob) form.append(role.toLowerCase(), value.blob, `${role.toLowerCase()}.png`)
    }
    setBusy(true); setNotice('正在生成造型，请稍候…')
    try {
      const work = await createWork(form)
      setWorks((current) => [work, ...current])
      setActiveView('works')
      setNotice('造型已生成并保存到作品')
    } catch (error) { setNotice(error.message) } finally { setBusy(false) }
  }

  const statusLabel = task ? ({ PENDING: '排队中', PROCESSING: '解析中', COMPLETED: '已完成', PARTIAL_SUCCESS: '部分完成', FAILED: '失败' }[task.status] || task.status) : '等待图片'
  const completedCount = task?.results?.filter((item) => item.status === 'COMPLETED').length || 0

  return <div className={`app-shell app-view-${activeView}`}>
    <div className="stage"><img className="stage-image" src={previewUrl || stageImage || fallbackStage} alt="当前创作画面" /></div>
    <header className="topbar"><div className="brand"><span>FitMix</span><small>暗房</small></div><nav className="top-nav" aria-label="主导航"><button className={activeView === 'analysis' ? 'active' : ''} onClick={() => setActiveView('analysis')}>图片解析</button><button className={activeView === 'studio' ? 'active' : ''} onClick={() => setActiveView('studio')}>造型工作台</button><button className={activeView === 'wardrobe' ? 'active' : ''} onClick={() => setActiveView('wardrobe')}>衣橱</button><button className={activeView === 'works' ? 'active' : ''} onClick={() => setActiveView('works')}>作品</button></nav><div className="top-status">模型状态 <b>● 已连接</b><button className="profile-exit" onClick={async () => { await logout(); onLogout() }} aria-label="退出登录">退出</button></div></header>
    <div className="workspace">
      <aside className="rail" aria-label="主导航">
        <button className="rail-button rail-origin active" onClick={() => setActiveView('analysis')} aria-label="原图">◉</button>
        <div className="rail-line" />
        <button className={activeView === 'analysis' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('analysis')} aria-label="图片解析">01</button>
        <button className={activeView === 'studio' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('studio')} aria-label="造型工作台">02</button>
        <button className={activeView === 'wardrobe' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('wardrobe')} aria-label="衣橱">03</button>
        <button className={activeView === 'works' ? 'rail-button active' : 'rail-button'} onClick={() => setActiveView('works')} aria-label="作品">04</button>
        <label className="rail-label">拆解视图</label>
      </aside>
      <div className="view-layer">{activeView === 'studio' ? <StudioView wardrobe={wardrobe} images={wardrobeImages} busy={busy} onGenerate={handleGenerate} onOpenSources={() => setSourcesOpen(true)} onStageImage={setStageImage} /> : activeView === 'analysis' ? <>
        <main className="analysis-view">
          <input ref={inputRef} type="file" accept="image/*" hidden onChange={(event) => selectFile(event.target.files?.[0])} />
          <section className="left-copy"><h1>一张照片，<br />三种素材。</h1><p>把人物照片中的服装、背景和姿势分开保存，之后可以在工作台里重新组合。</p><div className="progress"><span className="done" /><span /><span /></div></section>
          <div className="analysis-actions"><button className="quiet-button" onClick={saveToWardrobe} disabled={!file || busy}><Icon name="hanger" />存入衣橱</button><button className="primary-button" onClick={startAnalysis} disabled={busy}>{busy ? '处理中…' : task && !['FAILED'].includes(task.status) ? '重新解析' : '开始解析'}<Icon name="arrow" /></button></div>
        </main>
        <Inspector task={task} file={file} previewUrl={previewUrl} statusLabel={statusLabel} completedCount={completedCount} resultImages={resultImages} onUpload={() => inputRef.current?.click()} onCancel={() => { setTask(null); setResultImages({}); setNotice('任务已取消') }} />
      </> : activeView === 'works' ? <WorksView works={works} images={workImages} /> : <WardrobeView items={wardrobe} images={wardrobeImages} loading={loadingWardrobe} busy={busy} inputRef={wardrobeInputRef} onUpload={handleWardrobeUpload} onAdd={() => wardrobeInputRef.current?.click()} />}</div>
    </div>
    {sourcesOpen && <SourcePanel onClose={() => setSourcesOpen(false)} />}
    {notice && <button className="toast" onClick={() => setNotice('')}><span className="toast-dot" />{notice}<Icon name="close" size={15} /></button>}
  </div>
}

function SourcePanel({ onClose }) {
  return <div className="source-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
    <section className="source-panel" role="dialog" aria-modal="true" aria-labelledby="source-title">
      <div className="source-panel-head"><div><p className="eyebrow">REFERENCE LIBRARIES / 04</p><h2 id="source-title">默认素材来源</h2></div><button className="icon-button" onClick={onClose} aria-label="关闭"><Icon name="close" /></button></div>
      <p className="source-panel-intro">FitMix 只提供图库入口，不在仓库内打包图库图片，也不会批量或自动下载受限素材。打开图库后，请按来源方条款逐项选择和使用。</p>
      <div className="source-cards">{materialSources.map((source, index) => <article className="source-card" key={source.code}><div className="source-card-index">0{index + 1}</div><div className="source-card-copy"><div className="source-card-title"><span>{source.slot}</span><strong>{source.code}</strong></div><p>{source.description}</p><small>{source.terms}</small><a href={source.url} target="_blank" rel="noreferrer">打开图库 <Icon name="arrow" size={14} /></a></div></article>)}</div>
      <p className="source-panel-foot">素材来源与使用责任以图库页面当前条款为准。FitMix 不声明拥有这些图库内容。</p>
    </section>
  </div>
}

function Inspector({ task, file, previewUrl, statusLabel, completedCount, resultImages, onUpload, onCancel }) {
  const title = task ? `正在拆解 ${file?.name || `portrait-${task.id.slice(0, 6)}`}` : '等待上传图片'
  return <aside className="inspector"><div className="inspector-head"><div><p className="eyebrow">TASK IN PROGRESS</p><h2>{title}</h2></div><button className="icon" onClick={onCancel} aria-label="关闭任务"><Icon name="close" size={16} /></button></div>{previewUrl ? <div className="source-card"><img src={previewUrl} alt="原始图片" /><div><span>source / {file?.name || 'portrait-001'}</span><span>{file?.type?.split('/')[1]?.toUpperCase() || 'JPG'} · {file?.size ? `${(file.size / 1024 / 1024).toFixed(1)} MB` : '—'}</span></div></div> : <button className="source-empty" onClick={onUpload}><Icon name="upload" size={20} /><span>选择一张人物照片</span><small>JPG · PNG · WebP</small></button>}<div className="extract">{['GARMENT', 'BACKGROUND', 'POSE'].map((type, index) => { const result = task?.results?.find((item) => item.type === type); const done = result?.status === 'COMPLETED'; const state = done ? '已完成' : result?.status === 'PROCESSING' ? '解析中' : task?.status === 'FAILED' ? '失败' : '排队中'; return <div className="extract-row" key={type}><span className="no">0{index + 1}</span><div><strong>{resultLabels[type]}</strong><small>{type === 'GARMENT' ? '保留材质与轮廓' : type === 'BACKGROUND' ? '自然补全场景' : '保持朝向与机位'}</small>{resultImages[type] && <img src={resultImages[type]} alt={`${resultLabels[type]}结果`} />}</div><span className={done ? 'state ready' : 'state'}>{state}</span></div> })}</div><div className="bottom"><button className="secondary" onClick={onCancel}>取消任务</button><button className="primary" onClick={onUpload}>换一张图片</button></div><div className="hint">{task ? `已完成 ${completedCount} / 3 项 · ${statusLabel}` : '任务完成后，结果会自动进入你的衣橱素材库'}</div></aside>
}

const studioSlots = [
  ['face', '人脸', 'FACE REFERENCE', '保留人物身份与面部特征'],
  ['garment', '服装', 'COSTUME-DB-01', '选择一件衣服作为主体'],
  ['pose', '姿势', 'POSE-DB-01', '保留动作、朝向与构图'],
  ['background', '背景', '自定义场景', '上传或生成一个场景'],
]

function StudioView({ wardrobe, images, busy, onGenerate, onOpenSources, onStageImage }) {
  const [slots, setSlots] = useState({ face: null, garment: null, pose: null, background: null })
  const [prompt, setPrompt] = useState('生成一套自然、完整、适合日常穿着的全身造型。保留所选服装的材质、颜色与轮廓。')
  const [catalogs, setCatalogs] = useState({})
  const [catalogErrors, setCatalogErrors] = useState({})
  const [filters, setFilters] = useState({ FACE: '', GARMENT: '', POSE: '' })
  const [activePicker, setActivePicker] = useState(null)
  const [localCharacters, setLocalCharacters] = useState([])

  useEffect(() => {
    let disposed = false
    ;['FACE', 'GARMENT', 'POSE'].forEach(async (slot) => {
      try {
        const catalog = await getMaterialCatalog(slot)
        if (!disposed) setCatalogs((current) => ({ ...current, [slot]: catalog }))
      } catch (error) {
        if (!disposed) setCatalogErrors((current) => ({ ...current, [slot]: error.message }))
      }
    })
    return () => { disposed = true }
  }, [])

  useEffect(() => {
    fetch('/materials/character/catalog.json').then((response) => response.ok ? response.json() : []).then((rows) => {
      if (!Array.isArray(rows)) return
      setLocalCharacters(rows.map((row) => {
        const variant = row.variants?.[0]
        return { id: row.id, title: row.title?.zh || row.id, group: row.portrait?.hair || '', thumbnailUrl: `/materials/character/covers/${variant?.thumbnail?.split('/').pop()}`, localOriginalUrl: `/materials/character/originals/${variant?.original?.split('/').pop()}` }
      }).filter((row) => row.localOriginalUrl))
    }).catch(() => {})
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
    const materialKind = role.toLowerCase() === 'garment' ? 'costume' : role.toLowerCase()
    const thumbnailUrl = item.thumbnailUrl?.startsWith('/') ? item.thumbnailUrl : localMaterialUrl(materialKind, 'covers', item.thumbnailUrl) || item.thumbnailUrl
    const originalUrl = item.localOriginalUrl || localMaterialUrl(materialKind, 'originals', item.fullUrl)
    setSlots((current) => ({ ...current, [role.toLowerCase()]: { catalogId: item.id, title: item.title || item.id, thumbnailUrl, originalUrl, filename: originalUrl?.split('/').pop() } }))
    if (thumbnailUrl) onStageImage(thumbnailUrl)
    setActivePicker(null)
  }

  const selectedCount = Object.values(slots).filter(Boolean).length
  return <main className="studio-main">
    <div className="page-heading"><div><h2>组合一套造型</h2><p className="studio-lead">从四个素材槽位开始，把现实衣物放进一张新的画面。</p></div><button className="quiet-button" onClick={onOpenSources}><Icon name="arrow" />浏览默认图库</button></div>
    <div className="studio-layout"><section className="studio-board"><div className="slot-grid">{studioSlots.map(([role, label, source, hint], index) => { const selected = slots[role]; const catalog = catalogs[role.toUpperCase()]; return <article className={selected ? 'slot-card selected' : 'slot-card'} key={role}>
      <div className="slot-top"><span className="slot-number">0{index + 1}</span><span className="slot-source">{catalog?.sourceCode || source}</span></div>
      <button className="slot-preview" onClick={() => setActivePicker(role)} aria-label={`选择${label}`}><div className="slot-preview-media">{selected?.thumbnailUrl ? <img src={selected.thumbnailUrl} alt="" /> : <Icon name={role === 'garment' ? 'hanger' : role === 'background' ? 'image' : 'spark'} size={25} />}</div><span>{selected ? '点击更换素材' : '点击选择素材'}</span></button>
      <div className="slot-title-row"><h3>{label}</h3></div><p>{selected ? (selected.title || '已选择素材') : hint}</p>{selected && <span className="slot-selected"><Icon name="check" size={13} />已选择</span>}
    </article> })}</div><label className="prompt-field"><span>创作指令 <small>可选</small></span><textarea value={prompt} onChange={(event) => setPrompt(event.target.value)} rows="3" /></label><div className="studio-footer"><span>{selectedCount} / 4 个素材已选择</span><button className="primary-button" disabled={!selectedCount || busy} onClick={() => onGenerate(slots, prompt)}>{busy ? '正在生成…' : '开始生成'}<Icon name="arrow" /></button></div></section><aside className="studio-side"><p className="eyebrow">WORKFLOW</p><div className="workflow-list"><div className="workflow-step active"><b>01</b><span>选择参考素材<small>图库缩略图直接选择</small></span></div><div className="workflow-step"><b>02</b><span>图片模型生成<small>gpt-image-2</small></span></div><div className="workflow-step"><b>03</b><span>保存到作品<small>可继续编辑和导出</small></span></div></div><div className="studio-note"><span>⌁</span><p>缩略图来自图库目录；只有你点击生成时，后端才会单项读取选中的原图。</p></div></aside></div>
    {activePicker && <MaterialPickerDialog role={activePicker} label={studioSlots.find(([role]) => role === activePicker)?.[1]} catalog={catalogs[activePicker.toUpperCase()]} error={catalogErrors[activePicker.toUpperCase()]} filter={filters[activePicker.toUpperCase()]} selectedId={slots[activePicker]?.catalogId} wardrobe={activePicker === 'garment' ? wardrobe : []} wardrobeImages={images} localCharacters={activePicker === 'face' ? localCharacters : []} onFilter={(value) => setFilters((current) => ({ ...current, [activePicker.toUpperCase()]: value }))} onSelect={(item) => chooseCatalog(activePicker, item)} onWardrobeSelect={chooseWardrobe} onLocal={(event) => chooseFile(activePicker, event)} onClose={() => setActivePicker(null)} />}
  </main>
}

function MaterialPickerDialog({ role, label, catalog, error, filter, selectedId, wardrobe, wardrobeImages, localCharacters, onFilter, onSelect, onWardrobeSelect, onLocal, onClose }) {
  return <div className="material-picker-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}><section className="material-picker" role="dialog" aria-modal="true" aria-labelledby="material-picker-title"><div className="material-picker-head"><div><p className="eyebrow">MATERIAL SELECTOR / {role.toUpperCase()}</p><h2 id="material-picker-title">选择{label}</h2></div><button className="icon-button" onClick={onClose} aria-label="关闭"><Icon name="close" /></button></div><div className="material-picker-local"><span>本地素材</span><label className="quiet-button">添加本地素材<input type="file" accept="image/*" hidden onChange={onLocal} /></label></div>{role === 'face' && localCharacters.length > 0 && <div className="material-picker-section"><p className="picker-section-title">仓库人物素材 · {localCharacters.length} 项</p><div className="catalog-grid picker-wardrobe-grid">{localCharacters.map((item) => <button className="catalog-item" key={item.id} onClick={() => onSelect(item)} title={item.title}><img loading="lazy" src={item.thumbnailUrl} alt={item.title} /><span>{item.title}</span></button>)}</div></div>}{role === 'garment' && wardrobe.length > 0 && <div className="material-picker-section"><p className="picker-section-title">我的衣橱</p><div className="catalog-grid picker-wardrobe-grid">{wardrobe.map((item) => <button className="catalog-item" key={item.id} onClick={() => onWardrobeSelect(item)}><img src={wardrobeImages[item.id]} alt={item.originalFilename} /><span>{item.originalFilename}</span></button>)}</div></div>}{catalog ? <div className="material-picker-section"><p className="picker-section-title">外部图库 · {catalog.sourceCode} · {catalog.items.length} 项</p><CatalogPicker role={role.toUpperCase()} catalog={catalog} filter={filter} error={error} selectedId={selectedId} onFilter={onFilter} onSelect={onSelect} /></div> : <div className="catalog-status">{error ? '该素材暂时没有外部图库，请从本地添加。' : '正在载入外部图库…'}</div>}</section></div>
}

function CatalogPicker({ role, catalog, filter, error, selectedId, onFilter, onSelect }) {
  if (error) return <div className="catalog-status">图库暂时不可用，请使用本地上传。</div>
  if (!catalog) return <div className="catalog-status">正在载入图库目录…</div>
  return <CatalogGrid role={role} catalog={catalog} filter={filter} selectedId={selectedId} onFilter={onFilter} onSelect={onSelect} />
}

function CatalogGrid({ role, catalog, filter, selectedId, onFilter, onSelect }) {
  const [query, setQuery] = useState('')
  const [limit, setLimit] = useState(60)
  useEffect(() => { setLimit(60) }, [filter, query, role])
  const filtered = catalog.items.filter((item) => (!filter || item.group === filter) && (!query || `${item.id} ${item.title || ''} ${item.group || ''} ${item.set || ''}`.toLowerCase().includes(query.trim().toLowerCase())))
  const items = filtered.slice(0, limit)
  return <div className="catalog-picker"><div className="catalog-toolbar"><input type="search" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="搜索名称、编号或分类" aria-label="搜索图库" /><span>{filtered.length} 项</span></div><div className="catalog-filters"><button className={!filter ? 'active' : ''} onClick={() => onFilter('')}>全部</button>{catalog.groups.map((group) => <button className={filter === group ? 'active' : ''} key={group} onClick={() => onFilter(group)}>{group}</button>)}</div><div className="catalog-grid">{items.map((item) => { const kind = role === 'GARMENT' ? 'costume' : role.toLowerCase(); const localThumb = ['pose', 'costume'].includes(kind) ? localMaterialUrl(kind, 'covers', item.thumbnailUrl) : null; return <button className={selectedId === item.id ? 'catalog-item selected' : 'catalog-item'} key={item.id} onClick={() => onSelect(item)} title={item.title || item.id}><img loading="lazy" src={localThumb || item.thumbnailUrl} onError={(event) => { if (localThumb) event.currentTarget.src = item.thumbnailUrl }} alt={item.title || item.id} /><span>{item.title || item.id}</span></button> })}</div>{items.length < filtered.length && <button className="catalog-load-more" onClick={() => setLimit((current) => current + 60)}>加载更多（{items.length}/{filtered.length}）</button>}</div>
}

function localMaterialUrl(kind, folder, sourceUrl) {
  if (!sourceUrl) return null
  const filename = new URL(sourceUrl).pathname.split('/').pop()
  return `/materials/${kind}/${folder}/${filename}`
}

function WorksView({ works, images }) {
  return <main className="works-main"><div className="page-heading"><div><h2>作品</h2></div><span className="counter">{works.length} SAVED LOOKS</span></div>{works.length === 0 ? <div className="wardrobe-empty"><div className="empty-orbit"><Icon name="spark" size={30} /></div><h3>还没有作品</h3><p>在造型工作台选择素材并生成第一套造型。</p></div> : <div className="works-grid">{works.map((work) => <article className="work-card" key={work.id}>{images[work.id] ? <img src={images[work.id]} alt="生成的穿搭作品" /> : <div className="work-placeholder"><Icon name="spark" /></div>}<div className="work-meta"><strong>{new Date(work.createdAt).toLocaleDateString('zh-CN')}</strong><span>{work.prompt}</span></div></article>)}</div>}</main>
}

function WardrobeView({ items, images, loading, busy, inputRef, onUpload, onAdd }) {
  return <main className="wardrobe-main"><input ref={inputRef} type="file" accept="image/*" hidden onChange={onUpload} /><div className="page-heading"><div><h2>我的衣橱</h2></div><button className="primary-button compact" onClick={onAdd} disabled={busy}><Icon name="plus" />添加服装</button></div>{loading ? <div className="empty-state">正在读取衣橱素材…</div> : items.length === 0 ? <div className="wardrobe-empty"><div className="empty-orbit"><Icon name="hanger" size={32} /></div><h3>衣橱还是空的</h3><p>把你已有的衣服拍下来，建立属于你的服装图库。</p><button className="quiet-button" onClick={onAdd}><Icon name="upload" />上传第一件</button></div> : <div className="wardrobe-grid">{items.map((item) => <article className="wardrobe-card" key={item.id}><div className="wardrobe-image">{images[item.id] ? <img src={images[item.id]} alt={item.originalFilename} /> : <Icon name="hanger" size={28} />}<span>{item.status}</span></div><div><strong>{item.originalFilename}</strong><small>{new Date(item.createdAt).toLocaleDateString('zh-CN')} · {(item.sizeBytes / 1024).toFixed(0)} KB</small></div></article>)}</div>}</main>
}

export default App
