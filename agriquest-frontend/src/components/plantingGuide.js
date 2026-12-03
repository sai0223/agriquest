import { guideText } from './guideLanguage';
import { driver } from 'driver.js';

import { guideAppearance } from './guideTheme';

const stageTitles = {
  crops: 'Open the crop selector',
  'crop-choices': 'Choose your crop',
  field: 'Plant on an empty plot',
  actions: 'Open the Actions panel',
  workflow: 'Follow your crop workflow',
};

// Read the same committed snapshot used by chat, only while the learner has a guide open.
export function startPlantingGuide(read, finish, lang = 'en') {
  let stage, initialCount, timer, stopped = false;
  const guide = driver({
    ...guideAppearance,
    animate:false, disableActiveInteraction:false, allowClose:true,
    onDestroyed: stop,
  });
  function stop() {
    if (stopped) return;
    stopped = true;
    clearInterval(timer);
    window.dispatchEvent(new Event('agriquest:clear-guide'));
    guide.destroy();
    finish();
  }
  function show(id, description, terminal = false) {
    if (id === stage) return;
    const element = document.querySelector('[data-guide="'+id+'"]');
    if (!element?.getClientRects().length) return;
    if (id === 'field') window.dispatchEvent(new Event('agriquest:mark-empty'));
    else window.dispatchEvent(new Event('agriquest:clear-guide'));
    stage = id;
    guide.highlight({element, popover:{title:guideText(lang,id === 'field' && terminal ? 'Your farm is full' : stageTitles[id]),description:guideText(lang,description),
      showButtons:['next','close'],nextBtnText:guideText(lang,terminal ? 'Done' : 'End guide'),onNextClick:stop}});
  }
  function update() {
    const {route,farm,activity} = read();
    if (route !== '/farm' || !farm?.availableActions) { stop(); return; }
    initialCount ??= farm.plantedPlots;
    if (farm.plantedPlots > initialCount) {
      if (activity?.panel !== 'actions') show('actions','Your crop is on the plot. Click Actions to see its first farming step.');
      else show('workflow','This is the crop workflow. Follow the steps for this crop, including sowing or transplanting when it becomes available.',true);
    } else if (farm.plantedPlots >= farm.totalPlots) {
      show('field','Every plot already has a crop. You need an empty plot before you can plant another one.',true);
    } else if (farm.availableActions.includes('click_empty_plot_to_plant')) {
      show('field','Click an empty plot to plant your chosen crop. The gold ring marks one available plot.');
    } else if (activity?.panel !== 'crops') {
      show('crops','Click Crops to open the crop choices.');
    } else {
      show('crop-choices','Click the crop you want to grow. The guide will then highlight the field.');
    }
  }
  update();
  if (!stopped) timer = setInterval(update,180);
  return stop;
}
