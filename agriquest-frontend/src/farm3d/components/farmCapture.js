export const imageEdge = Math.min(1600, Number(import.meta.env?.VITE_AGRIBOT_IMAGE_EDGE) || 1440);
const maxBytes = Math.min(2097152, Number(import.meta.env?.VITE_AGRIBOT_IMAGE_BYTES) || 2097152);

export async function capture(gl,scene,camera) {
  const source = gl.domElement;
  if (gl.getContext().isContextLost() || !source.width || !source.height) throw Error('Farm view is not ready.');
  const scale = Math.min(1,imageEdge/Math.max(source.width,source.height));
  const canvas=document.createElement('canvas');
  canvas.width=Math.max(1,Math.round(source.width*scale));
  canvas.height=Math.max(1,Math.round(source.height*scale));
  const ctx=canvas.getContext('2d');
  try {
    gl.render(scene,camera);
    ctx.drawImage(source,0,0,canvas.width,canvas.height);
    const samples=document.createElement('canvas');
    samples.width=samples.height=12;
    const sample=samples.getContext('2d');
    sample.drawImage(canvas,0,0,12,12);
    const pixels=sample.getImageData(0,0,12,12).data;
    if (!pixels.some((value,i)=>i%4!==3 && Math.abs(value-pixels[i%4])>8))
      throw Error('The frame was blank. Wait for the farm to load and capture again.');
    return await encodeCapture(canvas);
  } finally { canvas.width=canvas.height=0; }
}

export function requestFarmCapture() {
  let result;
  window.dispatchEvent(new CustomEvent('agriquest:capture-farm',{detail:{receive:promise=>{result=promise;}}}));
  return result ?? Promise.reject(Error('Wait for the Virtual Farm to finish loading.'));
}


export async function encodeCapture(canvas) {
    for (const quality of [0.84,0.68,0.5]) {
      const blob=await new Promise(resolve=>canvas.toBlob(resolve,'image/jpeg',quality));
      if (blob && blob.size<=maxBytes) return await new Promise((resolve,reject)=>{
        const reader=new FileReader();
        reader.onload=()=>resolve(reader.result);
        reader.onerror=()=>reject(Error('Could not read the captured frame.'));
        reader.readAsDataURL(blob);
      });
    }
    throw Error('The captured image exceeds the upload limit.');
}
