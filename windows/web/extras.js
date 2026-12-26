'use strict';
const toggles=['Snap','Millimeter grid','Rulers'];
const viewSettings=JSON.parse(localStorage.getItem('guides')||'[true,false,false]');
function drawRulers(){
 const box=el('rulers');if(!box)return;
 box.innerHTML='';
 const unit=el('sheet').clientWidth/doc[1];
 box.style.backgroundSize=unit+'px '+unit+'px';
 box.className=viewSettings[1]?'gridlines':'';
 if(viewSettings[2])for(const axis of [1,2]){
   for(let i=0;i<doc[axis];i+=unit>6?5:10){
     const n=document.createElement('span');n.className=axis===1?'rh':'rv';
     n.style[axis===1?'left':'top']=100*i/doc[axis]+'%';n.textContent=i;box.append(n);
   }
 }
 el('sheet').classList.toggle('foil',[1,2].includes(doc[9]));
}
function magnetize(a){
 let html='';
 if(viewSettings[0])for(const axis of [2,3]){
   const total=8*doc[axis-1],s=guideSnap(a,doc[4],axis,total,Math.max(1,Math.min(7,drag.kx*6)));
   if(!s)continue;
   a[axis]=s.start;
   const pc=v=>v*100/total+'%';
   if(s.ref!==null)html+=axis===2?`<i style="left:${pc(s.ref)};height:100%;width:1px"></i>`:`<i style="top:${pc(s.ref)};width:100%;height:1px"></i>`;
   for(const [l,r] of s.markers)html+=`<i class="gap" style="${axis===2?'top:50%;height:2px;left:'+pc(l)+';width:':'left:50%;width:2px;top:'+pc(l)+';height:'}${pc(r-l)}">${+(Math.abs(r-l)/8).toFixed(2)}</i>`;
 }
 const g=el('snapLines');
 if(g.dataset.last!==html||(!g.childElementCount&&html)){g.innerHTML=html;g.dataset.last=html;}
}
function layerButtons(a){
 return row(button('lock',locked(a)?'Unlock':'Lock','','btn grow'),button('hide',invisible(a)?'Show':'Hide','','btn grow'));
}
function extraOptions(a){
 const kind=a[0];
 return (kind==='text'?button('options','Text layout','','btn'):kind==='picture'?button('options','Crop & tone','','btn'):
    ['table','border','ink','arrow','dimension'].includes(kind)?button('options','Edit','','btn'):'');
}
function newTool(kind){
 if(kind==='ink')return sketch();
 if(kind==='qr')return show('Datasheet QR',field('Datasheet URL',txt('linkTo','',256))+button('linkQr','Add','plus','primary'));
 const w=doc[1]*8,h=doc[2]*8,border=kind==='border',width=border?w-12:Math.round(w*.78);
 const height=border?h-12:Math.round(kind==='table'?h*.68:Math.min(h*.7,kind==='dimension'?65:32));
 const a=makeLayer(kind,kind==='table'?'Part|Value|Qty\nA01|1 kΩ|20\nA02|10 kΩ|30':border?'Double':'',Math.floor((w-width)/2),Math.floor((h-height)/2),width,height);
 const o=styleOf(a);if(border)o[8]=+doc[3];
 if(kind==='table')o[5]=2;
 insertTool(a);if(kind!=='arrow')optionsDialog();
}
function insertTool(a){
 close();checkpoint();reference=-1;selected=doc[4].push(stayInside(a))-1;refresh();
}
const styles=['Dashed','Dots','Double','Ornate'];
function optionsDialog(){
 const a=clone(layer()),o=styleOf(a),k=a[0];
 const sel=(i,label,items)=>field(label,opts('o'+i,items,o[i]));
 const num=(i,label,min=1,max=12)=>field(label,inputNumber('o'+i,o[i],min,max));
 const slider=(i,label,min,max)=>field(label,`<div class="flex"><input type="range" class="grow" id="o${i}" min="${min}" max="${max}" value="${o[i]}"><output>${o[i]}</output></div>`);
 let body='';
 if(k==='text')body=sel(2,'Layout',['Standard','Vertical','Upper arc','Lower arc'])+slider(18,'Arc · °',30,350)+
   row(sel(3,'Direction',['Automatic','Left to right','Right to left']),sel(4,'Digits',['Original','English','فارسی']))+check('reverseInk','White on black',a[8]);
 else if(k==='picture')body=sel(14,'Thermal finish',['Original','Logo','Photo','Ordered'])+
   slider(15,'Brightness',-100,100)+slider(16,'Contrast',-100,100)+slider(17,'Sharpness',0,100)+
   sel(8,'Mask',['Rectangle','Oval','Rounded','Diamond'])+
   row(num(9,'Left %',0,99),num(10,'Top %',0,99))+row(num(11,'Width %',1,100),num(12,'Height %',1,100));
 else{
   body=num(5,'Stroke · dots');
   if(k==='dimension')body+=field('Caption · blank for mm',txt('annotation',a[1]));
   if(k==='border')body+=row(field('Border',opts('decoration',styles,styles.indexOf(a[1]))),sel(8,'Outline',['Rectangle','Round']));
   if(k==='table')body+=row(num(6,'Rows'),num(7,'Columns'))+field('One row per line · separate cells with |',`<textarea id="annotation" dir="auto" maxlength="1600">${esc(a[1])}</textarea>`);
 }
 show(t(toolLabels[k]||(k==='picture'?'Crop & tone':'Text layout')),`<div class="optGrid"><div class="sample"><canvas id="sample"></canvas></div><div class="stack">${body}${button('commitStyle','Apply','check','primary')}</div></div>`,740);
 const update=()=>{
   for(let i=0;i<19;i++){
     const v=el('o'+i);if(!v)continue;
     o[i]=+v.value;
     if(v.type==='range')v.nextElementSibling.textContent=v.value;
   }
   if(k==='picture'){
     for(let i of [9,10]){o[i+2]=Math.min(100-o[i],o[i+2]);el('o'+(i+2)).value=o[i+2];}
   }
   if(k==='text'){a[8]=el('reverseInk').checked;a[12]=false;}
   if(k==='border')a[1]=styles[+el('decoration').value];
   if(el('annotation'))a[1]=el('annotation').value;
   if(k==='text'&&o[2]>=2&&doc[3]&&fx(layer())[2]<2){
     const size=doc[1]*8;a.splice(2,4,0,0,size,size);
   }else if(k==='text')a.splice(2,4,...layer().slice(2,6));
   const b=el('sample');b.width=doc[1]*8;b.height=doc[2]*8;
   const design=clone(doc);design[4][selected]=a;
   el('alert').textContent=drawDocument(b.getContext('2d'),design,1);
 };
 dialog.querySelectorAll('input,select,textarea').forEach(e=>e.oninput=update);
 actions.commitStyle=()=>{
   if($('dialog input:invalid')||$$('dialog input[type=number]').some(e=>e.value===''))throw Error(t('Check the values.'));
   if(k==='table'&&(a[1].split('\n').length>o[6]||a[1].split('\n').some(row=>row.split('|').length>o[7])))throw Error(t('Add rows or columns to fit the cells.'));
   close();modify(()=>doc[4][selected]=a);
 };update();
}
function sketch(){
 const w=doc[1]*8,h=doc[2]*8;
 show('Freehand','<canvas id="sketch" dir="ltr"></canvas>'+row(field('Stroke · dots',inputNumber('weight',3,1,12)),button('undoLine','Undo','undo-2','btn'),button('addInk','Add','check','primary')),600);
 const c=el('sketch');c.width=w;c.height=h;
 const paths=[];let count=0;
 const a=makeLayer('ink','[]',0,0,w,h);
 function paintPen(){a[1]=JSON.stringify(paths);styleOf(a)[5]=clamp(+el('weight').value,1,12);c.width=w;drawDocument(c.getContext('2d'),['',doc[1],doc[2],doc[3],[a]],1);}
 function sample(e){
   if(!c.hasPointerCapture(e.pointerId)||count>=480)return;
   const r=c.getBoundingClientRect(),line=paths.at(-1),x=clamp(Math.round((e.clientX-r.left)*1000/r.width),0,1000),y=clamp(Math.round((e.clientY-r.top)*1000/r.height),0,1000);
   if(line.length&&Math.hypot(x-line.at(-1)[0],y-line.at(-1)[1])<4)return;
   line.push([x,y]);count++;paintPen();
 }
 c.onpointerdown=e=>{if(count>=480)return;c.setPointerCapture(e.pointerId);paths.push([]);sample(e);};c.onpointermove=sample;
 el('weight').oninput=paintPen;
 actions.undoLine=()=>{count-=paths.pop()?.length||0;paintPen();};
 actions.addInk=()=>{if(paths.some(p=>p.length>1)&&el('weight').checkValidity())insertTool(a);};
}
function distribute(){
 show('Distribute','<p>'+t('Choose at least three visible, unlocked layers.')+'</p>'+doc[4].map((a,i)=>locked(a)||invisible(a)?'':`<label class="check"><input type="checkbox" class="spreadChoice" checked value="${i}">${esc(layerName(a))}</label>`).join('')+row(button('space:2','Horizontal','','btn'),button('space:3','Vertical','','btn')));
}
function guideOptions(){
 show('Guides',toggles.map((name,i)=>check('g'+i,name,viewSettings[i])).join('')+button('saveGuides','Apply','check','primary'));
}
let fromRect;
function peelFrom(b){fromRect=b.getBoundingClientRect();}
function animateArrival(){
 if(!fromRect||motionPreference.matches)return;
 const b=el('sheet'),r=b.getBoundingClientRect(),x=fromRect.x+fromRect.width/2-r.x-r.width/2,y=fromRect.y+fromRect.height/2-r.y-r.height/2;
 b.animate([{transform:`translate(${x}px,${y}px) scale(.38) perspective(800px) rotateX(-20deg)`,opacity:.35},{transform:'none',opacity:1}],{duration:380,easing:'cubic-bezier(.16,.76,.25,1)'});
 if(!doc[3]){
   const corner=document.createElement('span');corner.className='peel';b.append(corner);
   const roll=corner.animate([{transform:'scale(1)'},{transform:'scale(.15)',opacity:.95,offset:.7},{transform:'scale(0)',opacity:0}],{duration:480,easing:'ease-out'});
   roll.onfinish=()=>corner.remove();
 }
 fromRect=null;
}
function palette(){
 const items=doc?['save','preview','guides','spacingDialog','extra','share','undo','redo','size','printer']:['new','workshop','projects','history','templates','saved','printer','updates'];
 const labels=doc?['Save','Print','Guides','Distribute','Drawing tools','Export .spool','Undo','Redo','Paper','Printer']:['New label','Workshop','Project files','Print history','Templates','Saved','Printer','Updates'];
 show('Commands',search('commands','Search')+'<section class="stack" id="choices"></section>');
 function list(){
   el('choices').innerHTML=items.map((cmd,i)=>(t(labels[i])+' '+labels[i]).toLowerCase().includes(el('commands').value.toLowerCase())?button('command:'+cmd,labels[i],'','btn'):'').join('');
 }
 el('commands').oninput=list;el('commands').onkeydown=e=>{if(e.key==='Enter')$('#choices button')?.click();};list();el('commands').focus();
}
function appearance(){
 const prefs=JSON.parse(localStorage.getItem('look')||'[0,false]');
 show('Appearance',field('Accent',opts('accentId',['Iris','Ocean','Rose','Forest'],prefs[0]))+check('oled','AMOLED black',prefs[1])+button('look','Apply','check','primary'));
}
function setLook(){
 const [i,black]=JSON.parse(localStorage.getItem('look')||'[0,false]');
 document.documentElement.dataset.accent=i;document.documentElement.classList.toggle('oled',black);
}
setLook();
document.addEventListener('keydown',e=>{if(e.ctrlKey&&e.key.toLowerCase()==='k'&&!dialog.open){e.preventDefault();palette();}});
let hold,pressed,ignoreTile;
document.addEventListener('pointerdown',e=>{
 const b=e.target.closest('.tile');if(!b||e.button!==0)return;pressed=b;
 hold=setTimeout(()=>{
   if(!pressed)return;
   ignoreTile=b;const img=b.querySelector('img,canvas');
   show(b.querySelector('strong').textContent,`<img class="longPreview" src="${img.src||img.toDataURL()}">`+button('openTile','Edit','arrow-right','primary'));
   actions.openTile=()=>{ignoreTile=null;close();b.click();};
 },530);
});
for(const event of ['pointerup','pointercancel','scroll'])document.addEventListener(event,()=>{clearTimeout(hold);pressed=null;setTimeout(()=>ignoreTile=null,300);},true);
document.addEventListener('click',e=>{if(ignoreTile&&ignoreTile===e.target.closest('.tile')){e.stopImmediatePropagation();ignoreTile=null;}},true);
function dragLayers(){
 for(const b of $$('#layers button')){
   b.draggable=true;
   const id=+b.dataset.act.split(':')[1];
   b.ondragstart=e=>{if(locked(doc[4][id])){e.preventDefault();return;}e.dataTransfer.setData('application/x-spool-layer',String(id));};
   b.ondragover=e=>{e.preventDefault();b.classList.add('drop');};b.ondragleave=()=>b.classList.remove('drop');
   b.ondrop=e=>{e.preventDefault();b.classList.remove('drop');const s=e.dataTransfer.getData('application/x-spool-layer');if(!s)return;
     const from=+s;if(!Number.isInteger(from)||!doc[4][from]||locked(doc[4][from])||id===from)return;
     checkpoint();doc[4].splice(id,0,doc[4].splice(from,1)[0]);selected=id;reference=-1;refresh();
   };
 }
}
Object.assign(actions,{
 extra:()=>show('Drawing tools','<div class="toolGrid">'+Object.keys(toolLabels).concat('qr').map((k,i)=>button('tool:'+k,toolLabels[k]||'Datasheet QR',['arrow-right','maximize-2','shapes','layout-grid','type','qr-code'][i],'btn')).join('')+'</div>'),
 tool:newTool,linkQr:()=>{const v=datasheet(el('linkTo').value.trim());close();addKind('qr',v);},
 lock:()=>{checkpoint();styleOf(layer())[0]=+!locked(layer());refresh();},
 hide:()=>{checkpoint();styleOf(layer())[1]=+!invisible(layer());refresh();},
 options:optionsDialog,spacingDialog:distribute,space:axis=>{
   const positions=spaced($$('.spreadChoice:checked').map(i=>doc[4][i.value]),+axis);
   close();checkpoint();for(const [a,x] of positions)a[axis]=x;refresh();
 },guides:guideOptions,saveGuides:()=>{toggles.forEach((v,i)=>viewSettings[i]=el('g'+i).checked);localStorage.setItem('guides',JSON.stringify(viewSettings));close();drawRulers();},
 palette,command:cmd=>{close();return actions[cmd]();},appearance,look:()=>{localStorage.setItem('look',JSON.stringify([+el('accentId').value,el('oled').checked]));setLook();close();}
});
