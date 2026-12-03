import 'driver.js/dist/driver.css';
import './guideTheme.css';

const padding = 6;
const radius = 12;
let removeOutline;

function drawOutline(element) {
  removeOutline?.();
  const overlay = document.querySelector('svg.driver-overlay');
  const mask = overlay?.firstElementChild;
  if (!element || !mask) return;
  const border = document.createElementNS('http://www.w3.org/2000/svg', 'rect');
  border.classList.add('agribot-guide-outline');
  border.setAttribute('aria-hidden','true');
  border.setAttribute('rx',radius);
  const sync = () => {
    const box = element.getBoundingClientRect();
    border.setAttribute('x',box.left - padding);
    border.setAttribute('y',box.top - padding);
    border.setAttribute('width',box.width + 2 * padding);
    border.setAttribute('height',box.height + 2 * padding);
  };
  sync();
  overlay.append(border);
  // Driver updates its mask when a target scrolls, moves or resizes.
  const observer = new MutationObserver(sync);
  observer.observe(mask,{attributes:true,attributeFilter:['d']});
  removeOutline = () => {
    observer.disconnect();
    border.remove();
    removeOutline = undefined;
  };
}

export const guideAppearance = {
  popoverClass: 'agribot-guide',
  overlayColor: '#071912',
  overlayOpacity: 0.7,
  stagePadding: padding,
  stageRadius: radius,
  onHighlighted: drawOutline,
  onDeselected: () => removeOutline?.(),
  popoverOffset: 14,
};
