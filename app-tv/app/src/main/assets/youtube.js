// Gira nel riquadro di YouTube, prima della sua pagina. SENZA_CHIP lo scrive MainActivity: i formati video che
// questa TV non legge con un chip apposta (av01, vp9). Se si rifiutano, YouTube ne manda uno leggero e il video non va a scatti.
// La qualita' si sceglie dal lettore interno: il comando pubblico (setPlaybackQuality) dal 2019 non fa piu' nulla.
// Quando e cosa scegliere lo decide la pagina del sito, cosi' si puo' cambiare senza reinstallare l'app.
(() => {
  if (window.top === window) return;
  const CASA = 'https://gorod91.github.io';
  let no = SENZA_CHIP;
  try {
    const x = JSON.parse(localStorage.getItem('vodtv-no'));
    if (Array.isArray(x)) no = x;
  } catch (e) {}
  const vietato = t => no.some(c => (c === 'vp9' ? /vp0?9/i : new RegExp(c, 'i')).test(String(t)));

  if (window.MediaSource) {
    const vero = MediaSource.isTypeSupported.bind(MediaSource);
    MediaSource.isTypeSupported = t => !vietato(t) && vero(t);
  }
  const puo = HTMLMediaElement.prototype.canPlayType;
  HTMLMediaElement.prototype.canPlayType = function (t) { return vietato(t) ? '' : puo.call(this, t); };
  const mc = navigator.mediaCapabilities;
  if (mc && mc.decodingInfo) {
    const info = mc.decodingInfo.bind(mc);
    mc.decodingInfo = c => c && c.video && vietato(c.video.contentType)
      ? Promise.resolve({ supported: false, smooth: false, powerEfficient: false, configuration: c }) : info(c);
  }

  const lettore = () => document.getElementById('movie_player') || document.querySelector('.html5-video-player');
  addEventListener('message', e => {
    if (e.origin !== CASA || !e.data) return;
    try {
      if (e.data.vodtv === 'scegli' && /^[a-z0-9]+$/.test(e.data.q)) lettore().setPlaybackQualityRange(e.data.q, e.data.q);
      // null = torna alla scelta fatta guardando i chip della TV. Vale dal video dopo.
      if (e.data.vodtv === 'formati') {
        if (Array.isArray(e.data.no)) localStorage.setItem('vodtv-no', JSON.stringify(e.data.no));
        else localStorage.removeItem('vodtv-no');
      }
    } catch (x) {}
  });
  setInterval(() => {
    try {
      const p = lettore(), v = document.querySelector('video');
      if (!p || !v || v.paused || !p.getAvailableQualityData) return;
      const f = v.getVideoPlaybackQuality();
      parent.postMessage({
        vodtv: 'qualita',
        lista: p.getAvailableQualityData().filter(x => x.isPlayable !== false).map(x => ({ q: x.quality, nome: x.qualityLabel })),
        ora: p.getPlaybackQuality(),
        scelta: p.getPreferredQuality ? p.getPreferredQuality() : '',
        codec: p.getStatsForNerds ? String(p.getStatsForNerds().codecs || '') : '',
        persi: f.droppedVideoFrames, tot: f.totalVideoFrames, no
      }, CASA);
    } catch (x) {}
  }, 1000);
})();
