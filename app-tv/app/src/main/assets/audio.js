// Gira nei riquadri di Twitch e YouTube, prima della loro pagina.
// Il lettore di Twitch riparte muto se non riceve un clic vero: qui l'audio si riaccende sul video stesso,
// e si dice alla pagina se si sente davvero.
(() => {
  if (window.top === window) return;
  try {
    if (/twitch\.tv$/.test(location.hostname)) {
      localStorage.setItem('video-muted', '{"default":false}');
      localStorage.setItem('volume', '1');
    }
  } catch (e) {}
  const va = () => {
    const v = [...document.querySelectorAll('video')].find(x => !x.paused);
    if (!v) return;
    if (v.muted) v.muted = false;
    if (v.volume < 1) v.volume = 1;
    parent.postMessage({ vodtv: 'audio', muto: v.muted || !v.volume }, 'https://gorod91.github.io');
  };
  document.addEventListener('playing', va, true);
  setInterval(va, 1000);
})();
