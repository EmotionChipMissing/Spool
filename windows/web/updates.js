'use strict';
// A single in-memory update job can outlive its dialog. Automatic prompts wait for Home.
Object.assign(trFa,{
 'App updates':'به‌روزرسانی برنامه','Updates':'به‌روزرسانی','Check now':'بررسی اکنون','What’s new':'تازه‌ها',
 'Check daily':'بررسی روزانه','Download automatically':'دانلود خودکار','On unmetered connections only':'فقط در اتصال‌های بدون محدودیت مصرف',
 'Check GitHub for new versions.':'نسخه‌های جدید در گیت‌هاب بررسی می‌شوند.',
 'Checking GitHub…':'در حال بررسی گیت‌هاب…','You’re up to date':'برنامه به‌روز است','Update available':'نسخهٔ جدید موجود است',
 'Download update':'دانلود به‌روزرسانی','Downloading update':'در حال دانلود به‌روزرسانی','Verifying download…':'در حال بررسی فایل…',
 'Ready to install':'آمادهٔ نصب','Install and restart':'نصب و راه‌اندازی دوباره','Later':'بعداً','Installing update…':'در حال نصب به‌روزرسانی…',
 'Your saved labels and settings will stay on this PC.':'برچسب‌های ذخیره‌شده و تنظیمات شما روی رایانه می‌مانند.',
 'Could not reach GitHub. Check your connection and try again.':'اتصال به گیت‌هاب برقرار نشد. اینترنت را بررسی و دوباره تلاش کنید.',
 'The update could not be verified. Nothing was installed.':'اصالت فایل تأیید نشد. چیزی نصب نشد.',
 'Close other copies of Spool and check that you can write to its folder.':'نسخه‌های دیگر اسپول را ببندید و دسترسی نوشتن در پوشهٔ آن را بررسی کنید.',
 'Try again':'تلاش دوباره','Verified download':'دانلود تأیید شد','Download now or wait for an unmetered connection.':'اکنون دانلود کنید یا منتظر اتصال بدون محدودیت بمانید.',
 'Updates on Windows':'به‌روزرسانی در ویندوز','Spool checks GitHub each day. Choose when to install and restart.':'اسپول هر روز گیت‌هاب را بررسی می‌کند. زمان نصب و راه‌اندازی دوباره را شما انتخاب می‌کنید.',
 'Verified before installation':'بررسی اصالت پیش از نصب','Each update is checked against the publisher’s signature and its SHA-256 checksum.':'پیش از نصب، امضای ناشر و مقدار SHA-256 هر نسخه بررسی می‌شود.',
 'Only Spool files are replaced. Your library stays on this PC.':'فقط فایل‌های اسپول جایگزین می‌شوند. کتابخانهٔ شما روی همین رایانه می‌ماند.',
 'Your labels stay here':'برچسب‌هایتان محفوظ می‌مانند','Got it':'متوجه شدم','MB':'مگابایت','Cancel download':'لغو دانلود',
 'Downloading in the background':'دانلود در پس‌زمینه','Version':'نسخه','Ready':'آماده','Restarting Spool…':'در حال راه‌اندازی دوبارهٔ اسپول…'
});
const updater={version:'',phase:'idle',item:null,percent:0,error:'',offer:false,news:false,busy:false,autoJob:false};
const updateDay=86400000;
const enabled=k=>localStorage.getItem('updates.'+k)!=='off';
const updateCall=(command,extras={})=>host('update',{command,...extras});
const badgeVersion=v=>'<bdi dir="ltr">'+esc(v)+'</bdi>';
function updateNav(){
 const mark=$('[data-act="updates"] b');
 if(!mark)return;
 mark.classList.toggle('hasUpdate',!!updater.item);
 mark.textContent=updater.item?(updater.phase==='downloading'?updater.percent+'%':''):'';
}
function dismissUpdate(){
 if(el('updatePane')&&updater.item){
   localStorage.setItem('updates.later',String(Date.now()+updateDay));
   updater.offer=false;
 }
 if(el('newsPane')){updater.news=false;localStorage.setItem('updates.seen',updater.version);}
}
function canOffer(){
 return !testing&&!doc&&!dirty&&!printing&&!dialog.open&&page==='Home'&&!query&&
    document.visibilityState==='visible'&&document.hasFocus()&&!themeTransition;
}
function maybeOffer(){
 if(!canOffer())return;
 if(updater.news){showNews();return;}
 if(updater.item&&updater.offer&&enabled('check')&&Date.now()>Number(localStorage.getItem('updates.later')||0)){
   updater.offer=false;showUpdates();
 }
}
function showNews(){
 const row=(sym,title,copy)=>`<div class="newsRow"><span>${icon(sym)}</span><div><h3>${t(title)}</h3><p>${t(copy)}</p></div></div>`;
 show('What’s new',`<section class="stack" id="newsPane">
 <div class="updateBanner"><span class="updateGlyph">${icon('sparkles')}</span><h2>Spool ${badgeVersion(updater.version)}</h2></div>
 ${row('download','Updates on Windows','Spool checks GitHub each day. Choose when to install and restart.')}
 ${row('check','Verified before installation','Each update is checked against the publisher’s signature and its SHA-256 checksum.')}
 ${row('bookmark','Your labels stay here','Only Spool files are replaced. Your library stays on this PC.')}
 ${button('close','Got it','','primary')}</section>`,460);
}
function showUpdates(){
 show('App updates','<section id="updatePane" class="stack"></section>',458);paintUpdate();
}
function paintUpdate(){
 updateNav();
 const box=el('updatePane');
 if(!box)return;
 const {phase:p,item:u,version:v,error}=updater;
 const ready=p==='ready',installing=p==='install',down=p==='downloading';
 const title={idle:'Spool',checking:'Checking GitHub…',current:'You’re up to date',available:'Update available',
  downloading:'Downloading update',ready:'Ready to install',install:'Installing update…',failed:'Spool'}[p];
 const symbol=ready||p==='current'?'check':p==='failed'?'circle-alert':u?'download':'refresh-cw';
 const pref=(name,label,description)=>`<label class="updateSwitch"><span><strong>${t(label)}</strong><small>${t(description)}</small></span>
   <input type="checkbox" role="switch" id="updates-${name}" ${enabled(name)?'checked':''} ${name==='download'&&!enabled('check')?'disabled':''}></label>`;
 const available=u?'<bdi>Spool '+esc(u.version)+'</bdi> · '+(u.size/1048576).toFixed(1)+' '+t('MB'):t('Version')+' '+badgeVersion(v);
 const actionsHtml=installing?'':down?button('cancelUpdate','Cancel download','','btn')+button('close','Later','','primary grow'):
  u?button('close','Later','','btn')+button(ready?'installUpdate':'downloadUpdate',ready?'Install and restart':'Download update',ready?'refresh-cw':'download','primary grow'):
  button('news','What’s new','sparkles','btn')+button('checkUpdates',error?'Try again':'Check now','refresh-cw','primary grow',p==='checking'?'disabled':'');
 box.innerHTML=`<div class="updateBanner ${p==='checking'?'spinning':''}" role="status"><span class="updateGlyph">${icon(symbol)}</span>
  <div><h3>${t(title)}</h3><small>${available}</small></div></div>
  ${error?'<p class="alert" role="alert">'+t(error)+'</p>':''}
  ${down?'<div class="spread"><progress id="upBar" max="100"></progress><bdi id="upPercent"></bdi></div>':''}
  ${u?'<p class="muted">'+t(ready?'Your saved labels and settings will stay on this PC.':installing?'Restarting Spool…':down?'Downloading in the background':u.unmetered?'Only Spool files are replaced. Your library stays on this PC.':'Download now or wait for an unmetered connection.')+'</p>':''}
  ${installing?'':pref('check','Check daily','Check GitHub for new versions.')+pref('download','Download automatically','On unmetered connections only')}
  <div class="flex updateButtons">${actionsHtml}</div>`;
 $('[data-act="close"]').disabled=installing;
 if(down)paintProgress();
 for(const key of ['check','download']){
   const toggle=el('updates-'+key);
   if(toggle)toggle.onchange=()=>{
     localStorage.setItem('updates.'+key,toggle.checked?'on':'off');
     if(!toggle.checked&&updater.autoJob)cancelDownload();
     if(key==='check')el('updates-download').disabled=!toggle.checked;
     if(toggle.checked&&enabled('check')&&enabled('download')&&updater.item?.unmetered&&updater.phase==='available')downloadUpdate(true);
   };
 }
}
function paintProgress(){
 updateNav();
 if(!el('upBar'))return;
 el('upBar').value=updater.percent;
 el('upPercent').textContent=updater.percent+'%';
 if(updater.percent===100)$('#updatePane .muted').textContent=t('Verifying download…');
}
bridge.addEventListener('message',({data:m})=>{
 if(Number.isInteger(m.updateProgress)&&updater.phase==='downloading'){updater.percent=m.updateProgress;paintProgress();}
});
async function checkUpdates(automatic){
 if(updater.busy||testing)return;
 updater.busy=true;updater.error='';updater.phase='checking';updater.item=null;paintUpdate();
 try{
   const item=await updateCall('check');
   updater.item=item;
   localStorage.setItem('updates.available',item?'yes':'no');
   updater.phase=item?(item.ready?'ready':'available'):'current';
   localStorage.setItem('updates.next',String(Date.now()+updateDay));
   updater.offer=!!(item&&!el('updatePane'));
 }catch(e){
   localStorage.setItem('updates.next',String(Date.now()+3600000));
   updater.phase='failed';
   updater.error=e.message==='verification'?'The update could not be verified. Nothing was installed.':'Could not reach GitHub. Check your connection and try again.';
 }finally{updater.busy=false;paintUpdate();}
 if(updater.phase==='available'&&updater.item.unmetered&&enabled('check')&&enabled('download'))downloadUpdate(true);
 maybeOffer();
}
async function downloadUpdate(automatic){
 if(updater.busy||testing||!updater.item)return;
 updater.busy=true;updater.autoJob=automatic;updater.cancelled=false;updater.percent=0;
 updater.phase='downloading';updater.error='';paintUpdate();
 try{
   await updateCall('download',{automatic});updater.phase='ready';
 }catch(e){
   updater.phase='available';
   if(!updater.cancelled)updater.error=e.message==='verification'?'The update could not be verified. Nothing was installed.':'Could not reach GitHub. Check your connection and try again.';
 }finally{updater.busy=updater.autoJob=false;paintUpdate();maybeOffer();}
}
function cancelDownload(){
 if(updater.phase!=='downloading')return;
 updater.cancelled=true;
 host('cancelUpdate').catch(report);
}
async function installUpdate(){
 if(testing||updater.busy||doc||dirty||printing||updater.phase!=='ready')return;
 updater.busy=true;updater.phase='install';updater.error='';paintUpdate();
 try{await updateCall('install',{version:updater.item.version,fa});}
 catch(e){
   updater.busy=false;updater.phase='failed';updater.item=null;
   updater.error=e.message==='verification'?'The update could not be verified. Nothing was installed.':'Close other copies of Spool and check that you can write to its folder.';paintUpdate();
 }
}
function pollUpdates(){
 if(testing||updater.busy||doc||dirty||printing||dialog.open||page!=='Home'||query)return;
 maybeOffer();
 if(dialog.open||updater.news||!enabled('check')||updater.phase==='ready')return;
 if(Date.now()>=Number(localStorage.getItem('updates.next')||0))checkUpdates(true);
}
async function startUpdates(version,returning){
 updater.version=version;
 if(testing)return;
 const seen=localStorage.getItem('updates.seen');
 const newer=seen&&version.split('.').map(Number).findIndex((n,i)=>n!==Number(seen.split('.')[i]));
 updater.news=seen?newer>=0&&Number(version.split('.')[newer])>Number(seen.split('.')[newer]):returning;
 if(!updater.news)localStorage.setItem('updates.seen',version);
 else {localStorage.removeItem('updates.available');localStorage.removeItem('updates.next');}
 updater.busy=true;
 try{
   const item=await updateCall('cached');
   if(item){updater.item=item;updater.phase='ready';updater.offer=true;}
   else if(localStorage.getItem('updates.available')==='yes')localStorage.removeItem('updates.next');
 }catch{}finally{updater.busy=false;paintUpdate();}
 setTimeout(pollUpdates,950);
 window.addEventListener('focus',()=>setTimeout(pollUpdates,400));
 setInterval(pollUpdates,30000);
}
Object.assign(actions,{
 updates:showUpdates,news:showNews,checkUpdates:()=>checkUpdates(false),
 downloadUpdate:()=>downloadUpdate(false),cancelUpdate:cancelDownload,installUpdate
});
