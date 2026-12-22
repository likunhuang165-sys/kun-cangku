(()=>{
const app=document.getElementById('app'),data=window.EXHIBIT,imports=new Map(),homeImports=[];
let homeIndex=0,volume=1,fullscreen=false,active=null,activeRoute="",revision=0,hideTimer=null,holding=false,scrubbing=false;
let fullStage=null,fullAnchor=null,importBusy=false;
const nativeLibrary=!!(window.AndroidVideos&&typeof window.AndroidVideos.getLibrary==='function');
function syncLibrary(){
  if(!nativeLibrary)return;
  try{
    const library=JSON.parse(window.AndroidVideos.getLibrary());
    const entries=items=>Array.isArray(items)?items.filter(x=>x&&typeof x.name==='string'&&typeof x.src==='string'&&x.src.startsWith('file:///')).map(x=>({name:x.name,src:x.src})):[];
    homeImports.splice(0,homeImports.length,...entries(library.home));
    for(const g of data.groups)imports.set(g.id,entries(library[g.id]));
  }catch(error){console.error('本地视频列表读取失败',error)}
}
syncLibrary();
try{if(window.AndroidAudio)volume=window.AndroidAudio.getVolume()/100}catch(error){}
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const route=()=>location.hash.slice(1).split('/').filter(Boolean);
const group=id=>data.groups.find(x=>x.id===id);
const name=v=>v.name||decodeURIComponent((v.src||'').split('/').pop())||v.title||'视频';
const homes=()=>[...data.homePlaylist.filter(v=>v.src),...homeImports];
const videos=g=>[...g.topics.flatMap(t=>t.videos.map(v=>({...v,topic:t.name}))).filter(v=>v.src),...(imports.get(g.id)||[])];
const go=path=>{if(location.hash==='#'+path)render();else location.hash='#'+path};
function controls(kind){return `<div class='screen-controls'><button class='screen-exit' data-action='exit'>← 退出全屏</button><button class='screen-prev' data-action='${kind}-prev'>‹</button><button class='screen-next' data-action='${kind}-next'>›</button><div class='screen-seek'><span class='time-current'>0:00</span><input class='seek-slider' type='range' min='0' max='0' step='0.1' value='0' disabled aria-label='视频播放进度'><span class='time-total'>0:00</span></div><div class='screen-bottom'><button data-action='pause'>⏯</button><label>音量 <input class='volume-slider' type='range' min='0' max='100' value='${Math.round(volume*100)}'></label><button data-action='exit'>退出全屏</button></div></div>`}
function frame(body,crumb=''){exit();dispose();app.innerHTML=`<div class='shell'><header><button class='logo' data-go='/'><span class='logo-icon'>✳</span><span>细胞探索<small>CELL EXPLORATION</small></span></button><div class='top-right'><button class='home-link' data-go='/'>⌂ 首页</button><div class='brand-glass'><img src='assets/nuosai-logo-green.png' alt='诺赛生命方舟'></div></div></header>${crumb?`<nav class='breadcrumb'><button data-go='/'>首页</button><span>/</span><strong>${esc(crumb)}</strong></nav>`:''}${body}<footer><span>生命科学 · 互动影像</span><span>探索生命的每一种可能</span></footer></div>`}
// One owner for playback, one video element per displayed page.
function dispose(){
  revision++;
  if(!active)return;
  const v=active;active=null;
  v.onended=v.onerror=v.onloadedmetadata=v.onplay=v.ontimeupdate=v.ondurationchange=null;
  v.pause();v.removeAttribute('src');v.load();
}
function issue(v,message,token){
  if(active!==v||token!==revision||!v.isConnected)return;
  const stage=v.parentElement;
  let notice=stage.querySelector('.video-error');
  if(!notice){notice=document.createElement('div');notice.className='video-error';stage.appendChild(notice)}
  notice.textContent=message;
}
function startTrack(v,file,advance){
  if(!v||!file)return;
  if(active&&active!==v)dispose();
  active=v;const token=++revision;
  v.onended=v.onerror=v.onloadedmetadata=v.onplay=v.ontimeupdate=v.ondurationchange=null;
  v.pause();v.removeAttribute('src');v.load();
  v.parentElement.querySelector('.video-error')?.remove();
  v.volume=volume;v.muted=false;v.playsInline=true;
  v.setAttribute('controlslist','nofullscreen nodownload noremoteplayback');
  v.disablePictureInPicture=true;v.disableRemotePlayback=true;
  v.src=file.src;
  const owns=()=>active===v&&token===revision&&v.isConnected;
  v.onended=()=>{if(owns()&&v.ended)advance()};
  v.onerror=()=>{if(owns()&&v.error)issue(v,'视频无法播放，请检查文件或使用 MP4（H.264 / AAC）。',token)};
  v.onplay=()=>{if(owns())v.parentElement.querySelector('.video-error')?.remove()};
  v.onloadedmetadata=v.ondurationchange=v.ontimeupdate=()=>{if(owns())syncProgress(v)};
  scrubbing=false;syncProgress(v);
  v.load();
  v.play().catch(error=>{if(!owns()||error.name==='AbortError')return;issue(v,'请点击视频内的播放按钮开始播放。',token)});
}
function home(){const list=homes();if(homeIndex>=list.length)homeIndex=0;frame(`<main class='home-layout'><section class='home-main'><div class='hero-image'><div class='hero-overlay'><div class='kicker'><i></i> CELL SCIENCE EXHIBITION <span>2026</span></div><h1>探索生命的<br><em>微观宇宙</em></h1><p>从细胞到基因，开启一段看见生命本质的旅程。</p><div class='hero-bottom'><span>SCROLL TO EXPLORE</span><span>↓</span></div></div><div class='image-credit'>01 / LIFE IN MOTION</div></div><div class='section-line'><div><small>DISCOVER</small><h2>探索主题</h2></div><span>选择感兴趣的领域，观看视频讲解</span></div><div class='group-grid'>${data.groups.map((g,i)=>`<button class='group-card ${g.id}' data-go='/group/${g.id}'><div class='group-card-top'><span>${String(i+1).padStart(2,'0')} / 05</span><span>↗</span></div><div class='group-card-content'><small>${esc(g.en)}</small><h3>${esc(g.name)}</h3><p>${esc(g.intro)}</p></div><div class='group-card-bottom'><span>${esc(g.tag)}</span><span>进入影像 →</span></div></button>`).join('')}</div></section><aside class='playlist'><div class='aside-heading'><div><small>FEATURED FILMS</small><h2>影像放映</h2></div><span class='live'><i></i> 循环播放</span></div><div class='featured-stage' id='featured-stage'>${list.length?`<video id='featured-video' src='${esc(list[homeIndex].src)}' controls playsinline preload='auto'></video>`:`<div class='stage-placeholder'><span>✳</span><strong>等待视频接入</strong><small>点击下方按钮导入视频</small></div>`}${controls('home')}</div><div class='featured-actions'><button data-action='home-full'>⛶ 全屏</button><label class='import-button'>＋ 导入视频<input type='file' accept='video/*' multiple data-home-file hidden></label><button data-action='home-next'>下一个 →</button></div><div class='aside-subhead'><span>播放列表</span><small>${String(list.length).padStart(2,'0')} VIDEOS</small></div><div class='playlist-items'>${list.length?list.map((v,i)=>`<button class='playlist-row playlist-select ${i===homeIndex?'active':''}' data-playlist='${i}'><span class='playlist-number'>${String(i+1).padStart(2,'0')}</span><strong>${esc(name(v))}</strong><span class='playlist-arrow'>${i===homeIndex?'▮▮':'▶'}</span></button>`).join(''):`<label class='playlist-empty'>＋ 去导入视频<input type='file' accept='video/*' multiple data-home-file hidden></label>`}</div><div class='aside-note'>导入后显示文件名；${nativeLibrary?"视频已保存在本机，下次打开自动恢复播放列表。":"网页版测试的视频选择仅在本次使用期间有效。"}</div></aside></main>`);if(list.length)startTrack(document.getElementById('featured-video'),list[homeIndex],()=>nextHome(1))}
function selectHome(index){
  const list=homes();if(!list.length)return;
  homeIndex=(index%list.length+list.length)%list.length;
  const v=document.getElementById('featured-video');
  if(!v){home();return}
  document.querySelectorAll('[data-playlist]').forEach(row=>{
    const current=Number(row.dataset.playlist)===homeIndex;
    row.classList.toggle('active',current);
    row.querySelector('.playlist-arrow').textContent=current?'▮▮':'▶';
  });
  startTrack(v,list[homeIndex],()=>nextHome(1));
}
function nextHome(step){selectHome(homeIndex+step)}
function groupPage(g){const list=videos(g);frame(`<section class='page-hero ${g.id}'><div class='page-hero-image'></div><div class='page-hero-content'><div class='kicker'><i></i> ${esc(g.en)} <span>THE CELL ATLAS</span></div><h1>${esc(g.name)}</h1><p>${esc(g.intro)}</p><div class='page-count'><b>${String(list.length).padStart(2,'0')}</b><span>部影像</span></div></div></section><div class='section-line inner'><div><small>VIDEO COLLECTION</small><h2>视频讲解</h2></div><label class='group-import'>＋ 导入视频<input type='file' accept='video/*' multiple data-group-file='${g.id}' hidden></label></div>${list.length?`<section class='video-grid ${g.id}'>${list.map((v,i)=>`<button class='video-card' data-go='/play/${g.id}/${i}'><div class='video-art'><span>VIDEO ${String(i+1).padStart(2,'0')}</span><b>▶</b></div><div class='video-card-text'><small>${esc(v.topic||'导入视频')} / READY TO PLAY</small><h3>${esc(name(v))}</h3><span>播放视频 ↗</span></div></button>`).join('')}</section>`:`<div class='group-empty'><span>◌</span><h2>视频尚未导入</h2><p>点击“导入视频”，选取这一类别的讲解视频。</p><label class='group-import'>＋ 导入视频<input type='file' accept='video/*' multiple data-group-file='${g.id}' hidden></label></div>`}`,g.name)}
function playPage(g,i){const list=videos(g),v=list[i];if(!v){groupPage(g);return}frame(`<section class='player-heading'><div><div class='kicker'><i></i> ${esc(g.name)} / 视频讲解</div><h1>${esc(name(v))}</h1></div><button class='back-list' data-go='/group/${g.id}'>← 返回视频列表</button></section><div class='player-wrap ${g.id}' id='player-wrap'><video id='main-video' src='${esc(v.src)}' controls playsinline preload='auto'></video>${controls('group')}</div><div class='player-tools'><span>VIDEO PLAYER · ${esc(g.en)} · ${i+1}/${list.length}</span><button data-action='group-full'>⛶ 全屏播放</button></div>`,g.name);startTrack(document.getElementById('main-video'),v,()=>nextGroup(g,1))}
function nextGroup(g,step){
  const list=videos(g);if(!list.length)return;
  const i=Number(route()[2])||0,next=(i+step+list.length)%list.length;
  const v=document.getElementById('main-video');
  if(!v){go('/play/'+g.id+'/'+next);return}
  history.replaceState(null,'','#/play/'+g.id+'/'+next);
  activeRoute=location.hash;
  document.querySelector('.player-heading h1').textContent=name(list[next]);
  document.querySelector('.player-tools span').textContent='VIDEO PLAYER · '+g.en+' · '+(next+1)+'/'+list.length;
  startTrack(v,list[next],()=>nextGroup(g,1));
}
function render(){
  activeRoute=location.hash;
  const [page,id,index]=route(),g=group(id);
  if(page==='play'&&g)playPage(g,Number(index)||0);
  else if(page==='group'&&g)groupPage(g);else home();
}
function formatTime(seconds){
  const t=Math.max(0,Math.floor(Number.isFinite(seconds)?seconds:0));
  const h=Math.floor(t/3600),m=Math.floor(t/60)%60,sec=String(t%60).padStart(2,'0');
  return h?h+':'+String(m).padStart(2,'0')+':'+sec:m+':'+sec;
}
function syncProgress(v){
  if(!v||active!==v||!v.isConnected)return;
  const stage=v.parentElement,slider=stage.querySelector('.seek-slider');
  if(!slider)return;
  const duration=Number.isFinite(v.duration)&&v.duration>0?v.duration:0;
  slider.disabled=duration===0;
  slider.max=duration||0;
  if(!scrubbing)slider.value=Math.min(duration,Math.max(0,v.currentTime||0));
  stage.querySelector('.time-current').textContent=formatTime(scrubbing?Number(slider.value):v.currentTime);
  stage.querySelector('.time-total').textContent=formatTime(duration);
  slider.setAttribute('aria-valuetext',formatTime(Number(slider.value))+' / '+formatTime(duration));
}
function scheduleHide(){
  clearTimeout(hideTimer);
  if(!fullscreen||holding||scrubbing)return;
  hideTimer=setTimeout(()=>{
    if(fullscreen&&!holding&&!scrubbing)document.querySelector('.is-fullscreen')?.classList.add('controls-hidden');
  },3000);
}
function reveal(){
  if(!fullscreen)return;
  document.querySelector('.is-fullscreen')?.classList.remove('controls-hidden');
  scheduleHide();
}
function clearControls(){
  clearTimeout(hideTimer);hideTimer=null;holding=false;scrubbing=false;
}
function seek(e){
  if(!fullscreen||!active||!active.parentElement.contains(e.target)||!Number.isFinite(active.duration))return;
  const value=Math.max(0,Math.min(active.duration,Number(e.target.value)));
  if(!Number.isFinite(value))return;
  active.currentTime=value;syncProgress(active);reveal();
}
document.addEventListener('pointermove',e=>{if(fullscreen&&e.target.closest('.is-fullscreen'))reveal()},{passive:true});
document.addEventListener('pointerdown',e=>{
  if(!fullscreen||!e.target.closest('.is-fullscreen'))return;
  holding=true;scrubbing=e.target.matches('.seek-slider');reveal();
},{passive:true});
function endInteraction(){if(!fullscreen)return;holding=false;scrubbing=false;syncProgress(active);reveal()}
document.addEventListener('pointerup',endInteraction,{passive:true});
document.addEventListener('pointercancel',endInteraction,{passive:true});
document.addEventListener('focusin',e=>{if(fullscreen&&e.target.closest('.is-fullscreen'))reveal()});
document.addEventListener('input',e=>{if(e.target.matches('.seek-slider'))seek(e)});
document.addEventListener('change',e=>{if(e.target.matches('.seek-slider')){holding=false;scrubbing=false;seek(e);syncProgress(active);scheduleHide()}});
function enter(id){
  const el=document.getElementById(id);
  if(!el||!active||!el.contains(active)||fullscreen)return;
  // Move exactly one existing stage to a body-level overlay. A fixed descendant
  // of a glass/sticky/filtered panel may stay anchored to that panel on old WebViews.
  const wasPlaying=!active.paused;
  fullStage=el;fullAnchor=document.createComment('exhibit-fullscreen-anchor');
  el.parentNode.insertBefore(fullAnchor,el);
  document.body.appendChild(el);
  el.classList.add('is-fullscreen');document.body.classList.add('screen-open');fullscreen=true;
  active.controls=false;syncProgress(active);reveal();
  if(wasPlaying&&active.paused)active.play().catch(()=>{});
  el.querySelector('.screen-exit')?.focus({preventScroll:true});
}
function exit(){
  if(!fullscreen)return;
  // Restore to the single original position before any route is redrawn.
  const v=active,wasPlaying=v&&!v.paused;
  clearControls();fullscreen=false;
  const el=fullStage,anchor=fullAnchor;
  fullStage=null;fullAnchor=null;
  if(el){
    el.classList.remove('is-fullscreen','controls-hidden');
    if(anchor&&anchor.parentNode)anchor.parentNode.replaceChild(el,anchor);
    else {dispose();el.remove()}
  }
  if(anchor&&anchor.parentNode)anchor.remove();
  document.body.classList.remove('screen-open');
  if(active){active.controls=true;if(wasPlaying&&active===v&&v.paused)v.play().catch(()=>{})}
}
document.addEventListener('click',e=>{if(fullscreen&&!e.target.closest('.is-fullscreen'))return;const dest=e.target.closest('[data-go]')?.dataset.go;if(dest!==undefined){exit();go(dest);return}const selected=e.target.closest('[data-playlist]')?.dataset.playlist;if(selected!==undefined){selectHome(Number(selected));return}const action=e.target.closest('[data-action]')?.dataset.action,g=group(route()[1]);if(action==='home-full')enter('featured-stage');else if(action==='group-full')enter('player-wrap');else if(action==='exit')exit();else if(action==='home-next')nextHome(1);else if(action==='home-prev')nextHome(-1);else if(action==='group-next'&&g)nextGroup(g,1);else if(action==='group-prev'&&g)nextGroup(g,-1);else if(action==='pause'){const v=active;if(v){if(v.paused)v.play().catch(()=>{});else v.pause()}}});
document.addEventListener('input',e=>{if(!e.target.matches('.volume-slider'))return;volume=Number(e.target.value)/100;const v=active;if(v){v.muted=false;v.volume=volume}try{window.AndroidAudio?.setVolume(Math.round(volume*100))}catch(error){}});
app.addEventListener('click',e=>{
  if(!nativeLibrary)return;
  const label=e.target.closest('label'),input=label&&label.querySelector('input[type=file]');
  if(!input)return;
  const scope=input.hasAttribute('data-home-file')?'home':input.dataset.groupFile;
  if(!scope)return;
  e.preventDefault();e.stopPropagation();
  if(importBusy)return;
  try{window.AndroidVideos.pick(scope)}catch(error){console.error('打开视频选择器失败',error)}
});
app.addEventListener('change',e=>{const input=e.target.closest('input[type=file]');if(!input?.files?.length)return;if(input.dataset.homeFile!==undefined){const first=!homes().length;for(const file of input.files)homeImports.push({name:file.name,src:URL.createObjectURL(file)});if(first)homeIndex=0;home();return}if(input.dataset.groupFile!==undefined){const id=input.dataset.groupFile,items=imports.get(id)||[];for(const file of input.files)items.push({name:file.name,src:URL.createObjectURL(file)});imports.set(id,items);groupPage(group(id))}});
window.ExhibitPlayer={
  exitFullscreen:()=>{if(!fullscreen)return false;exit();return true},
  setImportBusy:busy=>{
    importBusy=!!busy;
    let notice=document.getElementById('import-status');
    if(!importBusy){if(notice)notice.remove();return}
    if(!notice){notice=document.createElement('div');notice.id='import-status';notice.setAttribute('role','status');document.body.appendChild(notice)}
    notice.textContent='正在将视频保存到本机，请勿关闭应用…';
  },
  onNativeImport:scope=>{
    if(!nativeLibrary)return;
    syncLibrary();
    const [page,id]=route();
    if(scope==='home'&&page!=='group'&&page!=='play')home();
    else if(page==='group'&&id===scope)groupPage(group(id));
  }
};
document.addEventListener('keydown',e=>{if(!fullscreen)return;if(e.key==='Escape')exit();else reveal()});window.addEventListener('hashchange',()=>{if(location.hash!==activeRoute)render()});window.addEventListener('pagehide',()=>{exit();dispose()});render();
})();


