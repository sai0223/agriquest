import { guideText } from './guideLanguage';
import { driver } from 'driver.js';
import { guideAppearance } from './guideTheme';

// Keep the accepted destination while React Router replaces the page beneath the guide.
export function startDestinationGuide(goal, role, read, navigate, finish, lang = 'en') {
  const progress = goal === 'dashboard' && role === 'STUDENT';
  if (!progress && goal !== 'harvesting') throw Error('This guide is unavailable.');
  const destination = progress ? '/dashboard' : '/farm';
  const origin = read().route;
  let arrived = false, active, activeText, timer, ended = false, missingSince;
  const guide = driver({...guideAppearance, animate:false, allowClose:true, onDestroyed:()=>end()});
  function end(message) {
    if (ended) return;
    ended = true;
    clearInterval(timer);
    guide.destroy();
    finish(message);
  }
  function show(id,title,description,{interactive=false,go=false}={}) {
    const element = document.querySelector('[data-guide="'+id+'"]');
    if (!element || !element.getClientRects().length || getComputedStyle(element).visibility === 'hidden') return false;
    missingSince = undefined;
    description = guideText(lang,description,read().farm?.selectedPlotId);
    if (active === element && activeText === description) return true;
    active = element;
    activeText = description;
    guide.highlight({element,disableActiveInteraction:!interactive,popover:{
      title:guideText(lang,title),description,showButtons:['next','close'],
      nextBtnText:guideText(lang,go ? (progress ? 'Open dashboard' : 'Open farm') : interactive ? 'End guide' : 'Done'),
      onNextClick:()=>go ? navigate(destination) : end(),
    }});
    return true;
  }
  function waiting() {
    missingSince ??= Date.now();
    if (Date.now()-missingSince>15000) end('The requested control did not finish loading. Open the page and try the guide again.');
  }
  function update() {
    const {route,farm,activity}=read();
    if (route !== destination) {
      if (arrived || route !== origin) {end();return;}
      if (progress && !document.querySelector('[data-guide="nav-dashboard"]')) {
        if (!show('nav-profile','Open your profile','Open the profile menu to find Dashboard.',{interactive:true,go:true})) waiting();
      } else {
        const shown=show(progress?'nav-dashboard':'nav-farm',progress?'Open Dashboard':'Open Farm Sim',
          progress?'Select Dashboard to see your learning progress.':'Select Farm Sim to find harvesting in the crop workflow.',
          {interactive:true,go:true});
        if (!shown && !show('nav-profile','Open your profile','Use Farm Simulation in the profile menu or choose Open farm.',{interactive:true,go:true})) waiting();
      }
      return;
    }
    arrived=true;
    if (progress) {
      if (!show('progress','Your learning progress','This card shows your current level, total XP and progress toward the next level.')) waiting();
      return;
    }
    if (farm?.workspaceStatus === 'load-error') {end('The farm workspace could not load. Retry loading it, then ask again.');return;}
    if (!farm?.availableActions) {waiting();return;}
    if (activity?.panel !== 'actions') {
      if (!show('actions','Open farm actions','Select Actions to see the harvesting step for your crop.',{interactive:true})) waiting();
    } else if (!farm.cropId) {
      const canInspect = farm.plantedPlots > 0;
      if (!show('field','Select a planted plot',canInspect?'Select a plot that already has a crop to see its harvest workflow.':'All plots are empty. The harvest option appears in a planted crop\'s workflow.',{interactive:canInspect})) waiting();
    } else if (farm.step==='HARVEST' && farm.availableActions.includes('perform_current_step')) {
      if (!show('HARVEST','Harvest is ready','This is the harvest button for plot {plot}. Close the guide when you are ready to use it.')) waiting();
    } else if (!show('workflow-harvest','Harvesting step','This is the harvest stage for plot {plot}. The action button becomes available when the simulation allows this step.')) waiting();
  }
  update();
  if (!ended) timer=setInterval(update,120);
  return end;
}
