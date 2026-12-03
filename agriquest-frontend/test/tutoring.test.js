import {test} from 'node:test';
import assert from 'node:assert/strict';
import {farmLesson} from '../src/tutoring/farmLesson.js';

const base={cropId:'rice',selectedPlotId:'A1',step:'SOW',sown:false,soilMoisture:45,availableActions:['select_plot']};
for(const [code,change] of [
  ['stalled',{step:'WAIT',stepNeedsBorewell:true,borewellActive:false}],
  ['rejected',{recentActions:['BLOCKED_STEP'],stepNeedsBorewell:true,borewellActive:false}],
  ['blocked',{step:'IRRIGATE',stepNeedsBorewell:true,borewellActive:false}],
  ['dry',{soilMoisture:14}],
  ['waiting',{step:'WAIT'}],
  ['busy',{farmerBusy:true}],
  ['preparing',{}],
  ['harvest',{step:'HARVEST',availableActions:['perform_current_step']}],
]){
  test('three progressive hints for '+code,()=>{
    const result=farmLesson({...base,...change});
    assert.equal(result.code,code);assert.equal(new Set(result.hints).size,3);assert.equal(result.plot,'A1');
  });
}
test('loading, empty and high-moisture plots do not create invented water mistakes',()=>{
  for(const farm of [{workspaceStatus:'loading'},{...base,cropId:null},{...base,step:'FERTILIZE',soilMoisture:95,sown:true}])
    assert.equal(farmLesson(farm),null);
});
