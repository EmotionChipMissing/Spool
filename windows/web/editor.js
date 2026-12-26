'use strict';
let past=[],future=[],zoom=1,watch,drag,original,shapeMode=false,finish=0,draftNew=false;
const kinds=['text','picture','qr','barcode','shape','symbol','art'];
const names=['Text','Image','QR code','Barcode','Shape','Symbols','Artwork'];
const glyphs=['type','image','qr-code','barcode','shapes','cpu','smile'];
const shapes=['Line','Box','Circle','Dot','Lancet','Coffin','Plaque','Wax seal'];
const layer=()=>doc?.[4][selected],editable=a=>a&&['text','barcode','qr'].includes(a[0]);
const nameOf=a=>editable(a)?a[1]:a[0]==='picture'?t('Image'):t(a[1]);
const typeOf=a=>names[kinds.indexOf(a[0])];
const actButton=(cmd,text,on)=>button(cmd,text,'',on?'chosen':'');
function mark(d){
  if(d)scheduleDraft();
  if(dirty!==d){dirty=d;host('dirty',{value:dirty});}
  if(el('unsaved'))el('unsaved').hidden=!d;
  for(const [cmd,list] of [['undo',past],['redo',future]]){
    const b=$('[data-act="'+cmd+'"]');if(b)b.disabled=!list.length;
  }
}
function checkpoint(){
  past.push({doc:clone(doc),selected});if(past.length>60)past.shift();
  future=[];mark(true);
}
function revise(from,to){
  if(!from.length)return;
  if(from.at(-1).selected!==selected)reference=-1;
  to.push({doc,selected});({doc,selected}=from.pop());mark(true);refresh();if(!motionPreference.matches)el('canvas').animate([{opacity:.42},{opacity:1}],{duration:190});
}
function stayInside(a){
  const w=doc[1]*8,h=doc[2]*8;
  a[4]=clamp(Math.round(a[4]),2,w);a[5]=clamp(Math.round(a[5]),2,h);
  a[2]=clamp(Math.round(a[2]),0,w-a[4]);a[3]=clamp(Math.round(a[3]),0,h-a[5]);
  return a;
}
function sizeDialog(isNew){
  draftNew=isNew;finish=isNew?0:doc[9]||0;shapeMode=isNew?false:doc[3];
  const m=profile(),w=isNew?50:doc[1],h=isNew?50:doc[2];
  show(isNew?'New label':'Size and paper',`
    <div class="group" id="shapeMode"></div>
    <div class="flex">
      ${field(t('Height')+' · '+t('feed')+' (mm)',inputNumber('dh',h,10,150))}
      ${field(t('Length')+' · '+t('across roll')+' (mm)',inputNumber('dw',w,20,m.max))}
    </div>
    <div class="options" id="presets"></div>
    <div><div class="spread"><h3>${t('Paper')}</h3><span id="paperName"></span></div>
      <div class="swatches">${stocks.map((s,i)=>`<button data-act="stock:${i}" style="background:${stockStyle(i)}" title="${t(s)}" aria-label="${t(s)}"></button>`).join('')}</div>
    </div>
    <div class="hint">${specText(m)}</div>
    ${button('applySize',isNew?'Create label':'Apply','check','primary')}`);
  el('dw').oninput=()=>{if(shapeMode)el('dh').value=el('dw').value;checkSize();};
  el('dh').oninput=checkSize;renderSize();
}
function pendingSize(){return ['',+el('dw').value,+el('dh').value,shapeMode];}
function checkSize(){
  try{validate(pendingSize(),profile());el('alert').textContent='';}
  catch(e){el('alert').textContent=e.message;}
  $('[data-act="applySize"]').disabled=!!el('alert').textContent;
}
function renderSize(){
  const m=profile();
  el('shapeMode').innerHTML=actButton('type:rect','Rectangle',!shapeMode)+actButton('type:round','Round',shapeMode);
  el('dh').disabled=shapeMode;
  if(shapeMode)el('dh').value=el('dw').value;
  let sizes=shapeMode?[[20,20],[25,25],[30,30],[40,40],[50,50],[60,60]]:
      [[50,50],[50,25],[40,30],[30,20],[40,40],[m.max,30],[m.max,50],[70,80]];
  el('presets').innerHTML=sizes.filter(([x,y],i)=>x<=m.max&&sizes.findIndex(([a,b])=>a===x&&b===y)===i)
    .map(([x,y])=>button('preset:'+x+'-'+y,shapeMode?'Ø '+x:dimensions(['',x,y,false]))).join('');
  el('paperName').textContent=t(stocks[finish]);
  $$('.swatches button').forEach((b,i)=>b.classList.toggle('chosen',finish===i));checkSize();
}
async function applySize(){
  const d=pendingSize();validate(d,profile());close();
  if(draftNew)return editDocument([t('Untitled'),d[1],d[2],d[3],[],'Mine',0,'',false,finish]);
  checkpoint();
  let k=Math.min(d[1]/doc[1],d[2]/doc[2]);
  if(d[3]&&!doc[3])k=d[1]/Math.hypot(doc[1],doc[2]);
  const dx=4*(d[1]-doc[1]*k),dy=4*(d[2]-doc[2]*k);
  doc[1]=d[1];doc[2]=d[2];doc[3]=d[3];doc[9]=finish;
  doc[4].forEach(a=>{a[2]=dx+a[2]*k;a[3]=dy+a[3]*k;a[4]*=k;a[5]*=k;stayInside(a);});
  zoom=1;refresh();
}
async function editDocument(design,id=''){
  await loadPictures(design);
  doc=design;docId=id;selected=-1;reference=-1;past=[];future=[];zoom=1;drag=null;
  original=JSON.stringify(doc);
  app.innerHTML=`<div class="editor">
    <div class="bar">${ib('back','arrow-left','Back')}<input id="name" maxlength="80" aria-label="${t('Label name')}" dir="auto">
    <span id="unsaved" class="link" hidden>●</span><div class="grow"></div>
    ${ib('palette','layout-grid','Commands')}${ib('undo','undo-2','Undo')+ib('redo','redo-2','Redo')+button('printer',current,'printer','btn','id="model"')}
    ${button('save','Save','save','btn')+button('preview','Print','printer','primary')}</div>
    <div class="editbody">
    <section class="tools"><h3>${t('Add')}</h3>
      <div class="insert">${kinds.map((k,i)=>button('add:'+k,names[i],glyphs[i])).join('')+button('size','Paper','tag')}</div>
      <div class="studioTools">${button('extra','Drawing tools','plus','btn')+button('guides','Guides','maximize-2','btn')+button('share','Export .spool','download','link')}</div>
      <div class="sep"></div><h3>${t('Layers')}</h3><div id="layers"></div>${button("spacingDialog","Distribute","","link")}
    </section>
    <main class="canvasSpace">
      <button class="float topper" data-act="size" id="paper"></button>
      <div class="scroll"><div id="sheet"><canvas id="canvas"></canvas><div id="rulers"></div><div id="snapLines"></div><div id="selection" hidden><div class="handle"></div></div></div></div>
      <div id="issue"></div>
      <div class="float flex zoom">${ib('out','zoom-out','Zoom out')}<span id="factor"></span>${ib('in','zoom-in','Zoom in')+ib('fit','maximize-2','Fit')}</div>
    </main>
    <section class="inspect" id="inspect"></section>
    </div></div>`;
  el('name').onfocus=()=>el('name').dataset.initial=doc[0];
  el('name').oninput=e=>{if(doc[0]===e.target.dataset.initial)checkpoint();doc[0]=e.target.value;};
  el('name').onblur=()=>{if(doc){el('name').value=doc[0]=doc[0].trim()||t('Untitled');saveDraft();}};
  const sheet=el('sheet');
  sheet.onpointerdown=beginDrag;sheet.onpointermove=moveDrag;
  sheet.onpointerup=sheet.onpointercancel=()=>{if(drag){drag=null;el("snapLines").replaceChildren();inspector();paint();saveDraft();}};
  $('.scroll').onpointerdown=e=>{if(e.target===$('.scroll'))select(-1);};
  watch?.disconnect();watch=new ResizeObserver(()=>{if(doc)layoutPage();});watch.observe($('.scroll'));
  refresh();mark(false);animateArrival();
}
let editorDensity=2;
function layoutPage(refreshInk=false){
  const root=$('.scroll'),sheet=el('sheet');
  const scale=zoom*Math.min((root.clientWidth-65)/(8*doc[1]),(root.clientHeight-70)/(8*doc[2]),2.35);
  sheet.style.width=(doc[1]*8*scale)+'px';sheet.style.height=(doc[2]*8*scale)+'px';
  sheet.style.borderRadius=doc[3]?'50%':'8px';paperSurface(sheet,doc[9],doc[3]);
  drawRulers();el('factor').textContent=Math.round(zoom*100)+'%';
  // Keep tiny labels crisp on zoom and high-DPI displays without allocating
  // a huge backing canvas on long rolls. Proofs use the printer's own scale.
  const limit=Math.floor(4096/(8*Math.max(doc[1],doc[2])));
  const density=clamp(Math.ceil(scale*devicePixelRatio),2,limit);
  if(refreshInk||density!==editorDensity){
    editorDensity=density;
    paint(refreshInk);
  }else outline();
}
function outline(){
  const a=layer(),box=el('selection');box.hidden=!a||invisible(a);box.classList.toggle("fixed",locked(a));
  if(!a)return;
  const x=100/(8*doc[1]),y=100/(8*doc[2]);
  Object.assign(box.style,{left:a[2]*x+'%',top:a[3]*y+'%',width:a[4]*x+'%',height:a[5]*y+'%'});
}
function paint(save=true){
  if(save)scheduleDraft();
  const canvas=el('canvas'),k=drag?1:editorDensity;
  canvas.width=doc[1]*8*k;canvas.height=doc[2]*8*k;
  const issue=drawDocument(canvas.getContext('2d'),doc,k);
  el('issue').textContent=t(issue);outline();
}
function renderLayers(){
  el('layers').innerHTML=doc[4].map((a,i)=>`<button data-act="select:${i}" class="layer ${i===selected?'chosen':''}">${icon(glyphs[kinds.indexOf(a[0])]||'shapes')}${locked(a)?'⬢ ':''}${invisible(a)?'◌ ':''}<span class="ellipsis" dir="auto">${esc(layerName(a))}</span></button>`).reverse().join('')||`<small>${t('No layers yet')}</small>`;
  dragLayers();
}
function refresh(){
  el('name').value=doc[0];
  el('paper').innerHTML=`<i class="paperdot" style="background:${stockStyle(doc[9])}"></i>${dimensions(doc)} ${icon('chevron-down')}`;
  layoutPage(true);renderLayers();inspector();
}
function select(i){if(i!==selected)reference=-1;selected=i;outline();renderLayers();inspector();}
function beginDrag(e){
  if(e.button!==0)return;
  const box=el('sheet').getBoundingClientRect(),kx=doc[1]*8/box.width,ky=doc[2]*8/box.height;
  const x=(e.clientX-box.left)*kx,y=(e.clientY-box.top)*ky;
  const resize=e.target.classList.contains('handle');
  if(!resize&&e.target.id!=='selection')
    select(doc[4].findLastIndex(a=>!invisible(a)&&!(a[0]==='border'&&x>a[2]+9&&y>a[3]+9&&x<a[2]+a[4]-9&&y<a[3]+a[5]-9)&&x>=a[2]&&x<=a[2]+a[4]&&y>=a[3]&&y<=a[3]+a[5]));
  if(!layer()||locked(layer())||invisible(layer()))return;
  drag={x:e.clientX,y:e.clientY,kx,ky,resize,start:clone(layer()),moved:false};
  el('sheet').setPointerCapture(e.pointerId);
}
function moveDrag(e){
  if(!drag)return;
  const dx=Math.round((e.clientX-drag.x)*drag.kx),dy=Math.round((e.clientY-drag.y)*drag.ky);
  if(!drag.moved){if(!dx&&!dy)return;checkpoint();drag.moved=true;}
  const a=layer(),b=drag.start;
  if(drag.resize){a[4]=Math.min(doc[1]*8-b[2],b[4]+dx);a[5]=Math.min(doc[2]*8-b[3],b[5]+dy);}
  else{a[2]=b[2]+dx;a[3]=b[3]+dy;}
  stayInside(a);if(!drag.resize&&!e.altKey)magnetize(a);else el("snapLines").replaceChildren();
  if(!drag.frame)drag.frame=requestAnimationFrame(()=>{if(drag){drag.frame=null;paint();}});
}
// All coordinates are printer dots. A rotated layer already has its
// displayed width and height, so placement never needs another rotation.
const alignmentPaths={"snap-left":"M4 3v18M8 6h12v4H8zM8 14h7v4H8z","snap-center":"M12 2v4m0 4v4m0 4v4M3 6h18v4H3zM7 14h10v4H7z","snap-right":"M20 3v18M4 6h12v4H4zM9 14h7v4H9z","snap-top":"M3 4h18M6 8h4v12H6zM14 8h4v7h-4z","snap-middle":"M2 12h4m4 0h4m4 0h4M6 3h4v18H6zM14 7h4v10h-4z","snap-bottom":"M3 20h18M6 4h4v12H6zM14 9h4v7h-4z","snap-both":"M12 2v5m0 10v5M2 12h5m10 0h5M7 7h10v10H7zM11 12h2"};
const placementNames=['Left','Center','Right','Top','Middle','Bottom','Center both'];
let reference=-1;
function alignedPosition(a,side){
  const ref=reference===selected?null:doc[4][reference];
  const next=[a[2],a[3]];
  for(let i=0;i<2;i++){
    if(side!=='both'&&!(i?['top','middle','bottom']:['left','center','right']).includes(side))continue;
    const extent=doc[1+i]*8,span=a[4+i];
    const start=side==='left'||side==='top',end=side==='right'||side==='bottom';
    const base=ref?ref[2+i]:0,room=(ref?ref[4+i]:extent)-span;
    // Keep the outside corners of a box on the round die cut.
    const r=extent/2,offset=next[1-i]-r;
    const far=Math.max(Math.abs(offset),Math.abs(offset+a[5-i]));
    const inset=doc[3]&&!(side==='both'&&i===0)?r-Math.floor(Math.sqrt(Math.max(0,r*r-far*far))):0;
    const last=extent-inset-span;
    const position=start?(ref?base:inset):end?(ref?base+room:last):base+Math.round(room/2);
    if((ref||start||end)&&(position<inset||position>last))return null;
    next[i]=position;
  }
  return next;
}
function placementPanel(a){
  const options=doc[4].map((item,i)=>i===selected?'':`<option value="${i}" ${i===reference?'selected':''}>${i+1} · ${esc(nameOf(item).slice(0,60))}</option>`).reverse().join('');
  const keys=['left','center','right','top','middle','bottom','both'];
  const controls=keys.map((side,i)=>{
    const label=t(placementNames[i]),p=alignedPosition(a,side);
    const active=p&&p[0]===a[2]&&p[1]===a[3];
    return `<button type="button" class="${active?'chosen':''}" aria-label="${label}" title="${label}" data-act="place:${side}">
      <svg viewBox="0 0 24 24" aria-hidden="true"><path d="${alignmentPaths['snap-'+side]}"/></svg>${side==='both'?label:''}</button>`;
  });
  return `<div class="placement">
    <label class="spread"><strong>${t('Align to')}</strong><select id="alignReference" ${options?'':'disabled'}>
    <option value="-1">${t('Label')}</option>${options}</select></label>
    <div class="group" dir="ltr" role="group" aria-label="${t('Align to')}">${controls.slice(0,6).join('')}</div>
    ${controls[6]}</div>`;
}
function placeLayer(side,button){
  const a=layer();if(!a||locked(a)||invisible(a))return;
  const p=alignedPosition(a,side);
  if(!p){el('issue').textContent=t('Not enough room. Center or resize the layer.');return;}
  if(p[0]===a[2]&&p[1]===a[3]){paint();return;}
  const focus=button===document.activeElement;
  modify(item=>{item[2]=p[0];item[3]=p[1];});
  if(focus)$('[data-act="place:'+side+'"]')?.focus({preventScroll:true});
}
function inspector(){
  const a=layer(),panel=el('inspect');
  if(!a){
    panel.innerHTML=`<h3>${t('Label size')}</h3><div class="stack">
      <div class="hint"><b>${dimensions(doc)}</b><br>${t(stocks[doc[9]||0])}</div>
      ${button('size','Change paper','tag','btn')}
      <div class="sep"></div><h3>${t('Printer')}</h3>
      <p>${specText(profile())}</p>
      ${button('batch','Batch print','layers','btn')+button('export','Export PNG','download','btn')}
      <div class="sep"></div><p>${t('Select a layer to edit it or add a new one.')}</p>
      ${docId?button('deleteSaved','Delete','trash-2','danger'):''}</div>`;
    return;
  }
  const type=a[0];if(locked(a)||invisible(a)){
    panel.innerHTML='<div class="stack">'+layerButtons(a)+button('deselect','Done','check','btn')+'</div>';return;
  }
  panel.innerHTML=`<div class="spread"><h3>${t(typeOf(a)||layerName(a))}</h3>${ib('deselect','x','Close')}</div>
    <div class="stack">
    ${layerButtons(a)}${extraOptions(a)}
    ${editable(a)?`<textarea id="value" aria-label="${t('Value')}" maxlength="1024" dir="auto">${esc(a[1])}</textarea>`:''}
    ${type==='text'?`<button data-act="fonts" class="btn spread"><span class="ellipsis" style="font:18px ${fx(a)[13]?'User'+fx(a)[13]:'Spool'+a[6]},Fa">${esc(customFaces.get(fx(a)[13])?.name||catalog.fonts[a[6]]?.name||'IRANSans')}</span>${icon('chevron-down')}</button>
      <div class="group">${[['bold','Bold'],['align-left','Left'],['align-center','Center'],['align-right','Right']].map(([symbol,label],i)=>ib(i?'align:'+(i-1):'bold',symbol,label).replace('class="icon"',(i?a[9]===i-1:a[7])?'class="chosen icon"':'class="icon"')).join('')}</div>
      <div class="spread">${check('invert','Invert',a[8])}<span class="flex">${t('Spacing')}${inputNumber('spacing',a[13]??0,0,50)}</span></div>`:''}
    ${type==='barcode'?check('caption','Text',a[10]):''}
    ${['art','symbol','shape'].includes(type)?button('swap',nameOf(a),'refresh-cw','btn'):''}
    <div class="sep"></div>
    ${placementPanel(a)}
    <strong>${t('Position and size')} · ${t('mm')}</strong>
    <div class="flex">${['X','Y'].map((l,i)=>field(l,inputNumber('pos'+i,a[2+i]/8,0,150,.125))).join('')}</div>
    <div class="flex">${['Width','Height'].map((l,i)=>field(l,inputNumber('pos'+(i+2),a[4+i]/8,.25,150,.125))).join('')}</div>
    <div class="flex editrow">${ib('up','arrow-up','Move up')+ib('down','arrow-down','Move down')+ib('rotate','rotate-cw','Rotate')+ib('copy','copy','Duplicate')+ib('delete','trash-2','Delete')}</div>
    </div>`;
  el('alignReference').onchange=e=>{reference=+e.target.value;paint();inspector();el('alignReference').focus({preventScroll:true});};
  if(el('value')){
    let started=false;
    el('value').oninput=e=>{
      if(!started){checkpoint();started=true;}
      a[1]=e.target.value;a[12]=false;
      if(type==='text'&&/[\u0600-\u06ff]/.test(a[1])&&a[6]<34&&!fx(a)[13]){
        a[6]=34;const name=$('[data-act="fonts"] span');name.textContent='Vazirmatn';name.style.fontFamily='Spool34';
      }
      paint();renderLayers();
    };
  }
  for(const [id,idx] of [['invert',8],['spacing',13],['caption',10]]){
    if(el(id))el(id).onchange=e=>{checkpoint();a[idx]=idx===13?clamp(+e.target.value,0,50):e.target.checked;a[12]=false;refresh();};
  }
  for(let i=0;i<4;i++)el('pos'+i).onchange=e=>{checkpoint();a[2+i]=+e.target.value*8;stayInside(a);refresh();};
}

