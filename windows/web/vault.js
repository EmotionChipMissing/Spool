'use strict';
// A separate database keeps existing user libraries and their schema intact.
let vaultDB;
async function openVault(){
 vaultDB=await new Promise((ok,no)=>{
   const r=indexedDB.open('SpoolWorkspace',1);
   r.onupgradeneeded=()=>r.result.createObjectStore('local');
   r.onsuccess=()=>ok(r.result);r.onerror=()=>no(r.error);
 });
 for(const key of await vault('getAllKeys'))if(key.startsWith('font:')){
   try{await useFont(await vault('get',key));}catch(e){console.warn('Missing font');}
 }
}
function vault(op,...args){
 return new Promise((ok,no)=>{
   const tx=vaultDB.transaction('local',op.startsWith('get')?'readonly':'readwrite');
   const r=tx.objectStore('local')[op](...args);tx.oncomplete=()=>ok(r.result);tx.onabort=()=>no(tx.error);
 });
}
let draftTimer;
function scheduleDraft(){
 if(!doc||!dirty||!vaultDB)return;
 clearTimeout(draftTimer);
 draftTimer=setTimeout(saveDraft,240);
}
function saveDraft(){
 clearTimeout(draftTimer);
 if(doc&&dirty&&vaultDB)return vault('put',{doc,docId},'draft').catch(report);
}
function clearDraft(){
 clearTimeout(draftTimer);
 if(vaultDB)return vault('delete','draft').catch(report);
}
document.addEventListener('visibilitychange',()=>{if(document.hidden)saveDraft();});
async function recover(){
 const r=await vault('get','draft');if(!r)return;
 await editDocument(r.doc,r.docId);original='';mark(true);
 toast(t('Draft recovered'));
}
async function useFont(f){
 const font=await new FontFace('User'+f.key,f.data).load();
 document.fonts.add(font);customFaces.set(f.key,f);
}
async function addFont(file){
 if(!file||file.size>8388608||!/\.(otf|ttf)$/i.test(file.name))throw Error('TTF / OTF · 8 MB');
 const data=await file.arrayBuffer();
 const key=Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',data)),b=>b.toString(16).padStart(2,'0')).join('');
 const f={key,name:file.name.slice(0,-4),data};
 if(!customFaces.has(key)){await useFont(f);await vault('put',f,'font:'+key);}
 chooseFace(key);
}
function chooseFace(key){close();modify(a=>{styleOf(a)[13]=key;a[6]=0;a[12]=false;});}
function pickFile(accept,run){
 const input=document.createElement('input');input.type='file';input.accept=accept;
 input.onchange=()=>{if(input.files[0])run(input.files[0]).catch(report);};input.click();
}
const portableTypes=['text','picture','barcode','qr','art','symbol','shape','arrow','dimension','table','border','ink'];
function documentCheck(d){
 function require(ok){if(!ok)throw Error(t('Invalid project'));}
 require(Array.isArray(d)&&d.length>=9&&d.length<=10&&typeof d[0]==='string'&&d[0].length<=100&&typeof d[3]==='boolean'&&
   Array.isArray(d[4])&&d[4].length<=100&&typeof d[8]==='boolean'&&Number.isInteger(d[9]??0)&&(d[9]??0)>=0&&(d[9]??0)<8);
 validate(d,{id:'Spool',max:80});
 const small=clone(d);small[5]='Mine';small[6]=0;small[7]='';
 for(const a of small[4]){
   require(Array.isArray(a)&&a.length>=13&&a.length<=15&&portableTypes.includes(a[0])&&typeof a[1]==='string'&&
    a.slice(2,7).every(Number.isInteger)&&a[2]>=0&&a[3]>=0&&a[4]>0&&a[5]>0&&a[2]+a[4]<=d[1]*8&&a[3]+a[5]<=d[2]*8&&
    (a[6]>=0&&a[6]<44||a[6]===1000)&&[7,8,10].every(i=>typeof a[i]==='boolean')&&[0,1,2].includes(a[9])&&[0,1,2,3].includes(a[11])&&
    (a[12]===false||Array.isArray(a[12])&&a[12].length===4&&a[12].every(x=>Number.isInteger(x)&&x>=0&&x<=4096)&&a[12][2]&&a[12][3])&&
    (a.length<14||Number.isInteger(a[13])&&a[13]>=0&&a[13]<=50));
   if(a[0]==='picture'&&a[1]!=='nidec'){
     require(/^data:image\/png;base64,[A-Za-z0-9+/=]+$/.test(a[1])&&a[1].length<24e6);
     const bytes=Uint8Array.from(atob(a[1].slice(22,54)),c=>c.charCodeAt(0)),head=new DataView(bytes.buffer);
     require(head.getUint32(0)===0x89504e47&&head.getUint32(16)<=4096&&head.getUint32(20)<=4096);
     a[1]='00000000-0000-0000-0000-000000000000.png';
   }
   if(a[0]==='ink'){
     const p=JSON.parse(a[1]);
     require(Array.isArray(p)&&p.every(line=>Array.isArray(line)&&line.every(pt=>Array.isArray(pt)&&pt.length===2&&pt.every(x=>Number.isInteger(x)&&x>=0&&x<=1000))));
   }
   if(a.length===15){
     const o=a[14],max=[1,1,3,2,2,12,12,12,3,99,99,100,100,0,3,100,100,100,350];
     require(Array.isArray(o)&&o.length===19&&o.every((v,i)=>i===13?typeof v==='string'&&/^([a-f0-9]{64})?$/.test(v):
       Number.isInteger(v)&&v>=(i===15||i===16?-100:[5,6,7,11,12,18].includes(i)?1:0)&&v<=max[i])&&o[9]+o[11]<=100&&o[10]+o[12]<=100);
   }
 }
 require(JSON.stringify(small).length<=7600);
}
function projectText(docs,kind){
 if(!docs.length||docs.length>500)throw Error(t('Choose 1–500 labels.'));
 const list=docs.map(d=>{const out=clone(d);out[5]='Mine';out[6]=0;out[7]='';documentCheck(out);return out;});
 const text=JSON.stringify(['Spool',1,kind,list]);if(new Blob([text]).size>64*1024*1024)throw Error('64 MB');
 return text;
}
async function saveProject(all){
 const data=projectText(all?library.map(r=>{const a=clone(r.doc);a[8]=r.template;return a;}):[doc],all?'library':'project');
 if(await host('project',{data,all}))toast(t('Exported'));
}
function parseProjects(data){
 const arr=JSON.parse(data);
 if(!Array.isArray(arr)||arr[0]!=='Spool'||arr[1]!==1||!['library','project'].includes(arr[2])||!Array.isArray(arr[3])||
    !arr[3].length||arr[3].length>(arr[2]==='project'?1:500))throw Error(t('Invalid project'));
 for(const d of arr[3]){documentCheck(d);d[5]='Mine';d[6]=0;d[7]='';}
 return arr;
}
async function restoreLibrary(docs){
 await new Promise((ok,no)=>{
   const tx=db.transaction('designs','readwrite');
   docs.forEach((d,i)=>tx.objectStore('designs').add({id:crypto.randomUUID(),doc:d,template:d[8],time:Date.now()-i}));
   tx.oncomplete=ok;tx.onabort=()=>no(tx.error);
 });
 await reload();close();home('Saved');
}
let pendingRestore;
async function readProject(file){
 if(file.size>64*1024*1024)throw Error('64 MB');
 const [, ,kind,list]=parseProjects(await file.text());
 for(const d of list)for(const a of d[4])if(a[0]==='picture'&&a[1]!=='nidec'){await loadPicture(a[1]);images.delete(a[1]);}
 if(kind==='project'){close();await editDocument(list[0]);original='';mark(true);saveDraft();return;}
 pendingRestore=list;
 show('Restore library','<h3>'+list.length+' · '+t('Saved')+'</h3><p>'+t('Adds copies. Existing designs stay unchanged.')+'</p>'+button('restore','Restore library','download','primary'));
}
async function rememberRun(n,all){
 if(n<=0||testSheet)return;
 const item={time:Date.now(),doc:clone(doc),model:current,count:n,settings:clone(prefsPrint),...all};
 const history=await vault('get','history')||[];
 history.unshift(item);await vault('put',history.slice(0,24),'history');
}
let historyList=[];
async function showHistory(){
 historyList=await vault('get','history')||[];
 show('Print history',historyList.map((r,i)=>'<div class="historyRow"><canvas id="history'+i+'"></canvas><div><strong dir="auto">'+esc(r.doc[0])+'</strong><small>'+esc(new Date(r.time).toLocaleString(fa?'fa-IR':'en'))+' · '+r.model+' · ×'+r.count+'</small></div>'+button('reprint:'+i,'Reprint','printer','btn')+'</div>').join('')+
  (historyList.length?button('forgetRuns','Clear history','trash-2','link'):t('No prints yet')),610);
 for(let i=0;i<historyList.length;i++){
   const r=historyList[i],v=el('history'+i);if(!v)break;
   await loadPictures(r.doc);v.width=r.doc[1]*8;v.height=r.doc[2]*8;drawDocument(v.getContext('2d'),r.doc,1);
 }
}
async function reprint(i){
 const item=historyList[i];close();
 await editDocument(clone(item.doc));selected=item.field;
 Object.assign(prefsPrint,item.settings);printDialog(item.multi);
 el('stockWidth').value=item.stock[1];el('stockHeight').value=item.stock[2];el('stockRound').checked=item.stock[3];el('enlarge').checked=item.enlarge;
 if(item.multi){el('values').value=item.values;el('number').checked=item.number;}else el('copies').value=item.count;
 el('stockPanel').dataset.cal=calKey(profile(),printStock());el('darkness').value=item.settings.darkness;
 refreshProof();
}
function runDetails(){
 const multi=!el('batchPanel').hidden;
 return {multi,field:+el('field').value,number:el('number').checked,stock:printStock(),enlarge:el('enlarge').checked,
    values:multi?rows.map(d=>d[4][+el('field').value][1]).join('\n'):''};
}
Object.assign(actions,{
 projects:()=>show('Project files',button('importProject','Open project or backup','download','primary')+
   button('backup','Back up library','save','btn',library.length?'':'disabled')+'<p>'+t('Includes images. Install custom fonts separately.')+'</p>'),
 importProject:()=>pickFile('.spool',readProject),backup:()=>saveProject(true),restore:()=>restoreLibrary(pendingRestore),
 share:()=>saveProject(false),history:showHistory,reprint,
 forgetRuns:()=>show('Clear history',button('clearRuns','Clear history','trash-2','danger')),
 clearRuns:async()=>{await vault('delete','history');historyList=[];close();},
 importFont:()=>pickFile('.ttf,.otf',addFont),customFont:chooseFace
});
