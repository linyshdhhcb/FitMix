import { useEffect, useState } from 'react'

export const locales = [
  { code: 'zh-CN', label: '简体中文' },
  { code: 'zh-TW', label: '繁體中文' },
  { code: 'en', label: 'English' },
  { code: 'ja', label: '日本語' },
]

const messages = {
  'zh-CN': {
    'analysis.imageReady': '图片已就绪',
    'analysis.loadingPreview': '正在加载预览…',
    'analysis.retryPreview': '预览加载失败，重试',
    'analysis.openPreview': '查看{label}大图',
    'analysis.download': '下载',
    'analysis.history': '解析记录',
    'analysis.historyLoading': '正在加载解析记录…',
    'analysis.historyEmpty': '还没有解析记录',
    'studio.history': '任务执行记录',
    'studio.historyEmpty': '还没有造型生成记录',
    'studio.historyTimeout': '模型服务超时',
    'studio.historyUnconfirmed': '结果未确认',
    'history.loading': '正在加载任务记录…',
    'analysis.saveToLibrary': '存入图库',
    'analysis.savingToLibrary': '保存中…',
    'analysis.savedToLibrary': '已存入图库',
    'analysis.personalLibrary': '我的图库',
    'analysis.libraryEmpty': '还没有保存的素材',
    'analysis.providerTimeout': '模型服务响应超时，可重新解析。',
    'analysis.styleMismatch': '结果与图库要求的图片格式不符，可重新解析。',
    'analysis.previous': '上一页',
    'analysis.next': '下一页',
    'language.label': '语言', 'brand.darkroom': '暗房', 'status.model': '模型状态', 'status.connected': '已连接', 'action.logout': '退出',
    'auth.eyebrow': 'PERSONAL IMAGE STUDIO · 01', 'auth.title': '把衣服，|放进你的画面。', 'auth.intro': '用邮箱验证码登录，开始整理衣橱，解析每一张灵感图。', 'auth.email': '邮箱地址', 'auth.code': '验证码', 'auth.processing': '正在处理…', 'auth.enter': '进入 FitMix', 'auth.send': '发送验证码', 'auth.resend': '重新发送验证码', 'auth.resendIn': '{seconds}s 后重发', 'auth.sent': '验证码已发送，请检查邮箱', 'auth.footnote': '继续即表示你同意 FitMix 的隐私说明。图片只用于你的创作空间。',
    'nav.analysis': '图片解析', 'nav.studio': '造型工作台', 'nav.wardrobe': '衣橱', 'nav.works': '作品', 'nav.main': '主导航', 'nav.original': '原图', 'nav.breakdown': '拆解视图',
    'analysis.title': '一张照片，|三种素材。', 'analysis.description': '把人物照片中的服装、背景和姿势分开保存，之后可以在工作台里重新组合。', 'analysis.saveWardrobe': '存入衣橱', 'analysis.processing': '处理中…', 'analysis.restart': '重新解析', 'analysis.start': '开始解析', 'analysis.cancelled': '任务已取消', 'analysis.uploadTitle': '等待上传图片', 'analysis.panelEyebrow': '图片解析', 'analysis.taskInProgress': '任务进行中', 'analysis.choosePerson': '选择一张人物照片', 'analysis.cancel': '取消任务', 'analysis.changeImage': '换一张图片', 'analysis.resultHint': '任务完成后，结果会自动进入你的衣橱素材库', 'analysis.keepGarment': '保留材质与轮廓', 'analysis.fillScene': '自然补全场景', 'analysis.keepPose': '保持朝向与机位', 'analysis.source': '原始图片', 'analysis.queue': '排队中', 'analysis.running': '解析中', 'analysis.failed': '失败', 'analysis.done': '已完成', 'analysis.partial': '部分完成', 'analysis.waiting': '等待图片', 'analysis.fileTypes': '请选择 JPG、PNG 或 WebP 图片', 'analysis.loaded': '图片已载入，准备解析', 'analysis.submitted': '解析任务已提交，正在等待模型返回…', 'analysis.loadGarment': '先载入一张服装图片', 'analysis.saving': '正在保存到衣橱…', 'analysis.saved': '已保存到衣橱素材库', 'analysis.savingItem': '正在保存衣橱素材…', 'analysis.savedItem': '衣橱素材已保存',
    'role.face': '人脸', 'role.garment': '服装', 'role.pose': '姿势', 'role.background': '背景', 'hint.face': '保留人物身份与面部特征', 'hint.garment': '选择一件衣服作为主体', 'hint.pose': '保留动作、朝向与构图', 'hint.background': '上传或生成一个场景',
    'studio.title': '组合一套造型', 'studio.lead': '从四个素材槽位开始，把现实衣物放进一张新的画面。', 'studio.browse': '浏览默认图库', 'studio.addLocal': '添加本地素材', 'studio.local': '本地素材', 'studio.choose': '点击选择素材', 'studio.change': '点击更换素材', 'studio.selected': '已选择', 'studio.selectedTitle': '已选择素材', 'studio.prompt': '创作指令', 'studio.optional': '可选', 'studio.promptDefault': '生成一套自然、完整、适合日常穿着的全身造型。保留所选服装的材质、颜色与轮廓。', 'studio.selectedCount': '{count} / 4 个素材已选择', 'studio.generating': '正在生成…', 'studio.generate': '开始生成', 'studio.workflow': '选择参考素材', 'studio.workflowHint': '图库缩略图直接选择', 'studio.model': '图片模型生成', 'studio.saveWork': '保存到作品', 'studio.editExport': '可继续编辑和导出', 'studio.note': '图库图片和生成参考均读取 FitMix 本地素材目录。', 'studio.loadingCatalog': '正在载入本地素材…', 'studio.catalogError': '本地素材目录暂时不可用，请添加本地素材。', 'studio.catalogTitle': 'FitMix 本地图库 · {count} 项', 'studio.catalogSearch': '搜索名称、编号或分类', 'studio.all': '全部', 'studio.loadMore': '加载更多（{shown}/{total}）', 'studio.unreadable': '无法读取本地{role}素材', 'studio.generatingNotice': '正在生成造型，请稍候…', 'studio.generated': '造型已生成并保存到作品',
    'group.中长发': '中长发', 'group.长发': '长发', 'group.人物': '人物', 'group.短发': '短发', 'group.人脸': '人脸', 'group.秋日穿搭': '秋日穿搭', 'group.派对礼服': '派对礼服', 'group.春日穿搭': '春日穿搭', 'group.夏日穿搭': '夏日穿搭', 'group.冬日穿搭': '冬日穿搭', 'group.斜侧': '斜侧', 'group.正面': '正面', 'group.俯视': '俯视', 'group.仰视': '仰视', 'group.侧面': '侧面',
    'catalog.dialogTitle': '选择{role}', 'catalog.close': '关闭', 'catalog.error': '本地图库暂时不可用，请添加本地素材。', 'catalog.loading': '正在读取本地图库…', 'catalog.searchLabel': '搜索图库',
    'source.title': '默认素材来源', 'source.intro': 'FitMix 提供默认图库的来源说明。图库素材按来源方条款使用。', 'source.poseDescription': '姿势参考图库', 'source.costumeDescription': '服装参考图库', 'source.faceDescription': '人脸参考图库', 'source.poseTerms': '免费使用（含商用）；禁止再分发、批量下载或使用工具自动下载', 'source.faceTerms': 'CC0；请勿用于冒充现实中的具体人物或不当内容', 'source.open': '查看来源图库', 'source.foot': '素材使用条款以来源图库当前说明为准。',
    'works.title': '作品', 'works.counter': '已保存作品', 'works.empty': '还没有作品', 'works.hint': '在造型工作台选择素材并生成第一套造型。', 'works.openDetails': '查看作品详情', 'works.detailEyebrow': '作品信息', 'works.detailTitle': '作品详情', 'works.closeDetails': '关闭作品详情', 'works.output': '生成成品', 'works.outputFile': '文件名', 'works.imageFormat': '图片格式', 'works.imageSize': '文件大小', 'works.dimensions': '图片尺寸', 'works.outputCount': '生成产物数量', 'works.generationInfo': '生成信息', 'works.provider': '模型厂商', 'works.model': '图片模型', 'works.createdAt': '生成时间', 'works.referenceCount': '参考素材', 'works.usedReferences': '使用 {count} 张图片组合生成', 'works.prompt': 'Prompt', 'works.references': '输入图片', 'works.noReferences': '此作品没有已保存的输入图片信息。',
    'wardrobe.title': '我的衣橱', 'wardrobe.add': '添加服装', 'wardrobe.loading': '正在读取衣橱素材…', 'wardrobe.empty': '衣橱还是空的', 'wardrobe.hint': '把你已有的衣服拍下来，建立属于你的服装图库。', 'wardrobe.uploadFirst': '上传第一件', 'wardrobe.status': '状态', 'wardrobe.size': '{size} KB',
    'api.sessionExpired': '登录已过期，请重新登录', 'api.requestFailed': '请求失败（{status}）', 'api.imageUnavailable': '结果图片暂时无法加载',
  },
  'zh-TW': {
    'analysis.imageReady': '圖片已就緒',
    'analysis.loadingPreview': '正在載入預覽…',
    'analysis.retryPreview': '預覽載入失敗，重試',
    'analysis.openPreview': '查看{label}大圖',
    'analysis.download': '下載',
    'analysis.history': '解析記錄',
    'analysis.historyLoading': '正在載入解析記錄…',
    'analysis.historyEmpty': '還沒有解析記錄',
    'studio.history': '任務執行記錄',
    'studio.historyEmpty': '還沒有造型生成記錄',
    'studio.historyTimeout': '模型服務逾時',
    'studio.historyUnconfirmed': '結果未確認',
    'history.loading': '正在載入任務記錄…',
    'analysis.saveToLibrary': '存入圖庫',
    'analysis.savingToLibrary': '儲存中…',
    'analysis.savedToLibrary': '已存入圖庫',
    'analysis.personalLibrary': '我的圖庫',
    'analysis.libraryEmpty': '還沒有儲存的素材',
    'analysis.providerTimeout': '模型服務回應逾時，可重新解析。',
    'analysis.styleMismatch': '結果與圖庫要求的圖片格式不符，可重新解析。',
    'analysis.previous': '上一頁',
    'analysis.next': '下一頁',
    'language.label': '語言', 'brand.darkroom': '暗房', 'status.model': '模型狀態', 'status.connected': '已連線', 'action.logout': '登出',
    'auth.eyebrow': 'PERSONAL IMAGE STUDIO · 01', 'auth.title': '把衣服，|放進你的畫面。', 'auth.intro': '使用電子郵件驗證碼登入，開始整理衣櫥，解析每一張靈感圖片。', 'auth.email': '電子郵件地址', 'auth.code': '驗證碼', 'auth.processing': '處理中…', 'auth.enter': '進入 FitMix', 'auth.send': '傳送驗證碼', 'auth.resend': '重新傳送驗證碼', 'auth.resendIn': '{seconds}s 後重新傳送', 'auth.sent': '驗證碼已傳送，請檢查電子郵件', 'auth.footnote': '繼續即表示你同意 FitMix 的隱私說明。圖片僅用於你的創作空間。',
    'nav.analysis': '圖片解析', 'nav.studio': '造型工作台', 'nav.wardrobe': '衣櫥', 'nav.works': '作品', 'nav.main': '主導覽', 'nav.original': '原圖', 'nav.breakdown': '拆解檢視',
    'analysis.title': '一張照片，|三種素材。', 'analysis.description': '將人物照片中的服裝、背景和姿勢分開保存，之後可在工作台重新組合。', 'analysis.saveWardrobe': '存入衣櫥', 'analysis.processing': '處理中…', 'analysis.restart': '重新解析', 'analysis.start': '開始解析', 'analysis.cancelled': '任務已取消', 'analysis.uploadTitle': '等待上傳圖片', 'analysis.panelEyebrow': '圖片解析', 'analysis.taskInProgress': '任務進行中', 'analysis.choosePerson': '選擇一張人物照片', 'analysis.cancel': '取消任務', 'analysis.changeImage': '更換圖片', 'analysis.resultHint': '任務完成後，結果會自動加入你的衣櫥素材庫', 'analysis.keepGarment': '保留材質與輪廓', 'analysis.fillScene': '自然補全場景', 'analysis.keepPose': '保持方向與拍攝角度', 'analysis.source': '原始圖片', 'analysis.queue': '排隊中', 'analysis.running': '解析中', 'analysis.failed': '失敗', 'analysis.done': '已完成', 'analysis.partial': '部分完成', 'analysis.waiting': '等待圖片', 'analysis.fileTypes': '請選擇 JPG、PNG 或 WebP 圖片', 'analysis.loaded': '圖片已載入，準備解析', 'analysis.submitted': '解析任務已送出，正在等待模型回應…', 'analysis.loadGarment': '請先載入一張服裝圖片', 'analysis.saving': '正在儲存到衣櫥…', 'analysis.saved': '已儲存到衣櫥素材庫', 'analysis.savingItem': '正在儲存衣櫥素材…', 'analysis.savedItem': '衣櫥素材已儲存',
    'role.face': '人臉', 'role.garment': '服裝', 'role.pose': '姿勢', 'role.background': '背景', 'hint.face': '保留人物身分與面部特徵', 'hint.garment': '選擇一件衣服作為主體', 'hint.pose': '保留動作、方向與構圖', 'hint.background': '上傳或生成場景',
    'studio.title': '組合一套造型', 'studio.lead': '從四個素材欄位開始，將真實衣物放進新的畫面。', 'studio.browse': '瀏覽預設素材庫', 'studio.addLocal': '新增本機素材', 'studio.local': '本機素材', 'studio.choose': '點擊選擇素材', 'studio.change': '點擊更換素材', 'studio.selected': '已選擇', 'studio.selectedTitle': '已選擇素材', 'studio.prompt': '創作指令', 'studio.optional': '選填', 'studio.promptDefault': '生成一套自然、完整、適合日常穿著的全身造型。保留所選服裝的材質、顏色與輪廓。', 'studio.selectedCount': '已選擇 {count} / 4 個素材', 'studio.generating': '正在生成…', 'studio.generate': '開始生成', 'studio.workflow': '選擇參考素材', 'studio.workflowHint': '直接選擇素材縮圖', 'studio.model': '圖片模型生成', 'studio.saveWork': '儲存到作品', 'studio.editExport': '可繼續編輯與匯出', 'studio.note': '圖庫圖片和生成參考皆讀取 FitMix 本機素材目錄。', 'studio.loadingCatalog': '正在載入本機素材…', 'studio.catalogError': '本機素材目錄暫時無法使用，請新增本機素材。', 'studio.catalogTitle': 'FitMix 本機素材庫 · {count} 項', 'studio.catalogSearch': '搜尋名稱、編號或分類', 'studio.all': '全部', 'studio.loadMore': '載入更多（{shown}/{total}）', 'studio.unreadable': '無法讀取本機{role}素材', 'studio.generatingNotice': '正在生成造型，請稍候…', 'studio.generated': '造型已生成並儲存到作品',
    'group.中长发': '中長髮', 'group.长发': '長髮', 'group.人物': '人物', 'group.短发': '短髮', 'group.人脸': '人臉', 'group.秋日穿搭': '秋日穿搭', 'group.派对礼服': '派對禮服', 'group.春日穿搭': '春日穿搭', 'group.夏日穿搭': '夏日穿搭', 'group.冬日穿搭': '冬日穿搭', 'group.斜侧': '斜側', 'group.正面': '正面', 'group.俯视': '俯視', 'group.仰视': '仰視', 'group.侧面': '側面',
    'catalog.dialogTitle': '選擇{role}', 'catalog.close': '關閉', 'catalog.error': '本機素材庫暫時無法使用，請新增本機素材。', 'catalog.loading': '正在讀取本機素材庫…', 'catalog.searchLabel': '搜尋素材庫',
    'source.title': '預設素材來源', 'source.intro': 'FitMix 提供預設素材庫的來源說明。請依來源方條款使用素材。', 'source.poseDescription': '姿勢參考素材庫', 'source.costumeDescription': '服裝參考素材庫', 'source.faceDescription': '人臉參考素材庫', 'source.poseTerms': '免費使用（含商用）；禁止再散布、批次下載或使用工具自動下載', 'source.faceTerms': 'CC0；請勿用於冒充現實中的特定人物或不當內容', 'source.open': '查看來源素材庫', 'source.foot': '素材使用條款以來源素材庫目前說明為準。',
    'works.title': '作品', 'works.counter': '已儲存作品', 'works.empty': '目前沒有作品', 'works.hint': '在造型工作台選擇素材並生成第一套造型。', 'works.openDetails': '查看作品詳細資訊', 'works.detailEyebrow': '作品資訊', 'works.detailTitle': '作品詳細資訊', 'works.closeDetails': '關閉作品詳細資訊', 'works.output': '生成成品', 'works.outputFile': '檔案名稱', 'works.imageFormat': '圖片格式', 'works.imageSize': '檔案大小', 'works.dimensions': '圖片尺寸', 'works.outputCount': '生成產物數量', 'works.generationInfo': '生成資訊', 'works.provider': '模型廠商', 'works.model': '圖片模型', 'works.createdAt': '生成時間', 'works.referenceCount': '參考素材', 'works.usedReferences': '使用 {count} 張圖片組合生成', 'works.prompt': 'Prompt', 'works.references': '輸入圖片', 'works.noReferences': '此作品沒有已儲存的輸入圖片資訊。',
    'wardrobe.title': '我的衣櫥', 'wardrobe.add': '新增服裝', 'wardrobe.loading': '正在讀取衣櫥素材…', 'wardrobe.empty': '衣櫥目前是空的', 'wardrobe.hint': '拍下你現有的衣服，建立專屬服裝素材庫。', 'wardrobe.uploadFirst': '上傳第一件', 'wardrobe.status': '狀態', 'wardrobe.size': '{size} KB',
    'api.sessionExpired': '登入已過期，請重新登入', 'api.requestFailed': '請求失敗（{status}）', 'api.imageUnavailable': '暫時無法載入結果圖片',
  },
  en: {
    'analysis.imageReady': 'Image ready',
    'analysis.loadingPreview': 'Loading preview…',
    'analysis.retryPreview': 'Preview unavailable. Retry',
    'analysis.openPreview': 'Enlarge {label}',
    'analysis.download': 'Download',
    'analysis.history': 'Analysis history',
    'analysis.historyLoading': 'Loading analysis history…',
    'analysis.historyEmpty': 'No analysis records yet',
    'studio.history': 'Generation history',
    'studio.historyEmpty': 'No outfit runs yet',
    'studio.historyTimeout': 'Model service timed out',
    'studio.historyUnconfirmed': 'Outcome unconfirmed',
    'history.loading': 'Loading task history…',
    'analysis.saveToLibrary': 'Save to library',
    'analysis.savingToLibrary': 'Saving…',
    'analysis.savedToLibrary': 'Saved to library',
    'analysis.personalLibrary': 'My library',
    'analysis.libraryEmpty': 'No saved materials yet',
    'analysis.providerTimeout': 'The image service timed out. You can run the analysis again.',
    'analysis.styleMismatch': 'The result did not match the catalog image format. You can run the analysis again.',
    'analysis.previous': 'Previous',
    'analysis.next': 'Next',
    'language.label': 'Language', 'brand.darkroom': 'Darkroom', 'status.model': 'Model', 'status.connected': 'Connected', 'action.logout': 'Sign out',
    'auth.eyebrow': 'PERSONAL IMAGE STUDIO · 01', 'auth.title': 'Bring your clothes|into the frame.', 'auth.intro': 'Sign in with an email code to organize your wardrobe and explore new looks.', 'auth.email': 'Email address', 'auth.code': 'Verification code', 'auth.processing': 'Working…', 'auth.enter': 'Enter FitMix', 'auth.send': 'Send code', 'auth.resend': 'Send a new code', 'auth.resendIn': 'Resend in {seconds}s', 'auth.sent': 'Code sent. Check your email.', 'auth.footnote': 'By continuing, you agree to the FitMix privacy notice. Images stay in your creative space.',
    'nav.analysis': 'Image analysis', 'nav.studio': 'Outfit studio', 'nav.wardrobe': 'Wardrobe', 'nav.works': 'Works', 'nav.main': 'Main navigation', 'nav.original': 'Original', 'nav.breakdown': 'Breakdown view',
    'analysis.title': 'One photo,|three materials.', 'analysis.description': 'Separate the outfit, background, and pose from a portrait, then combine them again in the studio.', 'analysis.saveWardrobe': 'Save to wardrobe', 'analysis.processing': 'Processing…', 'analysis.restart': 'Analyze again', 'analysis.start': 'Start analysis', 'analysis.cancelled': 'Task canceled', 'analysis.uploadTitle': 'Waiting for an image', 'analysis.panelEyebrow': 'IMAGE ANALYSIS', 'analysis.taskInProgress': 'TASK IN PROGRESS', 'analysis.choosePerson': 'Choose a portrait', 'analysis.cancel': 'Cancel task', 'analysis.changeImage': 'Choose another image', 'analysis.resultHint': 'Results will be added to your wardrobe when the task finishes.', 'analysis.keepGarment': 'Keep fabric and silhouette', 'analysis.fillScene': 'Rebuild the scene naturally', 'analysis.keepPose': 'Keep orientation and camera angle', 'analysis.source': 'Source image', 'analysis.queue': 'Queued', 'analysis.running': 'Analyzing', 'analysis.failed': 'Failed', 'analysis.done': 'Completed', 'analysis.partial': 'Partially completed', 'analysis.waiting': 'Waiting for image', 'analysis.fileTypes': 'Choose a JPG, PNG, or WebP image', 'analysis.loaded': 'Image loaded and ready to analyze', 'analysis.submitted': 'Analysis submitted. Waiting for the model…', 'analysis.loadGarment': 'Load a clothing image first', 'analysis.saving': 'Saving to wardrobe…', 'analysis.saved': 'Saved to wardrobe', 'analysis.savingItem': 'Saving wardrobe item…', 'analysis.savedItem': 'Wardrobe item saved',
    'role.face': 'Face', 'role.garment': 'Clothing', 'role.pose': 'Pose', 'role.background': 'Background', 'hint.face': 'Preserve identity and facial features', 'hint.garment': 'Choose a garment as the focus', 'hint.pose': 'Keep the action, angle, and framing', 'hint.background': 'Upload or create a scene',
    'studio.title': 'Compose an outfit', 'studio.lead': 'Start with four material slots and bring real clothing into a new image.', 'studio.browse': 'Browse source libraries', 'studio.addLocal': 'Add local image', 'studio.local': 'Local image', 'studio.choose': 'Choose material', 'studio.change': 'Change material', 'studio.selected': 'Selected', 'studio.selectedTitle': 'Material selected', 'studio.prompt': 'Prompt', 'studio.optional': 'Optional', 'studio.promptDefault': 'Create a natural, complete, everyday full-body outfit. Preserve the selected garment’s fabric, color, and silhouette.', 'studio.selectedCount': '{count} / 4 materials selected', 'studio.generating': 'Generating…', 'studio.generate': 'Generate outfit', 'studio.workflow': 'Choose references', 'studio.workflowHint': 'Select a library thumbnail', 'studio.model': 'Generate with image model', 'studio.saveWork': 'Save to works', 'studio.editExport': 'Edit or export later', 'studio.note': 'Library previews and generation references are loaded from FitMix local materials.', 'studio.loadingCatalog': 'Loading local materials…', 'studio.catalogError': 'Local materials are unavailable. Add an image from your device.', 'studio.catalogTitle': 'FitMix local library · {count} items', 'studio.catalogSearch': 'Search by name, ID, or category', 'studio.all': 'All', 'studio.loadMore': 'Load more ({shown}/{total})', 'studio.unreadable': 'Could not read local {role} material', 'studio.generatingNotice': 'Generating your outfit…', 'studio.generated': 'Outfit generated and saved to Works',
    'group.中长发': 'Medium hair', 'group.长发': 'Long hair', 'group.人物': 'People', 'group.短发': 'Short hair', 'group.人脸': 'Face', 'group.秋日穿搭': 'Autumn outfits', 'group.派对礼服': 'Party dresses', 'group.春日穿搭': 'Spring outfits', 'group.夏日穿搭': 'Summer outfits', 'group.冬日穿搭': 'Winter outfits', 'group.斜侧': 'Three-quarter', 'group.正面': 'Front', 'group.俯视': 'High angle', 'group.仰视': 'Low angle', 'group.侧面': 'Side',
    'catalog.dialogTitle': 'Choose {role}', 'catalog.close': 'Close', 'catalog.error': 'Local library unavailable. Add an image from your device.', 'catalog.loading': 'Loading the local library…', 'catalog.searchLabel': 'Search library',
    'source.title': 'Default material sources', 'source.intro': 'FitMix lists the sources of its default libraries. Use each item under its source terms.', 'source.poseDescription': 'Pose reference library', 'source.costumeDescription': 'Clothing reference library', 'source.faceDescription': 'Face reference library', 'source.poseTerms': 'Free for commercial use; redistribution and bulk or automated downloads are prohibited.', 'source.faceTerms': 'CC0. Do not impersonate real people or use for inappropriate content.', 'source.open': 'Open source library', 'source.foot': 'Follow the current terms published by each source library.',
    'works.title': 'Works', 'works.counter': 'SAVED WORKS', 'works.empty': 'No works yet', 'works.hint': 'Choose materials in the Outfit Studio and generate your first look.', 'works.openDetails': 'Open work details', 'works.detailEyebrow': 'WORK DETAILS', 'works.detailTitle': 'Work details', 'works.closeDetails': 'Close work details', 'works.output': 'Generated output', 'works.outputFile': 'File name', 'works.imageFormat': 'Image format', 'works.imageSize': 'File size', 'works.dimensions': 'Dimensions', 'works.outputCount': 'Generated images', 'works.generationInfo': 'Generation info', 'works.provider': 'Provider', 'works.model': 'Image model', 'works.createdAt': 'Created', 'works.referenceCount': 'References', 'works.usedReferences': 'Generated from {count} reference images', 'works.prompt': 'Prompt', 'works.references': 'Input images', 'works.noReferences': 'No saved input image details are available for this work.',
    'wardrobe.title': 'My wardrobe', 'wardrobe.add': 'Add clothing', 'wardrobe.loading': 'Loading wardrobe…', 'wardrobe.empty': 'Your wardrobe is empty', 'wardrobe.hint': 'Photograph clothes you already own to build your personal library.', 'wardrobe.uploadFirst': 'Upload the first item', 'wardrobe.status': 'Status', 'wardrobe.size': '{size} KB',
    'api.sessionExpired': 'Your session expired. Please sign in again.', 'api.requestFailed': 'Request failed ({status})', 'api.imageUnavailable': 'Could not load the result image.',
  },
  ja: {
    'analysis.imageReady': '画像の準備完了',
    'analysis.loadingPreview': 'プレビューを読み込み中…',
    'analysis.retryPreview': '読み込みに失敗しました。再試行',
    'analysis.openPreview': '{label}を拡大',
    'analysis.download': 'ダウンロード',
    'analysis.history': '解析履歴',
    'analysis.historyLoading': '解析履歴を読み込み中…',
    'analysis.historyEmpty': '解析履歴はまだありません',
    'studio.history': '生成履歴',
    'studio.historyEmpty': 'コーデの生成履歴はまだありません',
    'studio.historyTimeout': '画像サービスがタイムアウト',
    'studio.historyUnconfirmed': '結果未確認',
    'history.loading': 'タスク履歴を読み込み中…',
    'analysis.saveToLibrary': 'ライブラリに保存',
    'analysis.savingToLibrary': '保存中…',
    'analysis.savedToLibrary': '保存済み',
    'analysis.personalLibrary': 'マイライブラリ',
    'analysis.libraryEmpty': '保存された素材はまだありません',
    'analysis.providerTimeout': '画像サービスがタイムアウトしました。再解析できます。',
    'analysis.styleMismatch': '結果がライブラリの画像形式に合いませんでした。再解析できます。',
    'analysis.previous': '前へ',
    'analysis.next': '次へ',
    'language.label': '言語', 'brand.darkroom': '暗室', 'status.model': 'モデル状態', 'status.connected': '接続済み', 'action.logout': 'ログアウト',
    'auth.eyebrow': 'PERSONAL IMAGE STUDIO · 01', 'auth.title': '服を、|あなたの画面へ。', 'auth.intro': 'メール認証コードでログインして、ワードローブを整理し、写真を解析しましょう。', 'auth.email': 'メールアドレス', 'auth.code': '認証コード', 'auth.processing': '処理中…', 'auth.enter': 'FitMix に入る', 'auth.send': '認証コードを送信', 'auth.resend': '認証コードを再送信', 'auth.resendIn': '{seconds}秒後に再送信', 'auth.sent': '認証コードを送信しました。メールを確認してください。', 'auth.footnote': '続行すると FitMix のプライバシー通知に同意したことになります。画像はあなたの制作スペースでのみ使用されます。',
    'nav.analysis': '画像解析', 'nav.studio': 'コーデ作成', 'nav.wardrobe': 'ワードローブ', 'nav.works': '作品', 'nav.main': 'メインナビゲーション', 'nav.original': '元画像', 'nav.breakdown': '分解ビュー',
    'analysis.title': '一枚の写真、|三つの素材。', 'analysis.description': '人物写真から服、背景、ポーズを分けて保存し、スタジオで再び組み合わせます。', 'analysis.saveWardrobe': 'ワードローブに保存', 'analysis.processing': '処理中…', 'analysis.restart': '再解析', 'analysis.start': '解析を開始', 'analysis.cancelled': 'タスクをキャンセルしました', 'analysis.uploadTitle': '画像のアップロード待ち', 'analysis.panelEyebrow': '画像解析', 'analysis.taskInProgress': 'タスク処理中', 'analysis.choosePerson': '人物写真を選択', 'analysis.cancel': 'タスクをキャンセル', 'analysis.changeImage': '別の画像を選択', 'analysis.resultHint': '完了した結果はワードローブに追加されます。', 'analysis.keepGarment': '素材感とシルエットを保持', 'analysis.fillScene': '背景を自然に補完', 'analysis.keepPose': '向きとカメラアングルを維持', 'analysis.source': '元画像', 'analysis.queue': '待機中', 'analysis.running': '解析中', 'analysis.failed': '失敗', 'analysis.done': '完了', 'analysis.partial': '一部完了', 'analysis.waiting': '画像待ち', 'analysis.fileTypes': 'JPG、PNG、WebP 画像を選択してください', 'analysis.loaded': '画像を読み込みました。解析できます。', 'analysis.submitted': '解析を開始しました。モデルの応答を待っています…', 'analysis.loadGarment': '先に服の画像を読み込んでください', 'analysis.saving': 'ワードローブに保存中…', 'analysis.saved': 'ワードローブに保存しました', 'analysis.savingItem': 'アイテムを保存中…', 'analysis.savedItem': 'アイテムを保存しました',
    'role.face': '顔', 'role.garment': '服', 'role.pose': 'ポーズ', 'role.background': '背景', 'hint.face': '人物の同一性と顔の特徴を維持', 'hint.garment': '主役となる服を選択', 'hint.pose': '動き、向き、構図を維持', 'hint.background': '背景をアップロードまたは生成',
    'studio.title': 'コーデを組み合わせる', 'studio.lead': '四つの素材スロットから、手持ちの服を新しい一枚に組み合わせます。', 'studio.browse': '素材ライブラリを見る', 'studio.addLocal': '端末から追加', 'studio.local': 'ローカル素材', 'studio.choose': '素材を選択', 'studio.change': '素材を変更', 'studio.selected': '選択済み', 'studio.selectedTitle': '素材を選択済み', 'studio.prompt': '生成指示', 'studio.optional': '任意', 'studio.promptDefault': '自然で完成度の高い、日常向けの全身コーデを生成してください。選択した服の素材、色、シルエットを維持してください。', 'studio.selectedCount': '{count} / 4 素材を選択', 'studio.generating': '生成中…', 'studio.generate': 'コーデを生成', 'studio.workflow': '参考素材を選択', 'studio.workflowHint': 'ライブラリのサムネイルから選択', 'studio.model': '画像モデルで生成', 'studio.saveWork': '作品に保存', 'studio.editExport': '後から編集・書き出し可能', 'studio.note': 'ライブラリ画像と生成用素材は FitMix のローカル素材から読み込みます。', 'studio.loadingCatalog': 'ローカル素材を読み込み中…', 'studio.catalogError': 'ローカル素材を利用できません。端末から画像を追加してください。', 'studio.catalogTitle': 'FitMix ローカルライブラリ · {count} 件', 'studio.catalogSearch': '名前、ID、カテゴリで検索', 'studio.all': 'すべて', 'studio.loadMore': 'さらに表示（{shown}/{total}）', 'studio.unreadable': 'ローカル素材を読み込めません：{role}', 'studio.generatingNotice': 'コーデを生成しています…', 'studio.generated': 'コーデを生成し、作品に保存しました',
    'group.中长发': 'ミディアムヘア', 'group.长发': 'ロングヘア', 'group.人物': '人物', 'group.短发': 'ショートヘア', 'group.人脸': '顔', 'group.秋日穿搭': '秋のコーデ', 'group.派对礼服': 'パーティードレス', 'group.春日穿搭': '春のコーデ', 'group.夏日穿搭': '夏のコーデ', 'group.冬日穿搭': '冬のコーデ', 'group.斜侧': '斜め', 'group.正面': '正面', 'group.俯视': '俯瞰', 'group.仰视': '見上げ', 'group.侧面': '横向き',
    'catalog.dialogTitle': '{role}を選択', 'catalog.close': '閉じる', 'catalog.error': 'ローカルライブラリを利用できません。画像を追加してください。', 'catalog.loading': 'ローカルライブラリを読み込み中…', 'catalog.searchLabel': 'ライブラリを検索',
    'source.title': '既定の素材ソース', 'source.intro': 'FitMix は既定ライブラリの提供元を表示します。素材は各提供元の利用条件に従ってください。', 'source.poseDescription': 'ポーズ参考ライブラリ', 'source.costumeDescription': '服装参考ライブラリ', 'source.faceDescription': '顔参考ライブラリ', 'source.poseTerms': '商用利用無料。再配布、一括ダウンロード、自動ダウンロードは禁止です。', 'source.faceTerms': 'CC0。実在人物へのなりすましや不適切な用途は禁止です。', 'source.open': '提供元ライブラリを開く', 'source.foot': '各ライブラリに掲載されている最新の利用条件に従ってください。',
    'works.title': '作品', 'works.counter': '保存した作品', 'works.empty': '作品はまだありません', 'works.hint': 'コーデ作成で素材を選び、最初の作品を生成しましょう。', 'works.openDetails': '作品の詳細を開く', 'works.detailEyebrow': '作品情報', 'works.detailTitle': '作品の詳細', 'works.closeDetails': '作品の詳細を閉じる', 'works.output': '生成画像', 'works.outputFile': 'ファイル名', 'works.imageFormat': '画像形式', 'works.imageSize': 'ファイルサイズ', 'works.dimensions': '画像サイズ', 'works.outputCount': '生成画像数', 'works.generationInfo': '生成情報', 'works.provider': 'プロバイダー', 'works.model': '画像モデル', 'works.createdAt': '生成日時', 'works.referenceCount': '参照素材', 'works.usedReferences': '{count} 枚の参照画像から生成', 'works.prompt': 'Prompt', 'works.references': '入力画像', 'works.noReferences': 'この作品には保存済みの入力画像情報がありません。',
    'wardrobe.title': 'マイワードローブ', 'wardrobe.add': '服を追加', 'wardrobe.loading': 'ワードローブを読み込み中…', 'wardrobe.empty': 'ワードローブは空です', 'wardrobe.hint': '手持ちの服を撮影して、自分だけのライブラリを作りましょう。', 'wardrobe.uploadFirst': '最初の一着をアップロード', 'wardrobe.status': '状態', 'wardrobe.size': '{size} KB',
    'api.sessionExpired': 'セッションの有効期限が切れました。再度ログインしてください。', 'api.requestFailed': 'リクエストに失敗しました（{status}）', 'api.imageUnavailable': '結果画像を読み込めませんでした。',
  },
}

