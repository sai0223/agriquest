import test from 'node:test';
import assert from 'node:assert/strict';
import { capture } from '../src/farm3d/components/farmCapture.js';

function renderer(lost = false) {
  return {domElement:{width:2880,height:1440},getContext:()=>({isContextLost:()=>lost}),render(){}};
}

test('rejects lost renderers before touching the canvas',async()=>{
  await assert.rejects(capture(renderer(true),{},{}),/not ready/);
});

test('copies one current frame, scales it proportionally and releases a blank canvas',async()=>{
  const calls=[];
  const output={getContext:()=>({drawImage:()=>calls.push('copy')})};
  const sampler={getContext:()=>({drawImage(){},getImageData:()=>({data:new Uint8ClampedArray(576)})})};
  const nodes=[output,sampler];
  const gl=renderer();
  const scene={}, camera={};
  gl.render=(actualScene,actualCamera)=>{
    assert.equal(actualScene,scene);
    assert.equal(actualCamera,camera);
    assert.equal(output.width,1440);
    assert.equal(output.height,720);
    calls.push('render');
  };
  globalThis.document={createElement:()=>nodes.shift()};
  try {
    await assert.rejects(capture(gl,scene,camera),/blank/);
    assert.deepEqual(calls,['render','copy']);
    assert.equal(output.width,0);
  } finally { delete globalThis.document; }
});
