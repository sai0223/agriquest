const scenarios = {
  rejected: ['Why did the last step stop before completion?', 'The simulator recorded a blocked step. The current step requires the borewell and it is off.', 'Enable the borewell, then retry the indicated step once. Monitor the result before using more water.'],
  stalled: ['What does the water symbol on this wait step tell you?', 'This simulated growth step needs water. Compare the borewell switch with the step requirement.', 'Turn on the borewell, then watch growth progress. Recheck the water requirement when the step changes.'],
  blocked: ['Which prerequisite is missing from the current action?', 'The selected step requires water, and the borewell is off.', 'Switch on the borewell before performing the step. In a real field, check soil and crop needs before irrigating.'],
  dry: ['Which soil indicator could explain the health change?', 'Moisture below 15 can reduce health in this simulation.', 'Check the crop workflow and irrigation type before adding water. A simulation threshold is not a field irrigation schedule.'],
  busy: ['What is the farmer doing right now?', 'The simulator allows one farmer action at a time.', 'Wait until the farmer finishes, then inspect the next available action.'],
  waiting: ['Does this growth stage require a click?', 'WAIT stages progress with simulation time when their prerequisites are met.', 'Watch the progress bar. Repeating the previous action will not move the crop to harvest.'],
  harvest: ['Which workflow indicator tells you that you can harvest?', 'The selected crop has reached its harvest step.', 'Open Actions and inspect Harvest. You choose when to perform it.'],
  preparing: ['Has this assigned plot actually been sown yet?', 'Assigning a crop starts its workflow. Preparation can come before sowing.', 'Open Actions and complete the indicated preparation step. Follow the crop-specific sequence to sow or transplant.'],
};

export function farmLesson(farm) {
  if (!farm?.cropId || !Array.isArray(farm.availableActions)) return null;
  let code;
  if (farm.recentActions?.at(-1)==='BLOCKED_STEP' && farm.stepNeedsBorewell && farm.borewellActive===false) code='rejected';
  else if (farm.stepNeedsBorewell && farm.borewellActive === false) code = farm.step === 'WAIT' ? 'stalled' : 'blocked';
  else if (farm.soilMoisture < 15) code = 'dry';
  else if (farm.farmerBusy) code = 'busy';
  else if (farm.step === 'WAIT') code = 'waiting';
  else if (farm.step === 'HARVEST' && farm.availableActions.includes('perform_current_step')) code = 'harvest';
  else if (farm.sown === false && farm.step) code = 'preparing';
  if (!code) return null;
  return {key:[farm.selectedPlotId,farm.cropId,farm.step,code].join('/'),code,plot:farm.selectedPlotId,hints:scenarios[code]};
}