let swapKind,swapping;
function symbolDialog(kind,swap=false){
  swapKind=kind;swapping=swap;
  const items=kind==='shape'?shapes:kind==='art'?catalog.artwork:catalog.symbols;
  show(names[kinds.indexOf(kind)],search('symbolSearch','Search symbols')+'<div class="symbolGrid" id="symbols"></div>',680);
  function list(){
    const term=el('symbolSearch').value.toLowerCase();
    el('symbols').innerHTML=items.map((s,i)=>{
      if(![s,catalog.fa[s],catalog.keywords[s]].join(' ').toLowerCase().includes(term))return '';
      const image=kind==='shape'?'':`<img src="content/${kind==='art'?'artwork':'symbols'}/${i}.png" alt="">`;
      return `<button data-act="symbol:${i}">${image}${esc(t(s))}</button>`;
    }).join('')||t('No results');
  }
  el('symbolSearch').oninput=()=>moveResults('symbols',list);list();el('symbolSearch').focus();
}
function fontDialog(){
  show('Choose a font',button('importFont','Import font','plus','btn')+search('fontSearch','Search fonts')+'<div id="fontList" style="overflow:auto;max-height:58vh"></div>',590);
  function list(){
    const q=el('fontSearch').value.toLowerCase();
    el('fontList').innerHTML=[...customFaces.values()].filter(f=>f.name.toLowerCase().includes(q)).map(f=>`<button data-act="customFont:${f.key}" class="spread full"><span class="ellipsis" style="font:23px User${f.key}">${esc(layer()[1]||f.name)}</span><small>${esc(f.name)}</small></button>`).join('')+catalog.fonts.filter(f=>[f.name,f.keywords,f.style].join(' ').toLowerCase().includes(q))
      .map(f=>`<button data-act="font:${f.id}" class="spread full ${f.id===layer()[6]?'chosen':''}"><span class="ellipsis" style="font:23px Spool${f.id},Spool34,sans-serif">${esc(layer()[1]||f.name)}</span><small>${f.name}</small></button>`).join('');
  }
  el('fontSearch').oninput=()=>moveResults('fontList',list);list();
}
function addKind(kind,value){
  if(kind==='picture'&&!value){el('imageFile').click();return;}
  if(['shape','symbol','art'].includes(kind)&&!value){symbolDialog(kind);return;}
  checkpoint();
  let w=doc[1]*8,h=doc[2]*8,side=Math.min(w,h)*.54;
  let [bw,bh]=({text:[w*.76,h*.29],barcode:[w*.92,h*.42]})[kind]||[side,side];
  if(kind==='picture'){
    const img=images.get(value),scale=Math.min(w*.8/img.width,h*.8/img.height);bw=img.width*scale;bh=img.height*scale;
  }
  if(kind==='shape'&&value==='Line'){bw=.76*w;bh=4;}
  const val=value||({text:t('New text'),barcode:'A001',qr:'https://example.com'})[kind];
  const a=[kind,val,(w-bw)/2,(h-bh)/2,bw,bh,fa&&kind==='text'?34:0,false,false,1,kind==='barcode',0,false];
  reference=-1;doc[4].push(stayInside(a));selected=doc[4].length-1;refresh();
  if(el('value')){el('value').focus();el('value').select();}
}
el('imageFile').onchange=async e=>{
  const file=e.target.files[0];if(!file)return;
  try{
    if(!/^image\/(jpeg|png|webp)$/.test(file.type)||file.size>25*1024*1024)throw Error('Choose a PNG, JPEG or WebP under 25 MB.');
    const src=await createImageBitmap(file),scale=Math.min(1,1800/Math.max(src.width,src.height));
    const canvas=makeCanvas(Math.max(1,Math.round(src.width*scale)),Math.max(1,Math.round(src.height*scale)));
    canvas.getContext('2d').drawImage(src,0,0,canvas.width,canvas.height);src.close();
    const data=canvas.toDataURL();await loadPicture(data);addKind('picture',data);
  }catch(e){report(e);}finally{e.target.value='';}
};
function modify(fn){if(layer()&&!locked(layer())&&!invisible(layer())){checkpoint();fn(layer());refresh();}}
function reorder(n){
  let to=selected+n;if(to<0||to>=doc[4].length)return;
  reference=-1;
  modify(()=>{const items=doc[4];items.splice(to,0,items.splice(selected,1)[0]);selected=to;});
}
function saveDialog(){
  const old=library.find(r=>r.id===docId);
  show('Save label',field('Label name',`<input id="saveName" dir="auto" maxlength="80" value="${esc(doc[0])}">`)+check('template','Save as template',old?.template)+
    (old?check('asCopy','Save a copy',old.template):'')+button('saveNow','Save','save','primary'));
  el('saveName').select();el('saveName').onkeydown=e=>{if(e.key==='Enter')actions.saveNow().catch(report);};
}
async function saveNow(){
  const name=el('saveName').value.trim();if(!name)throw Error(t('Name your label'));
  const id=docId&&!el('asCopy')?.checked?docId:crypto.randomUUID();
  const copy=clone(doc);copy[0]=name;const template=el('template').checked;copy[8]=template;doc[8]=template;
  await storage('put',{id,doc:copy,template,time:Date.now()});await reload();
  docId=id;doc[0]=name;original=JSON.stringify(doc);el('name').value=name;mark(false);clearDraft();close();
  toast(t(template?'Saved as template':'Saved locally'));
}
function leave(){
  clearDraft();
  watch?.disconnect();images.forEach((v,k)=>{if(k!=='nidec')images.delete(k);});
  past=[];future=[];close();home(page,group);
}
Object.assign(actions,{
  type:id=>{shapeMode=id==='round';renderSize();},stock:i=>{finish=+i;renderSize();},
  preset:id=>{[el('dw').value,el('dh').value]=id.split('-');checkSize();},
  applySize,size:()=>sizeDialog(false),
  back:()=>dirty&&JSON.stringify(doc)!==original?show('Discard changes?',`<div class="flex">${button('close','Cancel','','grow btn')+button('discard','Discard','','grow danger')+button('save','Save','','primary grow')}</div>`):leave(),
  discard:leave, save:saveDialog, saveNow,
  deleteSaved:()=>show('Delete this label?',`<p>${esc(doc[0])}</p><div class="flex">${button('close','Cancel','','btn grow')+button('removeSaved','Delete','trash-2','danger grow')}</div>`),
  removeSaved:async()=>{await storage('delete',docId);await reload();leave();},
  undo:()=>revise(past,future),redo:()=>revise(future,past),add:k=>addKind(k),
  select:i=>select(+i),deselect:()=>select(-1),swap:()=>symbolDialog(layer()[0],true),
  symbol:i=>{
    const v=(swapKind==='shape'?shapes:swapKind==='art'?catalog.artwork:catalog.symbols)[i];close();
    if(swapping)modify(a=>a[1]=v);else addKind(swapKind,v);
  },
  fonts:fontDialog,font:i=>{close();modify(a=>{a[6]=+i;if(a[14])a[14][13]='';a[12]=false;});},
  place:placeLayer,align:i=>modify(a=>{a[9]=+i;a[12]=false;}),bold:()=>modify(a=>{a[7]=!a[7];a[12]=false;}),
  up:()=>reorder(1),down:()=>reorder(-1),rotate:()=>modify(a=>{
    a[11]=((a[11]||0)+1)%4;const offset=(a[4]-a[5])/2;a[2]+=offset;a[3]-=offset;
    [a[4],a[5]]=[a[5],a[4]];stayInside(a);
  }),
  copy:()=>modify(a=>{reference=-1;const b=clone(a);b[2]+=8;b[3]+=8;doc[4].push(stayInside(b));selected=doc[4].length-1;}),
  delete:()=>modify(()=>{reference=-1;doc[4].splice(selected,1);selected=-1;}),
  in:()=>{zoom=Math.min(4,zoom*1.25);layoutPage();},out:()=>{zoom=Math.max(.4,zoom/1.25);layoutPage();},
  fit:()=>{zoom=1;layoutPage();}
});
document.addEventListener('keydown',e=>{
  if(dialog.open)return;
  if(e.ctrlKey&&e.key==='f'&&el('find')){e.preventDefault();el('find').select();return;}
  if(!doc)return;
  if(e.ctrlKey&&['s','p'].includes(e.key)){e.preventDefault();actions[e.key==='s'?'save':'preview']();return;}
  if(e.target.matches('input,textarea,select'))return;
  if(e.ctrlKey){
    const act=({z:e.shiftKey?'redo':'undo',y:'redo',d:'copy'})[e.key.toLowerCase()];
    if(act){e.preventDefault();actions[act]();}return;
  }
  if(e.key==='Escape'){layer()?select(-1):actions.back();return;}
  if(!layer()||locked(layer())||invisible(layer()))return;
  if(e.key==='Delete'||e.key==='Backspace'){e.preventDefault();actions.delete();return;}
  const delta=({ArrowUp:[0,-1],ArrowDown:[0,1],ArrowLeft:[-1,0],ArrowRight:[1,0]})[e.key];
  if(delta){e.preventDefault();modify(a=>{a[2]+=delta[0]*(e.shiftKey?8:1);a[3]+=delta[1]*(e.shiftKey?8:1);stayInside(a);});}
});
