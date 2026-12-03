import { getCropById, getFarmingProgress, STEP_TYPES } from '../data/cropData.js';

export function selectedWorkflow(state) {
  const selectedPlot = state.plots[state.selectedPlotId];
  const crop = getCropById(selectedPlot?.cropId);
  const currentStep = crop?.farmingSteps[selectedPlot.farmingStepIndex];
  const farmerBusy = state.farmerState.isMoving || state.farmerState.isPerformingAction;
  const canDoStep = Boolean(currentStep && selectedPlot.needsAction && !farmerBusy);
  return { selectedPlot, crop, currentStep, farmerBusy, canDoStep };
}

export function farmSnapshot(state, workspaceStatus, stats) {
  if (['loading', 'load-error'].includes(workspaceStatus)) return { workspaceStatus };
  const { selectedPlot: plot, crop, currentStep, farmerBusy, canDoStep } = selectedWorkflow(state);
  const farm = { workspaceStatus, growthSpeed: state.growthSpeed, borewellActive: state.borewellActive,
    farmerBusy, expectedYield: stats.expectedYield, harvestReady: stats.harvestReady,
    totalHarvested: stats.totalHarvested, totalPlots: stats.totalPlots, plantedPlots: stats.plantedPlots,
    healthyCrops: stats.healthyCrops, totalProfit: stats.totalProfit,
    qualityLabel: stats.qualityLabel.label, avgMoisture: stats.avgMoisture, avgQuality: stats.avgQuality,
    selectedCropId: state.selectedCropId ?? undefined,
    recentActions: state.recentActions ?? [],
    availableActions: ['select_plot', 'select_crop', 'toggle_borewell', 'adjust_growth_speed'] };
  if (state.plantingMode && state.selectedCropId && stats.plantedPlots < stats.totalPlots)
    farm.availableActions.push('click_empty_plot_to_plant');
  if (!plot) return farm;
  Object.assign(farm, { selectedPlotId: plot.id, growthStage: crop && plot.growthStage === 'EMPTY' ? undefined : plot.growthStage,
    soilMoisture: Math.round(plot.soilMoisture), soilQuality: Math.round(plot.soilQuality) });
  if (!crop) return farm;
  const sowIndex = crop.farmingSteps.findIndex(s => [STEP_TYPES.SOW, STEP_TYPES.TRANSPLANT].includes(s.type));
  Object.assign(farm, { cropId: crop.id, health: Math.round(plot.health),
    step: currentStep?.type, stepNumber: currentStep ? plot.farmingStepIndex + 1 : undefined,
    stepCount: crop.farmingSteps.length, stepProgress: Math.round(plot.stepProgress),
    growthProgress: Math.round(getFarmingProgress(crop, plot.farmingStepIndex, plot.stepProgress)),
    needsAction: plot.needsAction, stepNeedsBorewell: Boolean(currentStep?.needsBorewell),
    irrigationType: crop.irrigationType.id, isWatered: plot.isWatered, isFertilized: plot.isFertilized,
    isPesticided: plot.isPesticided, sown: sowIndex >= 0 ? plot.farmingStepIndex > sowIndex : undefined });
  if (canDoStep && (!currentStep.needsBorewell || state.borewellActive))
    farm.availableActions.push('perform_current_step');
  if (!farmerBusy) farm.availableActions.push('remove_crop');
  return farm;
}

// Record only player decisions and completed actions. This field is outside the workspace payload.
export function recordActivity(before, after, action) {
  if (before === after) return after;
  let event;
  switch (action.type) {
    case 'SELECT_PLOT':
      if (before.selectedPlotId !== action.plotId) event = 'SELECT_PLOT';
      break;
    case 'SELECT_CROP': case 'PLANT_CROP': case 'REMOVE_CROP': case 'TOGGLE_BOREWELL':
      event = action.type;
      break;
    case 'COMPLETE_FARMER_ACTION': case 'PERFORM_FARMING_STEP': {
      const plot = before.plots[action.plotId ?? before.farmerState.targetPlotId];
      const step = getCropById(plot?.cropId)?.farmingSteps[plot?.farmingStepIndex];
      if (step && after.notifications !== before.notifications)
        event = after.notifications.at(-1)?.type === 'warning' ? 'BLOCKED_STEP' : step.type;
      break;
    }
    default: return after;
  }
  return event ? { ...after, recentActions: [...(before.recentActions ?? []).slice(-2), event] } : after;
}
