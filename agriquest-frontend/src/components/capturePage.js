import renderPage from 'html2canvas-pro';
import { encodeCapture, imageEdge, requestFarmCapture } from '../farm3d/components/farmCapture.js';

export function canCapturePage(route) {
  return /^(\/|\/(dashboard|farm|learn|mini-games|community|diary|leaderboard)|\/(farmer\/(dashboard|diary)|teacher\/dashboard)|\/(learn|community)\/[1-9]\d{0,15})$/.test(route);
}

export async function capturePage(route) {
  if (!canCapturePage(route) || location.pathname !== route) throw Error('Capture is unavailable on this page.');
  const { innerWidth:width, innerHeight:height, scrollX:x, scrollY:y } = window;
  const farmFrame = route === '/farm' ? await requestFarmCapture() : null;
  const canvas = await renderPage(document.documentElement,{
    width,height,x,y,scrollX:x,scrollY:y,windowWidth:width,windowHeight:height,
    scale:Math.min(devicePixelRatio,imageEdge/Math.max(width,height)),logging:false,
    imageTimeout:3500,useCORS:true,allowTaint:false,
    ignoreElements:el=>el.matches('.chat-widget,iframe,video'),
    onclone:async doc=>{
      // Render the authenticated app's visible interface. Keep capture-only substitutions inside the clone.
      for (const el of doc.querySelectorAll('.profile-dropdown,[data-capture-private],.post-avatar,input,textarea,[contenteditable="true"]')) {
        el.style.setProperty('visibility','hidden','important');
      }
      if (farmFrame) {
        const target=doc.querySelector('.farm3d-canvas-container canvas');
        if (!target) throw Error('Wait for the farm renderer and capture again.');
        const image=doc.createElement('img');
        image.src=farmFrame;
        image.style.cssText='display:block;width:100%;height:100%';
        target.replaceWith(image);
        await image.decode();
      }
    },
  });
  try {
    if (location.pathname !== route) throw Error('The page changed. Capture the current view again.');
    return await encodeCapture(canvas);
  } finally { canvas.width=canvas.height=0; }
}
