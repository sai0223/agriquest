import { useEffect, useRef, useState } from 'react';
import { farmLesson } from './farmLesson';

export function FarmCoach({read, enabled, open, explain, cooldown}) {
  const [lesson,setLesson]=useState(null);
  const [depth,setDepth]=useState(0);
  const [notice,setNotice]=useState(false);

  const currentKey=useRef(null);
  const snapshot=useRef(read);
  useEffect(()=>{ snapshot.current=read; },[read]);
  useEffect(()=>{
    if (!open && !enabled) return;
    function check() {
      const next=farmLesson(snapshot.current().farm);
      if (currentKey.current===next?.key) return;
      currentKey.current=next?.key;
      setLesson(next); setDepth(0);
      const offer=enabled && next && ['rejected','blocked','stalled','dry'].includes(next.code) && cooldown.current.key!==next.key && Date.now()-cooldown.current.time>=90000;
      setNotice(Boolean(offer));
      if (offer) cooldown.current={time:Date.now(),key:next.key};
    }
    check();
    const timer=setInterval(check,2000);
    return ()=>clearInterval(timer);
  },[enabled,open,cooldown]);
  if (!lesson || (!open && !(enabled && notice))) return null;
  return <aside className="farm-coach" aria-label="Farm tutor">
    {depth===0 ? <button className="btn btn-outline btn-sm" onClick={()=>setDepth(1)}>Hint for plot {lesson.plot}</button> :
      <><p role="status">{lesson.hints[depth-1]}</p>
        {depth<3 && <button className="btn btn-outline btn-sm" onClick={()=>setDepth(depth+1)}>Next hint</button>}
        <button className="btn btn-ghost btn-sm" onClick={()=>{setNotice(false);explain('Explain this simulation hint for plot '+lesson.plot+': '+lesson.hints[depth-1]);}}>Ask AgriBot why</button></>}
    {(!open || depth>0) && <button className="btn btn-ghost btn-sm" onClick={()=>{setNotice(false);setDepth(0);}}>Dismiss</button>}
  </aside>;
}
