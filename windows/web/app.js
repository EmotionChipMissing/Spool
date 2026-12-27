'use strict';
const $=s=>document.querySelector(s), $$=s=>Array.from(document.querySelectorAll(s));
const el=id=>document.getElementById(id);
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const app=el('app'),dialog=el('dialog'),bridge=window.chrome.webview;
const pending=new Map(),catalog={};
let seq=0,models=[],db,testing=false,library=[],page='Home',group='All',query='',fa=false,night=false;
let current='M220',doc,selected=-1,dirty=false,docId='',dest=null,printing=false;
const profile=()=>models.find(p=>p.id===current);
const dimensions=d=>d[3]?`${t('Diameter')} ${d[1]} ${t('mm')}`:`${t('Height')} ${d[2]} × ${t('Length')} ${d[1]} ${t('mm')}`;
const trFa={
 'Align to':'تراز با','Center both':'مرکز کامل','Middle':'میانه','Bottom':'پایین','Top':'بالا',
 'Not enough room. Center or resize the layer.':'جا نیست. لایه را وسط ببرید یا کوچک کنید.',
 'For an M220, select Bluetooth if the printer is paired. Windows RAW uses the installed queue.':'برای M220 جفت‌شده، بلوتوث را انتخاب کنید. Windows RAW از صف چاپ ویندوز استفاده می‌کند.',
 'Connecting…':'در حال اتصال…','Stopped':'متوقف شد','M220 replied':'چاپگر M220 پاسخ داد',
 'M220 replied · Gap':'پاسخ M220 · فاصله‌دار','M220 replied · Continuous':'پاسخ M220 · پیوسته',
 'Queued in Windows':'در صف چاپ ویندوز','Transferred over Bluetooth':'انتقال از طریق بلوتوث',
 'Bluetooth connected':'بلوتوث متصل است','Windows queue available':'صف چاپ در دسترس است',
 'Check connection':'بررسی اتصال','Checking connection…':'در حال بررسی اتصال…',
 'Check the paper before printing again.':'پیش از چاپ مجدد، کاغذ را بررسی کنید.',
 'Windows queue offline or blocked. Check USB or select Bluetooth.':'صف چاپ در دسترس نیست. اتصال USB را بررسی یا بلوتوث را انتخاب کنید.',
 'M220 did not reply. Close other printer apps and reconnect.':'چاپگر M220 پاسخ نداد. سایر برنامه‌های چاپ را ببندید و دوباره وصل شوید.', 
 'dots':'نقطه','Label':'برچسب','Next':'بعدی','Height must be 10–150 mm in Spool.':'ارتفاع باید بین ۱۰ و ۱۵۰ میلی‌متر باشد.',
 'Use design size':'اندازهٔ طرح','Loaded paper':'کاغذ فعلی','Match design':'مطابق طرح','Enlarge to fit':'بزرگ کردن تا اندازهٔ کاغذ',
 'Across the roll':'عرض رول','Choose a destination':'مقصد را انتخاب کنید','No paired printer found':'چاپگر جفت‌شده پیدا نشد',
 'Changes here only affect this print.':'این تغییرات فقط برای همین چاپ اعمال می‌شوند.',
 'Home':'خانه','New label':'برچسب جدید','Templates':'قالب‌ها','Saved':'ذخیره‌ها','All':'همه','General':'عمومی',
 'Collections':'مجموعه‌ها','Printer':'چاپگر','No saved labels yet':'هنوز برچسبی ذخیره نشده است','Your saved designs will appear here.':'طرح‌های ذخیره‌شده را اینجا پیدا می‌کنید.',
 'Dark mode':'حالت تیره','Light mode':'حالت روشن','New design':'طرح جدید','Label studio':'استودیوی برچسب',
 'Start with a blank label or print a list.':'یک برچسب خالی بسازید یا یک فهرست را چاپ کنید.',
 'Create label':'ساخت برچسب','Batch print':'چاپ گروهی','Text':'متن','Image':'تصویر','QR code':'کد QR','Barcode':'بارکد',
 'Featured templates':'قالب‌های منتخب','View all':'همه','Search templates':'جستجوی قالب‌ها','Search saved designs':'جستجوی طرح‌ها',
 'Use a template':'انتخاب قالب','Choose a template for your list':'برای فهرستتان قالبی انتخاب کنید','No results':'نتیجه‌ای پیدا نشد',
 'Press Enter to open the first result.':'برای باز کردن اولین نتیجه، اینتر را بزنید.','Edit label':'ویرایش برچسب',
 'RF & Comms':'رادیو و مخابرات','Electronics':'الکترونیک','Gothic':'گوتیک','Close':'بستن','Back':'بازگشت',
 'Height':'ارتفاع','Length':'طول','mm':'م‌م','Apply':'اعمال','Label size':'اندازهٔ برچسب','Paper':'کاغذ',
 'Size and paper':'اندازه و کاغذ','across roll':'عرض رول','feed':'جهت حرکت','Printable':'قابل چاپ','Continuous':'پیوسته','Gap':'فاصله‌دار',
 '53 mm continuous rolls only':'فقط رول پیوستهٔ ۵۳ میلی‌متری','Experimental':'آزمایشی','Try one copy before a batch.':'پیش از چاپ گروهی یک نمونه چاپ کنید.',
 'Printer model':'مدل چاپگر','Destination':'مقصد','No printer selected':'چاپگری انتخاب نشده است','Refresh':'به‌روزرسانی',
 'Pair a printer in Windows Bluetooth settings or install a compatible RAW printer queue.':'در تنظیمات بلوتوث ویندوز چاپگر را جفت کنید یا صف چاپ سازگار با RAW را نصب کنید.',
 'Wrong printer model':'مدل چاپگر هم‌خوانی ندارد','Add':'افزودن','Layers':'لایه‌ها','No layers yet':'لایه‌ای اضافه نشده است',
 'Print':'چاپ','Save':'ذخیره','Saved locally':'روی رایانه ذخیره شد','Save a copy':'ذخیرهٔ کپی','Save as template':'ذخیره به‌عنوان قالب',
 'Label name':'نام برچسب','Unsaved label':'برچسب ذخیره نشده','Discard changes?':'تغییرات کنار گذاشته شود؟','Discard':'کنار گذاشتن',
 'Delete this label?':'این برچسب حذف شود؟','Delete':'حذف','Cancel':'لغو','Undo':'واگرد','Redo':'از نو','Zoom in':'بزرگ‌نمایی','Zoom out':'کوچک‌نمایی',
 'Fit':'اندازهٔ مناسب','Layer':'لایه','Select a layer to edit it or add a new one.':'یک لایه را انتخاب کنید یا لایه‌ای تازه بسازید.',
 'Move up':'یک لایه بالاتر','Move down':'یک لایه پایین‌تر','Duplicate':'تکثیر','Position':'موقعیت','Rotate':'چرخش',
 'Font':'قلم','Change symbol':'تغییر نماد','Symbols':'نمادها','Shape':'شکل','Artwork':'طرح‌ها','Search symbols':'جستجوی نمادها',
 'Print preview':'پیش‌نمایش چاپ','Copies':'تعداد نسخه','Darkness':'تیرگی','Dither':'سایه‌زنی','Rotate 180°':'چرخش ۱۸۰ درجه',
 'Export PNG':'ذخیرهٔ PNG','Exported':'ذخیره شد','Preview':'پیش‌نمایش','Number bins':'شماره‌گذاری کشوها',
 'One value per line':'هر مقدار در یک خط','Field to change':'فیلد متغیر','Single label':'تک‌برچسب','Enter 1–100 values.':'۱ تا ۱۰۰ مقدار وارد کنید.',
 'Choose printer':'انتخاب چاپگر','Print all':'چاپ همه','Sent':'ارسال شد','Stop after this label':'توقف پس از این برچسب',
 'Choose a printer before printing.':'پیش از چاپ، چاپگر را انتخاب کنید.','Select printer':'انتخاب چاپگر','Done':'تمام','Settings':'تنظیمات',
 'Check the printer before retrying.':'پیش از تلاش دوباره چاپگر را بررسی کنید.','Printer setup':'تنظیم چاپگر','Invert':'معکوس',
 'Edit':'ویرایش','Spacing':'فاصله','Width':'عرض','Value':'مقدار','Choose a font':'انتخاب قلم','Add a layer to start.':'برای شروع یک لایه اضافه کنید.',
 'Select a design to print a list of values.':'یک طرح برای چاپ فهرست مقادیر انتخاب کنید.','Use this printer':'انتخاب چاپگر',
 'Printing':'در حال چاپ','Save changes':'ذخیرهٔ تغییرات','New text':'متن جدید','Save label':'ذخیرهٔ برچسب','Untitled':'بدون نام',
 'Search fonts':'جستجوی قلم','Shape and size':'شکل و اندازه','Change paper':'تغییر کاغذ','This device':'این دستگاه',
 'Batch':'گروهی','Printed area':'محدودهٔ چاپ','Print labels':'چاپ برچسب‌ها','Choose a field to change.':'یک فیلد را انتخاب کنید.',
 'Select text or add a code to make a batch.':'برای چاپ گروهی متن یا یک کد اضافه کنید.',
 'Printer mismatch. Select the matching model.':'مدل سازگار با چاپگر را انتخاب کنید.',
 'Saved as template':'قالب ذخیره شد','Template':'قالب','No matches':'نتیجه‌ای پیدا نشد','Save a label to reuse it here.':'یک برچسب ذخیره کنید تا اینجا نمایش داده شود.',
 'Name your label':'نام برچسب را وارد کنید','Print one test copy first.':'ابتدا یک نسخهٔ آزمایشی چاپ کنید.',
 'Use a compatible thermal printer only.':'فقط از چاپگر حرارتی سازگار استفاده کنید.',
 'Connect a printer':'اتصال چاپگر','Zoom':'بزرگ‌نمایی','Choose':'انتخاب','Position and size':'موقعیت و اندازه','From this template':'از این قالب'
};
const t=s=>fa?(trFa[s]||catalog.fa?.[s]||s):s;
function host(op,payload={}){
  return new Promise((resolve,reject)=>{
    const id=++seq;pending.set(id,{resolve,reject});bridge.postMessage({id,op,...payload});
  });
}
bridge.addEventListener('message',({data:m})=>{
  if(m.progress){sentSoFar=m.progress;if(el('progress'))el('progress').textContent=t(transferLabel(dest))+' '+m.progress+' / '+printCount;return;}
  const task=pending.get(m.id);if(!task)return;pending.delete(m.id);
  if(m.error)task.reject(Error(m.error));else task.resolve(m.value);
});
const icon=name=>`<svg aria-hidden="true" class="${name}"><use href="vendor/icons.svg#${name}"></use></svg>`;
function button(action,label,symbol='',style='',data=''){
  return `<button type="button" class="${style}" data-act="${action}" ${data}>${symbol?icon(symbol):''}${esc(t(label))}</button>`;
}
const ib=(act,symbol,label,extra='')=>button(act,'',symbol,'icon',`title="${esc(t(label))}" aria-label="${esc(t(label))}" ${extra}`);
const field=(label,content)=>`<label class="field"><span>${esc(t(label))}</span>${content}</label>`;
const search=(id,label,value='')=>`<label class="search"><span hidden>${t(label)}</span>${icon('search')}<input type="search" id="${id}" placeholder="${t(label)}" value="${esc(value)}"></label>`;
const inputNumber=(id,value,min,max,step=1)=>`<input dir="ltr" id="${id}" type="number" value="${value}" min="${min}" max="${max}" step="${step}">`;
const check=(id,label,on)=>`<label class="check"><input type="checkbox" id="${id}" ${on?'checked':''}>${t(label)}</label>`;
function show(title,html,width=480){
  dialog.innerHTML=`<div class="spread dialogTop"><h2>${esc(t(title))}</h2>${ib('close','x','Close')}</div><div class="dialogBody stack">${html}<div id="alert" class="alert" role="alert"></div></div>`;
  dialog.style.width=width+'px';
  if(!dialog.open)dialog.showModal();
  dialog.scrollTop=0;
}
function close(){if(!printing&&updater.phase!=='install'){dismissUpdate();dialog.close();dialog.innerHTML='';}}
dialog.addEventListener('cancel',e=>{e.preventDefault();close();});
let timer;
function toast(message){
  if(el('alert')&&dialog.open){el('alert').textContent=message;return;}
  el('toast').textContent=message;clearTimeout(timer);timer=setTimeout(()=>el('toast').textContent='',3500);
}
function report(e){console.error(e);toast(t(e.message||String(e)));}
function remember(){
  localStorage.setItem('prefs',JSON.stringify({night,fa,current}));
  document.documentElement.lang=fa?'fa':'en';document.documentElement.dir=fa?'rtl':'ltr';
  document.documentElement.classList.toggle('dark',night);
}
async function storage(method,item){
  return new Promise((ok,fail)=>{
    const tx=db.transaction('designs',method==='getAll'?'readonly':'readwrite');
    const req=tx.objectStore('designs')[method](...item===undefined?[]:[item]);
    tx.oncomplete=()=>ok(req.result);tx.onabort=()=>fail(tx.error);
  });
}
async function reload(){library=(await storage('getAll')).sort((a,b)=>b.time-a.time);}
const logo=`<svg viewBox="0 0 42 38"><path fill-rule="evenodd" d="M18 1a18 18 0 1 0 0 36h22a6 6 0 0 0-5-8h-2A18 18 0 0 0 18 1zm0 8a10 10 0 1 0 0 20 10 10 0 1 0 0-20zm0 5a5 5 0 1 0 0 10 5 5 0 1 0 0-10"/></svg>`;
const groups=['General','Electronics','RF & Comms','Gothic'];
const category=i=>i<50?groups[0]:i<100?groups[1]:i<115?groups[3]:groups[2];
const dyes=['#e0dbfc','#d0ede6','#ffe2d2','#fae6b9','#d7e6ff','#f4ddf2','#dcead4','#e5daf7'];
let batchStart=false;
function home(next='Home',filter='All',batch=false){
  page=next;group=filter;query='';batchStart=batch;doc=null;docId='';selected=-1;mark(false);remember();
  const nav=(act,label,sym,chosen,count='')=>`<button class="nav ${chosen?'active':''}" data-act="${act}">${icon(sym)}${t(label)}<b>${count}</b></button>`;
  app.innerHTML=`<div class="shell">
    <aside><div class="brand">${logo}Spool</div>
    ${nav('home','Home','panels-top-left',page==='Home')}
    ${nav('templates','Templates','layout-grid',page==='Templates'&&group==='All',145)}
    ${nav('saved','Saved','bookmark',page==='Saved',library.length)}
    ${nav('workshop','Workshop','cpu',false)}${nav('history','Print history','refresh-cw',false)}${nav('projects','Project files','download',false)}
    <div class="legend">${t('Collections')}</div>
    ${groups.map((g,i)=>nav('group:'+i,g,['package','cpu','radio','moon'][i],g===group,[50,50,30,15][i])).join('')}
    <div class="foot stack">
      ${nav('updates','Updates','refresh-cw',false)}
      ${nav('printer','Printer','printer',false,current)}
      <div class="flex">${button('lang',fa?'English':'فارسی','','grow btn') }${ib('appearance','shapes','Appearance')}${ib('night',night?'sun':'moon',night?'Light mode':'Dark mode')}</div>
    </div></aside>
    <main class="workspace"><div class="page">
     <header class="spread top"><h1>${t(group==='All'?page:group)}</h1>
     <div class="flex">${search('find',page==='Saved'?'Search saved designs':'Search templates')}
       ${page==='Home'?button('printer',current,'printer','btn'):button('new','New label','plus','primary')}</div></header>
     ${page==='Home'?`<section id="welcome">
       <div class="hero"><div><h2>${t('New label')}</h2><p>${dimensions(['',50,50,false])}</p>
         <div class="flex">${button('new','Create label','plus')}${button('batchStart','Batch print','layers')}</div></div>
         <img class="roll" src="content/roll.png" alt=""><span class="spark">✦</span><span class="spark b">✦</span></div>
       <div class="quick">${['Text','Image','QR code','Barcode'].map((l,i)=>`<button data-act="quick:${i}"><i style="background:${dyes[[2,1,0,3][i]]}">${icon(['type','image','qr-code','barcode'][i])}</i>${t(l)}${icon('chevron-right')}</button>`).join('')}</div>
     </section>`:''}
     <div id="section"></div><section class="cards" id="cards"></section>
    </div></main></div>`;
  el('find').oninput=e=>{query=e.target.value.trim().toLowerCase();moveResults("cards",renderCards);};
  el('find').onkeydown=e=>{if(e.key==='Enter')$('#cards button')?.click();};
  renderCards();updateNav();
}
const featuredIds=[50,2,1,115,3,100,0,53,60,120,110,123];
function renderCards(){
  const featured=page==='Home'&&!query;
  if(el('welcome'))el('welcome').hidden=!featured;
  el('section').innerHTML=featured?`<div class="spread section"><h2>${t('Featured templates')}</h2>${button('templates','View all','arrow-right','link')}</div>`:
    batchStart?`<h2 class="section">${t('Choose a template for your list')}</h2>`:'';
  const saved=page==='Saved';
  const list=saved?library.map(r=>r.doc):catalog.templates;
  const ids=(featured?featuredIds:list.map((_,i)=>i)).filter(i=>{
    const d=list[i];
    return (group==='All'||group===category(i))&&(!query||[d[0],catalog.fa[d[0]],d[5],...d[4].filter(a=>a[0]!=='picture').map(a=>a[1])].join(' ').toLowerCase().includes(query));
  });
  el('cards').innerHTML=ids.map(i=>{
    const d=list[i];
    return `<button class="tile" data-act="${saved?'library':'open'}:${i}"><div class="thumb" style="--hue:${dyes[(!saved&&featuredIds.includes(i)?featuredIds.indexOf(i):i)%8]}">
      ${saved?`<canvas id="saved${i}" class="${d[3]?'circle':''}"></canvas>`:`<img loading="lazy" class="${d[3]?'circle':''}" src="content/tiles/${i}.png" alt="">`}</div>
      <div class="info"><strong>${esc(saved?d[0]:t(d[0]))}</strong><small>${saved&&library[i].template?t('Template')+' · ':''}${dimensions(d)}</small></div></button>`;
  }).join('')||`<div class="empty">${icon('bookmark')}<h2>${t(query?'No results':'No saved labels yet')}</h2><p>${t(query?'Search templates':'Your saved designs will appear here.')}</p>${button('templates','Templates','layout-grid','btn')}</div>`;
  if(saved)ids.forEach(async i=>{
    let d=list[i],canvas=el('saved'+i);await loadPictures(d);drawMiniature(canvas,d);
  });
}
const actions={
 home:()=>home(),templates:()=>moveResults('cards',()=>home('Templates')),saved:()=>home('Saved'),group:i=>moveResults('cards',()=>home('Templates',groups[i],batchStart)),
 lang:()=>{fa=!fa;home(page,group,batchStart);},night:(_,button)=>switchPalette(button),
 close, new:()=>sizeDialog(true),batchStart:()=>home('Templates','All',true),
 open:async i=>{await editDocument(clone(catalog.templates[i]));if(batchStart)printDialog(true);},
 library:async i=>{const r=library[i];await editDocument(clone(r.doc),r.id);},
 quick:async i=>{await editDocument([t('Untitled'),50,50,false,[],'Mine',0,'',false,0]);addKind(['text','picture','qr','barcode'][i]);}
};
document.addEventListener('click',async e=>{
  let b=e.target.closest('button[data-act]');if(!b||b.disabled)return;
  const [cmd,arg]=b.dataset.act.split(':');
  try{if((cmd==='open'||cmd==='library')&&!motionPreference.matches)peelFrom(b);
    await actions[cmd](arg,b);}catch(err){report(err);}
});
async function start(){
  const init=await host('init');models=init.models;testing=init.test;
  await Promise.all(['templates','fonts','parts','symbols','artwork','fa','keywords'].map(async name=>{
    catalog[name]=await (await fetch('content/'+name+'.json')).json();
  }));
  const prefs=JSON.parse(localStorage.getItem('prefs')||'{}');
  current=models.some(m=>m.id===prefs.current)?prefs.current:'M220';fa=!!prefs.fa;night=!!prefs.night;
  await Promise.all(catalog.fonts.map(async f=>{
    const face=new FontFace('Spool'+f.id,'url(content/fonts/'+f.file+')');try{document.fonts.add(await face.load());}catch(e){throw Error('Missing or unreadable local font: '+f.file);}
  }));
  await loadPicture('nidec');
  db=await new Promise((ok,fail)=>{
    const req=indexedDB.open('Spool',1);
    req.onupgradeneeded=()=>req.result.createObjectStore('designs',{keyPath:'id'});
    req.onsuccess=()=>ok(req.result);req.onerror=()=>fail(req.error);
  });
  const returning=localStorage.getItem('prefs')!==null;
  await reload();await openVault();
  if(init.migrate){
    try{await transferWindows();return;}
    catch(e){init.failed=true;}
  }
  home();if(!testing)await recover();
  if(init.failed)alert(fa?'انتقال به اسپول ۲ انجام نشد. کتابخانهٔ قبلی شما محفوظ است. اسپول ۲ را ببندید، فضای خالی را بررسی کنید و برنامه را دوباره باز کنید.':
    'Spool 2 could not open. Your original library is safe. Close any open copy of Spool 2, check free space and reopen Spool to try again.');
  await startUpdates(init.version,returning);
  if(testing)await selfTest();
}
window.addEventListener('DOMContentLoaded',()=>start().catch(e=>{
  app.textContent='Spool · '+e.message;
  host('done',{ok:false,report:e.stack||String(e)});
}));
