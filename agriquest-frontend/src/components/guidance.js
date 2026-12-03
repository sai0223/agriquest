import { guideText } from './guideLanguage';
import { startPlantingGuide } from './plantingGuide';
import { driver } from 'driver.js';
import { guideAppearance } from './guideTheme';

const descriptions = new Map([
  ['actions', 'Open Actions to see the selected crop workflow. Harvest and irrigation become available at their respective steps.'],
  ['crops', 'Open Crops and choose a crop after this tour.'],
  ['field', 'After choosing a crop, select an empty plot in the field.'],
  ['HARVEST', 'Use this button yourself to perform the current harvest step.'],
  ['IRRIGATE', 'Use this button yourself to perform the current irrigation step.'],
  ['progress', 'Your current level, total XP and progress appear here.'],
]);

export function startGuidance(action, context, role, navigate, finish, read) {
  const { type, target, language } = action;
  const { route, farm } = context;
  const unavailable = () => { throw new Error('This guide is unavailable in the current view. Ask again after selecting a plot or opening the page.'); };
  if (type === 'NAVIGATE_TO_PAGE') {
    if (target === 'dashboard' && role === 'STUDENT') navigate('/dashboard');
    else if (target === 'farm') navigate('/farm');
    else unavailable();
    return;
  }
  if (type === 'RECOMMEND_LESSON') {
    if (role !== 'STUDENT' || !/^[1-9]\d{0,14}$/.test(target)) unavailable();
    navigate('/learn/' + target);
    return;
  }
  let steps;
  let plot = false;
  if (type === 'HIGHLIGHT_ELEMENT' && target === 'progress' && role === 'STUDENT' && route === '/dashboard') steps = ['progress'];
  else {
    if (route !== '/farm' || !Array.isArray(farm?.availableActions)) unavailable();
    if (type === 'START_GUIDED_TOUR' && target === 'planting') return startPlantingGuide(read,finish,language);
    else if (type === 'HIGHLIGHT_ELEMENT' && target === 'actions') steps = ['actions'];
    else if (type === 'HIGHLIGHT_ELEMENT' && ['HARVEST','IRRIGATE'].includes(target) && farm.step === target &&
      context.activity?.panel === 'actions' && farm.availableActions.includes('perform_current_step')) steps = [target];
    else if (['HIGHLIGHT_PLOT','FOCUS_PLOT'].includes(type) && /^[A-D][1-4]$/.test(target) && farm.selectedPlotId === target) {
      steps = ['field'];
      plot = true;
    } else unavailable();
  }
  const entries = steps.map(id => {
    const element = document.querySelector('[data-guide="' + id + '"]');
    if (!element?.getClientRects().length || element.disabled || getComputedStyle(element).visibility === 'hidden') unavailable();
    return {element, popover:{title: guideText(language,plot ? 'Selected plot {plot}' : 'AgriQuest guide',target),
      description: guideText(language,plot ? 'The gold ring marks plot {plot}.' : descriptions.get(id),target)}};
  });
  if (plot && window.dispatchEvent(new CustomEvent('agriquest:plot-guide', {cancelable:true, detail:{type,target}}))) unavailable();
  const tour = driver({...guideAppearance, doneBtnText:guideText(language,'Done'), steps: entries, disableActiveInteraction:true, allowKeyboardControl:true, allowClose:true,
    animate: !window.matchMedia('(prefers-reduced-motion: reduce)').matches, showProgress:steps.length > 1,
    onDestroyed: () => { observer.disconnect(); window.dispatchEvent(new Event('agriquest:clear-guide')); finish(); }});
  const observer = new MutationObserver(() => {
    const element = tour.getActiveElement();
    if (element && (!element.isConnected || element.disabled)) tour.destroy();
  });
  tour.drive();
  observer.observe(document.body,{subtree:true,childList:true,attributes:true,attributeFilter:['disabled']});
  return () => tour.destroy();
}