const storageKey = 'fitmix.locale'

function detectLocale() {
  const saved = localStorage.getItem(storageKey)
  if (locales.some((locale) => locale.code === saved)) return saved
  const preferences = navigator.languages?.length ? navigator.languages : [navigator.language]
  for (const language of preferences) {
    const value = language.toLowerCase()
    if (value.startsWith('zh-hant') || ['zh-tw', 'zh-hk', 'zh-mo'].includes(value)) return 'zh-TW'
    if (value.startsWith('ja')) return 'ja'
    if (value.startsWith('en')) return 'en'
    if (value.startsWith('zh')) return 'zh-CN'
  }
  return 'zh-CN'
}

export function translate(key, locale = detectLocale(), params = {}) {
  const template = messages[locale]?.[key] ?? messages['zh-CN'][key] ?? key
  return template.replace(/\{(\w+)\}/g, (_, name) => params[name] ?? '')
}

export function useLocale() {
  const [locale, setCurrentLocale] = useState(detectLocale)

  useEffect(() => { document.documentElement.lang = locale }, [locale])

  useEffect(() => {
    const sync = (event) => setCurrentLocale(event.detail || detectLocale())
    window.addEventListener('fitmix:locale-change', sync)
    return () => window.removeEventListener('fitmix:locale-change', sync)
  }, [])

  function setLocale(nextLocale) {
    if (!locales.some((item) => item.code === nextLocale)) return
    localStorage.setItem(storageKey, nextLocale)
    document.documentElement.lang = nextLocale
    window.dispatchEvent(new CustomEvent('fitmix:locale-change', { detail: nextLocale }))
  }

  function t(key, params = {}) {
    return translate(key, locale, params)
  }

  return { locale, setLocale, t }
}

export function LanguageSelect({ className = '' }) {
  const { locale, setLocale, t } = useLocale()
  return <select className={`language-select ${className}`} value={locale} onChange={(event) => setLocale(event.target.value)} aria-label={t('language.label')}>
    {locales.map((item) => <option key={item.code} value={item.code}>{item.label}</option>)}
  </select>
}
