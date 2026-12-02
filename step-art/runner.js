// Очередь генерации картинок шагов в ChatGPT. Запускается во вкладке chatgpt.com.
// Задания лежат в localStorage 'wmJobs' (массив {id, prompt}), прогресс — 'wmDone' (массив id).
// Для каждого: новый чат каждые 8 заданий, прикрепить картинку блюда (raw GitHub), вставить текст, отправить,
// дождаться картинки, скачать как steps_<id>.png.
(function () {
  if (window.__wmRun) return 'already running';
  window.__wmRun = true;
  const RAW = 'https://raw.githubusercontent.com/ivanspetrou-cloud/weekmenu/main/weekmenu-android-native/app/src/main/assets/dishes/';
  // таймеры из воркера: в фоновой вкладке обычные setTimeout Chrome тормозит до раза в минуту
  const W = new Worker(URL.createObjectURL(new Blob(['onmessage=e=>setTimeout(()=>postMessage(e.data.id),e.data.ms)'], { type: 'text/javascript' })));
  const waits = {}; let wid = 0;
  W.onmessage = e => { const f = waits[e.data]; delete waits[e.data]; f && f(); };
  const sleep = ms => new Promise(r => { const id = ++wid; waits[id] = r; W.postMessage({ id, ms }); });
  const log = m => { const l = JSON.parse(localStorage.wmLog || '[]'); l.push(new Date().toISOString().slice(11, 19) + ' ' + m); localStorage.wmLog = JSON.stringify(l.slice(-200)); };
  const bigImgs = () => [...document.querySelectorAll('main img')].filter(i => i.naturalWidth >= 1000 && !i.closest('[data-message-author-role="user"]'));

  // поле ввода: видимый редактор ProseMirror (на странице есть ещё скрытый)
  const visBtn = labels => [...document.querySelectorAll('button')].find(b => b.offsetParent !== null && labels.includes(b.getAttribute('aria-label')));
  const busy = () => !!(visBtn(['Stoppen', 'Stop streaming', 'Stop', 'Остановить']) || document.querySelector('[data-testid="stop-button"]'));
  const editor = () => [...document.querySelectorAll('.ProseMirror[contenteditable="true"]')].find(e => e.offsetParent !== null);
  async function newChat() {
    if (location.pathname === '/') return;
    const b = document.querySelector('[data-testid="create-new-chat-button"]') || [...document.querySelectorAll('a')].find(a => a.getAttribute('href') === '/');
    if (b) b.click();
    await sleep(3000);
  }
  async function attach(id) {
    // fetch к GitHub запрещён политикой страницы, а картинка через <img> с CORS — можно; перегоняем в PNG через canvas
    const blob = await new Promise((res, rej) => {
      const i = new Image(); i.crossOrigin = 'anonymous';
      i.onload = () => { const c = document.createElement('canvas'); c.width = i.naturalWidth; c.height = i.naturalHeight; c.getContext('2d').drawImage(i, 0, 0); c.toBlob(res, 'image/jpeg', 0.92); };
      i.onerror = () => rej(new Error('img ' + id)); i.src = RAW + id + '.webp';
    });
    const file = new File([blob], id + '.jpg', { type: 'image/jpeg' });
    const form = editor().closest('form') || document;
    const input = [...form.querySelectorAll('input[type=file]')].find(i => (i.accept || '') === 'image/*') || form.querySelector('input[type=file]');
    const dt = new DataTransfer(); dt.items.add(file); input.files = dt.files;
    input.dispatchEvent(new Event('change', { bubbles: true }));
  }
  async function type(text) {
    const ed = editor();
    ed.focus();
    document.execCommand('selectAll', false, null);
    document.execCommand('insertText', false, text);
  }
  async function send() {
    for (let t = 0; t < 120; t++) {
      const b = visBtn(['Senden', 'Send prompt', 'Send', 'Отправить']) || [...document.querySelectorAll('[data-testid="send-button"]')].find(x => x.offsetParent !== null);
      if (b && !b.disabled) { b.click(); return true; }
      await sleep(1000);
    }
    return false;
  }
  async function waitImage(before) {
    let started = false;
    for (let t = 0; t < 240; t++) {      // до 4 минут: обычная картинка ~30 с, зависший чат дольше ждать незачем
      await sleep(1000);
      if (busy()) started = true;
      // ChatGPT так и не начал отвечать за 2 минуты — повторим в новом чате
      if (!started && t > 120 && bigImgs().length <= before) return null;
      const txt = document.querySelector('main')?.innerText || '';
      if (/limit|Limit|Grenze|später erneut|try again later/i.test(txt.slice(-600)) && !busy()) return 'limit';
      const imgs = bigImgs();
      if (imgs.length > before && !busy()) {
        const img = imgs[imgs.length - 1];
        if (img.complete && img.naturalWidth >= 1000) return img;
      }
    }
    return null;
  }
  async function download(img, id) {
    const b = await (await fetch(img.src)).blob();
    const a = document.createElement('a'); a.href = URL.createObjectURL(b); a.download = 'steps_' + id + '.png';
    document.body.appendChild(a); a.click(); a.remove();
  }

  (async function loop() {
    let inChat = 99;
    while (!localStorage.wmStop) {
      const jobs = JSON.parse(localStorage.wmJobs || '[]');   // каждый раз заново: задания можно обновить на ходу
      const done = new Set(JSON.parse(localStorage.wmDone || '[]'));
      const job = jobs.find(j => !done.has(j.id));
      if (!job) { log('all done'); break; }
      try {
        // уже на пустом новом чате — повторно не нажимаем (нажатие на «/» на пустой странице может её перезагрузить)
        if (inChat >= +(localStorage.wmPerChat || 8) && location.pathname !== '/') { await newChat(); }
        if (inChat >= +(localStorage.wmPerChat || 8)) inChat = 0;
        await attach(job.id);
        await sleep(1500);
        await type(job.prompt);
        await sleep(800);
        const before = bigImgs().length;
        if (!(await send())) { log('send failed ' + job.id); await newChat(); inChat = 0; continue; }
        inChat++;
        log('sent ' + job.id);
        const r = await waitImage(before);
        if (r === 'limit') { log('limit, waiting 20 min'); await sleep(20 * 60 * 1000); await newChat(); inChat = 0; continue; }
        if (!r) {
          const fails = JSON.parse(localStorage.wmFails || '{}'); fails[job.id] = (fails[job.id] || 0) + 1; localStorage.wmFails = JSON.stringify(fails);
          log('timeout ' + job.id + ' #' + fails[job.id]);
          if (fails[job.id] >= 3) { done.add(job.id); localStorage.wmDone = JSON.stringify([...done]); log('skip ' + job.id); }
          await newChat(); inChat = 0; continue;
        }
        await download(r, job.id);
        done.add(job.id); localStorage.wmDone = JSON.stringify([...done]);
        log('ok ' + job.id);
        await sleep(4000);
      } catch (e) { log('error ' + job.id + ' ' + e); await sleep(10000); await newChat(); inChat = 0; }
    }
    window.__wmRun = false;
  })();
  return 'started';
})();
