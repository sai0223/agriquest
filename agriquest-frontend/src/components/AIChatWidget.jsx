import { guideLanguage, guideText } from './guideLanguage';
import { FarmCoach } from '../tutoring/FarmCoach';
import React, { useState, useRef, useEffect } from 'react';
import { requestFarmCapture } from '../farm3d/components/farmCapture.js';
import { startDestinationGuide } from './destinationGuide';
import { startGuidance } from './guidance';
import { useLocation, useNavigate } from 'react-router-dom';
import { useTutorSnapshot } from '../context/tutor';
import { aiAPI } from '../api';
import { useAuth } from '../context/AuthContext';

export default function AIChatWidget() {
  const { user } = useAuth();
  return user ? <ChatPanel key={user.id} user={user} /> : null;
}

function ChatPanel({ user }) {
  const snapshot = useTutorSnapshot();
  const hintCooldown=useRef({time:0,key:''});
  const prefKey='agriquest-tutor-'+user.id;
  const [prefs,setPrefs]=useState(()=>{
    try {return JSON.parse(localStorage.getItem(prefKey)) || {level:'AUTO',proactive:false};}
    catch {return {level:'AUTO',proactive:false};}
  });
  function updatePrefs(change) {
    const next={...prefs,...change}; setPrefs(next);
    try {localStorage.setItem(prefKey,JSON.stringify(next));} catch { /* Session preferences still apply. */ }
  }
  const [ratingStatus,setRatingStatus]=useState('');
  async function rate(id,helpful) {
    try {
      await aiAPI.rate(id,helpful);
      setMessages(list=>list.map(m=>m.id===id?{...m,helpful}:m));
      setRatingStatus('Feedback saved.');
    } catch {setRatingStatus('Feedback could not be saved. Try again.');}
  }
  const { pathname, key } = useLocation();
  const navigate = useNavigate();
  const activeGuide = useRef(null);
  const destinationGuide = useRef(null);
  useEffect(() => () => destinationGuide.current?.(), []);
  const pendingPlanting = useRef(false);
  const latestSnapshot = useRef(snapshot);
  useEffect(() => { latestSnapshot.current = snapshot; }, [snapshot]);
  useEffect(() => {
    if (!pendingPlanting.current || pathname !== '/farm') return;
    const language = pendingPlanting.current;
    pendingPlanting.current = false;
    const read = () => latestSnapshot.current();
    const timer = setInterval(() => {
      const ctx = read();
      if (ctx.farm?.workspaceStatus === 'load-error') { clearInterval(timer); return; }
      if (!ctx.farm?.availableActions) return;
      clearInterval(timer);
      activeGuide.current = startGuidance({type:'START_GUIDED_TOUR',target:'planting',language},ctx,user.role,navigate,() => launcher.current?.focus(),read);
    },180);
    return () => clearInterval(timer);
  }, [pathname,user.role,navigate]);
  useEffect(() => () => { activeGuide.current?.(); activeGuide.current = null; }, [key]);
  const dismiss = i => setMessages(list => list.map((item,index) => index === i ? {...item,guidance:null,guideChoices:null} : item));
  const accept = (m,i) => {
    dismiss(i);
    try {
      const current = snapshot();
      if (m.key !== key || m.plot !== current.farm?.selectedPlotId) throw new Error('The view has changed. Ask again for current guidance.');
      destinationGuide.current?.();
      if ((m.guidance.type === 'NAVIGATE_TO_PAGE' && m.guidance.target === 'dashboard') ||
          (m.guidance.type === 'START_GUIDED_TOUR' && m.guidance.target === 'harvesting')) {
        destinationGuide.current = startDestinationGuide(m.guidance.target,user.role,() => latestSnapshot.current(),navigate,message => {
          destinationGuide.current = null;
          if (message) {
            setMessages(list => [...list,{role:'ai',text:message,error:true}]);
            setOpen(true);
          } else launcher.current?.focus();
        },m.guidance.language);
      } else if (m.guidance.type === 'NAVIGATE_TO_PAGE' && m.guidance.target === 'farm-planting') {
        pendingPlanting.current = m.guidance.language;
        navigate('/farm');
      } else activeGuide.current = startGuidance(m.guidance,current,user.role,navigate,() => launcher.current?.focus(),() => latestSnapshot.current());
      close();
    } catch (error) {
      setMessages(list => [...list,{role:'ai',text:error.message,error:true}]);
    }
  };
  const [expanded, setExpanded] = useState(false);
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState([
    {
      role: 'ai',
      text: user.role === 'FARMER'
        ? '👨‍🌾 Hi! I\'m your AgriAdvisor. Describe your crop issue and I\'ll help diagnose it.'
        : '🌱 Hi! I\'m AgriBot. Ask me anything about farming — soil, irrigation, pests, or crops!'
    }
  ]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [attachment,setAttachment] = useState(null);
  const [captureStatus,setCaptureStatus] = useState('');
  const [capturing,setCapturing] = useState(false);
  const captureVersion = useRef(0);
  const sending = useRef(false);
  useEffect(() => {
    setAttachment(null); setCaptureStatus(''); setCapturing(false);
    captureVersion.current++;
  },[key]);
  const capture = async (farmOnly = false) => {
    const version = ++captureVersion.current;
    setCapturing(true); setCaptureStatus('Capturing your view...');
    try {
      const context = snapshot();
      if (context.route === '/farm' && !context.farm?.availableActions) throw Error('Wait for your farm workspace to load.');
      const image = farmOnly ? await requestFarmCapture() : await (await import('./capturePage')).capturePage(context.route);
      if (version === captureVersion.current) {
        setAttachment({image, context, key, id:crypto.randomUUID()});
        setCaptureStatus('');
      }
    } catch (error) {
      if (version === captureVersion.current) setCaptureStatus(error.name === 'SecurityError' ? 'The browser blocked canvas capture. You can still send text.' : error.message);
    } finally { if (version === captureVersion.current) setCapturing(false); }
  };
  const bottomRef = useRef(null);

  const launcher = useRef(null);
  const close = () => {
    setExpanded(false);
    setOpen(false);
    launcher.current?.focus({ preventScroll: true });
  };

  useEffect(() => {
    if (open) bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, open, loading]);

  const send = async (value = input, useImage = true) => {
    const shot = useImage && attachment?.key === key ? attachment : null;
    const query = value.trim() || (shot ? 'Explain this captured AgriQuest view.' : '');
    if (!query || sending.current || capturing) return;
    const live = snapshot();
    if (shot && (Date.now()-shot.context.capturedAt>120000 || live.farm?.selectedPlotId!==shot.context.farm?.selectedPlotId)) {
      setCaptureStatus('This preview is out of date. Replace or remove it before sending.'); return;
    }
    const context = {...(shot?.context ?? live)};
    if (user.role==='STUDENT') context.explanationLevel=prefs.level;
    sending.current = true;
    setInput('');
    setMessages(m => [...m, { role: 'user', text: query }]);
    setLoading(true);
    try {
      const res = shot ? await aiAPI.analyse(query,context,shot.image,shot.id) : await aiAPI.chat(query, context);
      if (shot) setAttachment(null);
      const { response, fallbackReason } = res.data;
      const text = fallbackReason ? `${response}\n\n${fallbackReason}` : response;
      setMessages(m => [...m, { role: 'ai', text, id:res.data.id, route: context.route, key, plot:context.farm?.selectedPlotId, language:guideLanguage(query), guideChoices:res.data.guideChoices, guidance:res.data.guidance && {...res.data.guidance,language:guideLanguage(query)} }]);
    } catch (error) {
      if (shot) setInput(query);
      const text = shot && error.response?.status === 400 ? 'The capture was rejected. Replace the preview and try again.'
        : error.response?.status === 429
        ? 'AgriBot has reached its request limit. Try again later.'
        : 'Unable to reach AgriBot. Check your session or try again later.';
      setMessages(m => [...m, { role: 'ai', text, error: true }]);
    } finally {
      sending.current = false;
      setLoading(false);
    }
  };

  const latest = messages.at(-1);
  const plantingOffer = latest?.key === key && ['planting','farm-planting'].includes(latest.guidance?.target);
  return (
    <div className="chat-widget" data-open={open} data-expanded={expanded} onKeyDown={e => { if (open && e.key === 'Escape') close(); }}>
        {user.role==='STUDENT' && pathname==='/farm' && !open && <FarmCoach key="notice" cooldown={hintCooldown} read={snapshot} open={false} enabled={prefs.proactive}
          explain={q=>{setOpen(true);send(q,false);}} />}
        <div id="agribot-panel" className="chat-panel" inert={!open} aria-hidden={!open}>
          <div className="chat-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <span>🤖</span>
              <div>
                <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 700, fontSize: '0.9rem' }}>
                  {user.role === 'FARMER' ? 'AgriAdvisor' : 'AgriBot'}
                </div>
                <div style={{ fontSize: '0.65rem', color: 'var(--clr-text-muted)' }}>
                  {user.role === 'FARMER' ? 'Diagnostic Mode' : 'Learning Mode'}
                </div>
              </div>
            </div>
            <div className="chat-window-controls">
              <button className="btn-ghost btn btn-sm" aria-controls="agribot-panel"
                aria-label={expanded ? 'Restore chat size' : 'Expand chat'} title={expanded ? 'Restore chat size' : 'Expand chat'}
                onClick={() => setExpanded(value => !value)}>
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                  <path d={expanded ? 'M3 9h6V3m12 12h-6v6M9 9 3 3m12 12 6 6' : 'M3 9V3h6m12 12v6h-6M3 3l6 6m12 12-6-6'} />
                </svg>
              </button>
            <button className="btn-ghost btn btn-sm" aria-label="Close chat" onClick={close}>✕</button>
            </div>
          </div>

          {user.role==='STUDENT' && <details className="tutor-settings"><summary>Tutor settings</summary>
            <label>Explanation level <select value={prefs.level} onChange={e=>updatePrefs({level:e.target.value})}>
              {['AUTO','BEGINNER','INTERMEDIATE','ADVANCED'].map(value=><option key={value}>{value}</option>)}</select></label>
            <label><input type="checkbox" checked={prefs.proactive} onChange={e=>updatePrefs({proactive:e.target.checked})}/> Offer farm hints</label>
          </details>}
          <div className="chat-messages">
            {messages.map((m, i) => (
              <div key={i} role={m.error ? 'alert' : undefined} style={{ whiteSpace: 'pre-wrap' }} className={`chat-message ${m.role}`}>{m.route && m.route !== pathname && <small>Reply about {m.route}<br /></small>}{m.text}{m.key === key && m.guideChoices?.length > 0 && <div>
                {m.guideChoices.map(choice => <button key={choice.target} className="btn btn-primary btn-sm"
                  onClick={() => accept({...m,guidance:{...choice,language:m.language}},i)}>
                  {choice.target === 'harvesting' ? (m.language === 'te' ? 'పంట కోత' : 'Harvesting option')
                    : (m.language === 'te' ? 'డాష్‌బోర్డ్ · నా పురోగతి' : 'Dashboard · My learning progress')}
                </button>)}
                <button className="btn btn-ghost btn-sm" onClick={() => dismiss(i)}>{guideText(m.language,'Dismiss')}</button>
              </div>}{m.guidance && m.key === key && !(plantingOffer && m === latest) && <div>
                <p>{m.guidance.explanation}</p>
                <button className="btn btn-primary btn-sm" onClick={() => accept(m,i)}>{guideText(m.guidance.language,'Show me')}</button>{' '}
                <button className="btn btn-ghost btn-sm" onClick={() => dismiss(i)}>{guideText(m.guidance.language,'Dismiss')}</button>
              </div>}{user.role==='STUDENT' && m.id && <div aria-label="Rate this explanation">
                <button className="btn btn-ghost btn-sm" aria-pressed={m.helpful===true} onClick={()=>rate(m.id,true)}>Helpful</button>
                <button className="btn btn-ghost btn-sm" aria-pressed={m.helpful===false} onClick={()=>rate(m.id,false)}>Needs work</button>
              </div>}</div>
            ))}
            {loading && (
              <div role="status" className="chat-message ai" style={{ animation: 'pulse 1s infinite' }}>
                {attachment ? 'Analysing your captured view...' : 'Thinking...'}
              </div>
            )}
            {ratingStatus && <small role="status">{ratingStatus}</small>}
            {user.role==='STUDENT' && pathname==='/farm' && open && <FarmCoach cooldown={hintCooldown} read={snapshot} open enabled={false} explain={q=>send(q,false)}/>}
            {user.role==='STUDENT' && open && <button className="btn btn-ghost btn-sm" disabled={loading} onClick={()=>send('Recommend a lesson for my learning needs.',false)}>Recommend a lesson</button>}
            <div ref={bottomRef} />
          </div>

          {plantingOffer && <div className="chat-suggestions" aria-label="Planting guidance">
            <button className="btn btn-primary" onClick={() => accept(latest,messages.length-1)}>{guideText(latest.guidance.language,'Start visual planting guide')}</button>
            <button className="btn btn-ghost btn-sm" onClick={() => dismiss(messages.length-1)}>{guideText(latest.guidance.language,'Dismiss')}</button>
          </div>}
          <div className="chat-suggestions" hidden={plantingOffer}>
            {(pathname === '/farm'
              ? ['Explain my selected crop', 'What should I do next?', 'Explain my farm statistics']
              : ['Explain this page', 'What should I do next?']).map(prompt => (
                <button key={prompt} className="btn btn-ghost btn-sm" disabled={loading}
                  onClick={() => attachment ? setInput(prompt) : send(prompt)}>{prompt}</button>
              ))}
          </div>
          {!['/login','/register'].includes(pathname) && <div className="chat-capture">
            {attachment?.key === key && <><img alt="AgriQuest view ready to send" src={attachment.image} />
              <small>Send shares this frame with Groq Cloud.</small></>}
            <div><button className="btn btn-ghost btn-sm" disabled={loading || capturing} onClick={()=>capture()}>
              {attachment ? 'Replace capture' : 'Capture this page'}</button>
              {pathname === '/farm' && !attachment && <button className="btn btn-ghost btn-sm" disabled={loading || capturing} onClick={()=>capture(true)}>Farm scene only</button>}
              {attachment && <button className="btn btn-ghost btn-sm" disabled={loading} onClick={()=>{setAttachment(null);setCaptureStatus('');}}>Remove</button>}</div>
            {captureStatus && <small role="status">{captureStatus}</small>}
          </div>}
          <div className="chat-input-row">
            <input
              maxLength={2000}
              aria-label="Message AgriBot"
              value={input}
              onChange={e => setInput(e.target.value)}
              onKeyDown={e => e.key === 'Enter' && send()}
              placeholder="Ask a farming question..."
              style={{ fontSize: '0.85rem' }}
            />
            <button className="btn btn-primary btn-sm" onClick={() => send()} aria-label="Send message" disabled={loading || capturing || (!attachment && !input.trim())}>
              ➤
            </button>
          </div>
        </div>

      <button
        ref={launcher}
        aria-controls="agribot-panel"
        aria-expanded={open}
        aria-label={open ? "Close AgriBot" : "Open AgriBot"}
        className="chat-toggle"
        onClick={() => open ? close() : setOpen(true)}
        title="AI Farming Assistant"
      >
        {open ? '✕' : '🤖'}
      </button>
    </div>
  );
}
