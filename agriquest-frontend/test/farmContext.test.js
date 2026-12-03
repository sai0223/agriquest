import test from 'node:test';
import assert from 'node:assert/strict';
import { farmSnapshot, recordActivity } from '../src/farm3d/simulation/farmContext.js';
import { getCropById } from '../src/farm3d/data/cropData.js';

const rice = getCropById('rice');
const stepIndex = rice.farmingSteps.findIndex(step => step.needsBorewell);
const state = { selectedPlotId:'A1', selectedCropId:'tomato', plantingMode:true,
  farmerState:{isMoving:false}, borewellActive:false, plots:{A1:{
    id:'A1', cropId:rice.id, farmingStepIndex:stepIndex, growthStage:rice.farmingSteps[stepIndex].growthStage,
    stepProgress:0, soilMoisture:33, soilQuality:70, health:95, needsAction:true
  }, B2:{id:'B2',cropId:null,growthStage:'EMPTY',soilQuality:60,soilMoisture:50}} };
const stats = { totalPlots:16, plantedPlots:1, expectedYield:80, qualityLabel:{label:'Good'} };
const read = state => farmSnapshot(state,'pending',stats);

test('the current plot and planting choice have distinct meanings', () => {
  assert.equal(read(state).cropId,'rice');
  assert.equal(read(state).selectedCropId,'tomato');
  assert.equal(read(state).expectedYield,stats.expectedYield);
  const empty = read({...state,selectedPlotId:'B2'});
  assert.equal(empty.cropId,undefined);
  assert.ok(empty.availableActions.includes('click_empty_plot_to_plant'));
});
test('action gating follows the current step, pump and farmer', () => {
  assert.equal(read(state).growthStage,rice.farmingSteps[stepIndex].growthStage);
  assert.equal(read(state).stepNeedsBorewell,true);
  assert.ok(!read(state).availableActions.includes('perform_current_step'));
  assert.ok(read({...state,borewellActive:true}).availableActions.includes('perform_current_step'));
  assert.ok(!read({...state,borewellActive:true,farmerState:{isMoving:true}}).availableActions.includes('perform_current_step'));
});
test('loading and failed loads have no invented defaults', () => {
  for (const workspaceStatus of ['loading','load-error'])
    assert.deepEqual(farmSnapshot(null,workspaceStatus,null),{workspaceStatus});
});
test('three decisions survive ticks without recording animation or changing the workspace', () => {
  let before = state;
  for (const type of ['SELECT_CROP','PLANT_CROP','TOGGLE_BOREWELL','REMOVE_CROP'])
    before = recordActivity(before,{...before},{type});
  assert.deepEqual(before.recentActions,['PLANT_CROP','TOGGLE_BOREWELL','REMOVE_CROP']);
  const moving = {...before};
  assert.equal(recordActivity(before,moving,{type:'UPDATE_FARMER_POSITION'}),moving);
});

test('B3 awaiting ploughing on a fully assigned farm is occupied and unsown', () => {
  const plot = {...state.plots.A1, id:'B3', growthStage:'EMPTY', farmingStepIndex:0};
  const farm = farmSnapshot({...state, selectedPlotId:'B3', plots:{B3:plot}}, 'ready',
    {...stats, plantedPlots:16});
  assert.equal(farm.cropId,'rice');
  assert.equal(farm.step,'PLOUGH');
  assert.equal(farm.sown,false);
  assert.equal(farm.growthStage,undefined);
  assert.ok(!farm.availableActions.includes('click_empty_plot_to_plant'));
});
