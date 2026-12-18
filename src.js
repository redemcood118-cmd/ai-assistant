const $=id=>document.getElementById(id);let chatMode=localStorage.getItem('assistant_mode')||'chat',apiKey=localStorage.getItem('gemini_key')||'',models=[],selectedModel=localStorage.getItem('gemini_model')||'',chats=JSON.parse(localStorage.getItem('coding_chats')||'[]'),activeId=null,pending=[],selectedVoice=localStorage.getItem('voice_name')||'',voices=[],recognition=null,callMode=false;
const toast=t=>{const e=$('toast');e.textContent=t;e.classList.remove('hidden');setTimeout(()=>e.classList.add('hidden'),2600)};
const save=()=>localStorage.setItem('coding_chats',JSON.stringify(chats));
const current=()=>chats.find(c=>c.id===activeId);
function fresh(){const c={id:crypto.randomUUID(),title:'New chat',messages:[],updated:Date.now()};chats.unshift(c);activeId=c.id;save();renderHistory();renderChat();$('sidebar').classList.remove('open')}
function renderHistory(){$('history').innerHTML='';chats.forEach(c=>{const b=document.createElement('button');b.textContent=c.title;b.className=c.id===activeId?'active':'';b.onclick=()=>{activeId=c.id;renderHistory();renderChat();$('sidebar').classList.remove('open')};$('history').append(b)})}
function renderRichText(target,raw){const chunks=String(raw||'').split(/```/);chunks.forEach((chunk,i)=>{if(i%2===1){const first=chunk.indexOf('\\n');const lang=first>=0?chunk.slice(0,first).trim():'code';const code=first>=0?chunk.slice(first+1):chunk;const box=document.createElement('div');box.className='codebox';const head=document.createElement('div');head.className='codehead';const label=document.createElement('span');label.textContent=lang||'code';const copy=document.createElement('button');copy.textContent='Copy code';copy.onclick=()=>navigator.clipboard?.writeText(code);head.append(label,copy);const pre=document.createElement('pre');pre.textContent=code.replace(/^\\n|\\n$/g,'');box.append(head,pre);target.append(box)}else if(chunk){const p=document.createElement('div');p.className='plain';p.textContent=chunk;target.append(p)}})}
function setMode(mode){chatMode=mode;localStorage.setItem('assistant_mode',mode);$('chatMode').classList.toggle('active',mode==='chat');$('codingMode').classList.toggle('active',mode==='coding');$('prompt').placeholder=mode==='coding'?'Ask about code, debugging, or building…':'Message AI Assistant…';}
$('chatMode').onclick=()=>setMode('chat');$('codingMode').onclick=()=>setMode('coding');
function renderChat(){const t=$('thread');t.innerHTML='';const c=current();if(!c||!c.messages.length){const w=document.createElement('div');w.className='welcome';w.innerHTML='<h1>What can I help you build?</h1><p>Your AI coding partner, powered by Gemini.</p><div class="suggestions"><button data-prompt="Help me plan and build a modern web application.">✦ Build a web application</button><button data-prompt="Explain this code step by step.">⌘ Explain some code</button><button data-prompt="Find and fix bugs in my code.">⚡ Debug my code</button><button data-prompt="Write clean, well-structured code for this task: ">✎ Write some code</button></div>';t.append(w);w.querySelectorAll('[data-prompt]').forEach(b=>b.onclick=()=>{$('prompt').value=b.dataset.prompt;$('prompt').focus();updateSend()});return}
c.messages.forEach(m=>{const row=document.createElement('div');row.className='message '+m.role;const av=document.createElement('div');av.className='avatar';av.textContent=m.role==='user'?'You':'AI';const bubble=document.createElement('div');bubble.className='bubble';renderRichText(bubble,m.text);if(m.files?.length){const at=document.createElement('div');at.className='attachments';m.files.forEach(f=>{if(f.type?.startsWith('image/')){const im=document.createElement('img');im.src=f.data;at.append(im)}else{const a=document.createElement('span');a.textContent='📎 '+f.name;at.append(a)}});bubble.append(at)}row.append(av,bubble);t.append(row)});$('content').scrollTop=$('content').scrollHeight}
function updateSend(){$('sendBtn').disabled=!$('prompt').value.trim()&&!pending.length}
function openModal(id){$(id).classList.add('open')}function closeModals(){document.querySelectorAll('.modalback').forEach(x=>x.classList.remove('open'))}
function renderModels(){const menu=$('modelMenu');menu.innerHTML='';models.forEach(m=>{const b=document.createElement('button');b.textContent=m.name.replace('models/','');b.onclick=()=>{selectedModel=m.name;localStorage.setItem('gemini_model',selectedModel);$('modelPick').textContent=m.name.replace('models/','')+'⌄';menu.classList.remove('open')};menu.append(b)});}
async function fetchModels(key){const res=await fetch('https://generativelanguage.googleapis.com/v1beta/models?key='+encodeURIComponent(key));const data=await res.json();if(!res.ok)throw Error(data.error?.message||'Could not verify API key');return (data.models||[]).filter(m=>(m.supportedGenerationMethods||[]).includes('generateContent')).sort((a,b)=>a.name.localeCompare(b.name))}
$('openSettings').onclick=()=>{$('apiKey').value=apiKey;openModal('apiModal')};
$('getKey').onclick=()=>window.open('https://aistudio.google.com/app/apikey','_blank');
$('verifyKey').onclick=async()=>{const key=$('apiKey').value.trim();if(!key){$('apiStatus').textContent='Enter an API key first.';return}$('apiStatus').textContent='Verifying key and fetching models…';$('verifyKey').disabled=true;try{models=await fetchModels(key);if(!models.length)throw Error('No models supporting generateContent were found.');apiKey=key;localStorage.setItem('gemini_key',key);if(!models.some(m=>m.name===selectedModel))selectedModel=models[0].name;localStorage.setItem('gemini_model',selectedModel);$('apiStatus').textContent='Verified. '+models.length+' models fetched.';renderModels();toast('Gemini API connected')}catch(e){$('apiStatus').textContent=e.message}finally{$('verifyKey').disabled=false}};

$('newChat').onclick=fresh;$('newChatTop').onclick=fresh;$('menuBtn').onclick=()=>$('sidebar').classList.toggle('open');setMode(chatMode);
$('attachBtn').onclick=()=>$('fileInput').click();$('fileInput').onchange=async e=>{for(const f of e.target.files){if(f.size>12*1024*1024){toast(f.name+' is over 12 MB');continue}const data=await new Promise((ok,no)=>{const r=new FileReader();r.onload=()=>ok(r.result);r.onerror=no;r.readAsDataURL(f)});pending.push({name:f.name,type:f.type||'application/octet-stream',data});}renderPending();e.target.value='';updateSend()};
function renderPending(){$('pending').innerHTML='';pending.forEach((f,i)=>{const s=document.createElement('span');s.textContent='📎 '+f.name+' ×';s.style.cssText='background:#444;padding:5px 9px;border-radius:8px;font-size:12px;cursor:pointer';s.onclick=()=>{pending.splice(i,1);renderPending();updateSend()};$('pending').append(s)})}
$('prompt').oninput=()=>{updateSend();$('prompt').style.height='auto';$('prompt').style.height=Math.min($('prompt').scrollHeight,180)+'px'};$('prompt').onkeydown=e=>{if(e.key==='Enter'&&!e.shiftKey){e.preventDefault();send()}};
async function send(){const text=$('prompt').value.trim();if(!text&&!pending.length)return;if(!apiKey){toast('Please set your Gemini API key');openModal('apiModal');return}if(!selectedModel){toast('Select a Gemini model');return}if(!current())fresh();const c=current(),files=pending.splice(0);const msg={role:'user',text,files};c.messages.push(msg);if(c.messages.length===1)c.title=(text||files[0]?.name||'New chat').slice(0,38);c.updated=Date.now();$('prompt').value='';$('prompt').style.height='auto';renderPending();updateSend();renderHistory();renderChat();const loading=document.createElement('div');loading.className='typing';loading.textContent='Gemini is thinking…';$('thread').append(loading);$('content').scrollTop=$('content').scrollHeight;$('status').textContent='Generating…';
try{const parts=[];if(text)parts.push({text});for(const f of files){if(f.type.startsWith('image/')||f.type==='application/pdf'||f.type.startsWith('audio/')||f.type.startsWith('video/'))parts.push({inlineData:{mimeType:f.type,data:f.data.split(',')[1]}});else if(f.type==='text/plain'||/\.(txt|md|js|ts|py|json|html|css)$/i.test(f.name)){parts.push({text:'\n\nAttached file '+f.name+':\n'+atob(f.data.split(',')[1])})}else parts.push({text:'Attached file: '+f.name+' ('+f.type+'). This file is attached but cannot be read by the current Gemini request path.'})}
const history=c.messages.slice(0,-1).map(m=>({role:m.role==='assistant'?'model':'user',parts:[{text:m.text||''}]}));const res=await fetch('https://generativelanguage.googleapis.com/v1beta/'+selectedModel+':generateContent?key='+encodeURIComponent(apiKey),{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({systemInstruction:{parts:[{text:chatMode==='coding'?'You are an expert coding assistant. Help with programming, explain solutions clearly, and put all code in fenced code blocks with an appropriate language label. You can also answer normal chat questions.':'You are a helpful general chat assistant. Answer naturally and clearly. If code is requested, put it in fenced code blocks with an appropriate language label.'}]},contents:[...history,{role:'user',parts}],generationConfig:{temperature:.7}})});const data=await res.json();if(!res.ok)throw Error(data.error?.message||'Gemini request failed');const answer=(data.candidates?.[0]?.content?.parts||[]).map(p=>p.text||'').join('\n')||'No text response received.';c.messages.push({role:'assistant',text:answer});if(callMode){$('callStatus').textContent='AI is speaking…';$('callScreen').classList.add('speaking');speak(answer);speechSynthesis?.getVoices?.();const poll=setInterval(()=>{if(!speechSynthesis?.speaking){clearInterval(poll);$('callScreen').classList.remove('speaking');if(callMode)$('callStatus').textContent='Listening…'}},300)} }catch(e){c.messages.push({role:'assistant',text:'Error: '+e.message})}finally{save();renderChat();$('status').textContent=''}}
$('sendBtn').onclick=send;
function loadVoices(){
 voices=window.speechSynthesis?.getVoices?.()||[];if(!selectedVoice&&voices.length){const preferred=voices.find(v=>/^hi(-|_)?IN/i.test(v.lang))||voices.find(v=>/^en(-|_)?IN/i.test(v.lang))||voices[0];selectedVoice=preferred.name;localStorage.setItem('voice_name',selectedVoice);}
 const list=$('voiceList');list.innerHTML='';
 const supported=voices.filter(v=>/^(en|hi)/i.test(v.lang));
 (supported.length?supported:voices).forEach(v=>{
  const row=document.createElement('div');row.className='voiceitem'+(v.name===selectedVoice?' selected':'');
  const name=document.createElement('span');name.textContent=v.name+' · '+v.lang;
  const actions=document.createElement('span');
  const preview=document.createElement('button');preview.className='secondary';preview.textContent='▶ Preview';
  preview.onclick=()=>speak('Hello! Namaste! I am ready to help you.');
  const choose=document.createElement('button');choose.className='secondary';choose.textContent='Select';
  choose.onclick=()=>{selectedVoice=v.name;localStorage.setItem('voice_name',selectedVoice);loadVoices();};
  actions.append(preview,choose);row.append(name,actions);list.append(row);
 });
 if(!list.children.length)list.textContent='No system voices available. Install a Hindi or English speech voice in Android settings.';
}
window.speechSynthesis?.addEventListener?.('voiceschanged',loadVoices);
$('voiceSettings').onclick=()=>{loadVoices();openModal('voicesModal');checkMicPermission()};$('requestMicBtn').onclick=async()=>{await requestMicPermission();checkMicPermission()};
$('callSettingsBtn').onclick=()=>{loadVoices();openModal('voicesModal');checkMicPermission()};
$('saveVoice').onclick=()=>{localStorage.setItem('voice_name',selectedVoice);closeModals();toast('Voice saved');};
async function checkMicPermission(){
 const status=$('permissionStatus');if(!status)return;
 try{if(navigator.permissions?.query){const p=await navigator.permissions.query({name:'microphone'});status.textContent='Microphone permission: '+p.state; p.onchange=()=>status.textContent='Microphone permission: '+p.state;}
 else status.textContent='Microphone permission is requested when you start voice input.';}catch(_){status.textContent='Microphone permission will be requested when voice starts.'}
}
async function requestMicPermission(){
 const status=$('permissionStatus');
 if(!navigator.mediaDevices?.getUserMedia){if(status)status.textContent='Microphone access is unavailable in this app/browser.';return false;}
 try{const stream=await navigator.mediaDevices.getUserMedia({audio:true});stream.getTracks().forEach(t=>t.stop());if(status)status.textContent='Microphone permission granted.';return true;}
 catch(e){if(status)status.textContent=e.name==='NotAllowedError'?'Microphone permission denied. Allow it in Android App info → Permissions.':'Microphone error: '+e.message;return false;}
}
function speak(text){
 if(!window.speechSynthesis||!window.SpeechSynthesisUtterance){toast('Speech output is not supported on this device');return;}
 speechSynthesis.cancel();const utterance=new SpeechSynthesisUtterance(String(text));
 const voice=voices.find(v=>v.name===selectedVoice);if(voice){utterance.voice=voice;utterance.lang=voice.lang;}else utterance.lang=/[\\u0900-\\u097F]/.test(text)?'hi-IN':'en-IN';
 utterance.rate=1;utterance.pitch=1;utterance.volume=1;
 utterance.onstart=()=>{$('callScreen')?.classList.add('speaking');if(callMode)$('callStatus').textContent='AI is speaking…';};
 utterance.onend=()=>{$('callScreen')?.classList.remove('speaking');if(callMode){$('callStatus').textContent='Listening…';startRecognitionCycle();}};
 utterance.onerror=()=>{$('callScreen')?.classList.remove('speaking');if(callMode)startRecognitionCycle();};
 speechSynthesis.speak(utterance);
}
let callMuted=false,recognitionActive=false,recognitionGeneration=0;
async function startRecognitionCycle(){
 if(!callMode||callMuted||recognitionActive)return;
 const SR=window.SpeechRecognition||window.webkitSpeechRecognition;
 if(!SR){$('callStatus').textContent='Live speech recognition is not supported by this Android WebView. Use the mic button for dictation.';return;}
 const generation=++recognitionGeneration;const r=new SR();recognition=r;r.lang='hi-IN';r.continuous=false;r.interimResults=false;r.maxAlternatives=1;recognitionActive=true;
 r.onstart=()=>{$('callStatus').textContent='Listening…';};
 r.onresult=e=>{const heard=e.results?.[0]?.[0]?.transcript||'';if(heard&&callMode&&!callMuted){recognitionActive=false;$('prompt').value=heard;updateSend();$('callStatus').textContent='Thinking…';send();}};
 r.onerror=e=>{$('callStatus').textContent=e.error==='not-allowed'?'Microphone permission denied. Allow microphone access in Android settings.':'Voice input: '+e.error;};
 r.onend=()=>{recognitionActive=false;if(callMode&&!callMuted&&generation===recognitionGeneration&&!speechSynthesis?.speaking){setTimeout(()=>{if(callMode&&!callMuted&&!speechSynthesis?.speaking)startRecognitionCycle()},700);}};
 try{r.start();}catch(e){recognitionActive=false;$('callStatus').textContent='Could not start microphone: '+e.message;}
}
$('callBtn').onclick=async()=>{$('callScreen').classList.add('open');$('callScreen').classList.remove('speaking');callMode=true;callMuted=false;$('muteCallBtn').textContent='🎙';const ok=await requestMicPermission();if(ok)startRecognitionCycle();else{$('callStatus').textContent='Allow microphone permission to start voice chat.';}};
$('callMenuBtn').onclick=()=>$('sidebar').classList.toggle('open');
$('callModeBtn').onclick=()=>{loadVoices();openModal('voicesModal');};
$('muteCallBtn').onclick=()=>{callMuted=!callMuted;$('muteCallBtn').textContent=callMuted?'🔇':'🎙';if(callMuted){recognitionGeneration++;recognition?.stop();recognitionActive=false;$('callStatus').textContent='Microphone muted';}else{$('callStatus').textContent='Listening…';startRecognitionCycle();}};
$('stopCall').onclick=()=>{callMode=false;callMuted=false;recognitionGeneration++;recognition?.stop();recognitionActive=false;speechSynthesis?.cancel();$('callScreen').classList.remove('open','speaking');$('callStatus').textContent='Voice conversation ended.';};
$('micBtn').onclick=async()=>{const ok=await requestMicPermission();if(!ok)return;const SR=window.SpeechRecognition||window.webkitSpeechRecognition;if(!SR){toast('Speech recognition is not supported by this Android WebView');return;}const r=new SR();r.lang='hi-IN';r.interimResults=false;r.onresult=e=>{$('prompt').value+=($('prompt').value?' ':'')+e.results[0][0].transcript;updateSend()};r.onerror=e=>toast('Voice input error: '+e.error);try{r.start();toast('Listening…')}catch(e){toast('Could not start microphone: '+e.message)}};
document.querySelectorAll('.closeModal').forEach(b=>b.onclick=closeModals);document.querySelectorAll('.modalback').forEach(m=>m.onclick=e=>{if(e.target===m)closeModals()});
if(apiKey){fetchModels(apiKey).then(ms=>{models=ms;if(!selectedModel&&models[0])selectedModel=models[0].name;}).catch(()=>{})}if(!chats.length)fresh();else{activeId=chats[0].id;renderHistory();renderChat()}updateSend();
